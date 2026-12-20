package com.elgansayer.shimasanpo.offline

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import com.elgansayer.shimasanpo.MainActivity
import com.elgansayer.shimasanpo.R
import com.elgansayer.shimasanpo.graph
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Keeps an offline download running with the screen off: a `dataSync` foreground service with a
 * progress notification and a Cancel action, and a partial wake lock while it works. The download
 * itself is [OfflineDownloads.run]; this service only owns its lifetime.
 */
class OfflineDownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null
    private var wake: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Cancel arrives through startService on the running (already foreground) service.
        if (intent?.action == ACTION_CANCEL) {
            if (job?.isActive == true) job?.cancel() else stopSelf()
            return START_NOT_STICKY
        }
        // A start through startForegroundService must call startForeground, even a repeated one.
        val running = offlineRunning()
        val type = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0
        ServiceCompat.startForeground(this, NOTIFICATION_ID, running ?: progress("Preparing…", 0, 0), type)
        if (job?.isActive == true) return START_NOT_STICKY
        val ids = intent?.getStringArrayExtra(EXTRA_IDS)?.toList().orEmpty()
        val title = intent?.getStringExtra(EXTRA_TITLE).orEmpty()
        if (ids.isEmpty()) { stopSelf(); return START_NOT_STICKY }
        val offline = graph.offline
        NotificationManagerCompat.from(this).cancel(DONE_ID) // the last download's result is out of date
        wake = getSystemService(PowerManager::class.java)?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ShimaSanpo:offline-download")
            ?.apply { setReferenceCounted(false); acquire(WAKE_LIMIT_MS) }
        val work = scope.launch { offline.run(ids, title) }
        job = work
        scope.launch {
            // At most one notification update a second: a fast voice finishes several clips a second.
            while (work.isActive) {
                (offline.state.value as? DownloadState.Running)?.let { notify(progress(it.title, it.done, it.total)) }
                delay(1_000)
            }
        }
        work.invokeOnCompletion { finish(offline.state.value) }
        return START_NOT_STICKY
    }

    private fun offlineRunning(): Notification? =
        if (job?.isActive == true) (graph.offline.state.value as? DownloadState.Running)?.let { progress(it.title, it.done, it.total) } else null

    /** Android 15 and later stop `dataSync` services after six hours a day. */
    override fun onTimeout(startId: Int, fgsType: Int) {
        graph.offline.stopping("Android pauses long downloads after six hours. Open Offline downloads and tap Download to carry on.")
        job?.cancel() ?: stopSelf()
    }

    private fun finish(end: DownloadState) {
        wake?.let { if (it.isHeld) it.release() }
        wake = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        when (end) {
            is DownloadState.Finished -> notify(done("Offline audio ready", "${end.title}: ${"%,d".format(end.total)} clips are on this phone."), DONE_ID)
            // The learner who pressed Cancel needs no notification about it.
            is DownloadState.Stopped -> if (end.message != OfflineDownloads.CANCELLED) notify(done("Download stopped", end.message), DONE_ID)
            else -> {}
        }
        stopSelf()
    }

    override fun onDestroy() {
        wake?.let { if (it.isHeld) it.release() }
        scope.cancel()
        super.onDestroy()
    }

    private fun builder(): NotificationCompat.Builder {
        ensureChannel(this)
        val open = PendingIntent.getActivity(
            this, NOTIFICATION_ID,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra(MainActivity.EXTRA_OPEN_ROUTE, ROUTE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, CHANNEL).setSmallIcon(R.drawable.ic_stat_island).setContentIntent(open)
    }

    private fun progress(title: String, done: Int, total: Int): Notification {
        val cancel = PendingIntent.getService(this, 1, cancelIntent(this), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        return builder()
            .setContentTitle("Downloading audio for offline use")
            .setContentText(if (total > 0) "$title · ${"%,d".format(done)} of ${"%,d".format(total)} clips" else title)
            .setProgress(total, done, total == 0)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .addAction(0, "Cancel", cancel)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun done(title: String, text: String): Notification = builder()
        .setContentTitle(title)
        .setContentText(text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(text))
        .setAutoCancel(true)
        .build()

    private fun notify(n: Notification, id: Int = NOTIFICATION_ID) {
        try { NotificationManagerCompat.from(this).notify(id, n) } catch (_: SecurityException) { }
    }

    companion object {
        private const val CHANNEL = "downloads"
        private const val NOTIFICATION_ID = 41
        private const val DONE_ID = 42
        private const val ACTION_START = "com.elgansayer.shimasanpo.offline.START"
        private const val ACTION_CANCEL = "com.elgansayer.shimasanpo.offline.CANCEL"
        private const val EXTRA_IDS = "ids"
        private const val EXTRA_TITLE = "title"
        /** A safety net only: the download releases the lock when it ends. */
        private const val WAKE_LIMIT_MS = 12 * 60 * 60 * 1000L
        const val ROUTE = "offline"

        fun startIntent(context: Context, ids: List<String>, title: String): Intent =
            Intent(context, OfflineDownloadService::class.java).setAction(ACTION_START)
                .putExtra(EXTRA_IDS, ids.toTypedArray()).putExtra(EXTRA_TITLE, title)

        fun cancelIntent(context: Context): Intent = Intent(context, OfflineDownloadService::class.java).setAction(ACTION_CANCEL)

        private fun ensureChannel(context: Context) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            if (nm.getNotificationChannel(CHANNEL) == null) {
                nm.createNotificationChannel(NotificationChannel(CHANNEL, "Offline downloads", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Progress while audio downloads for offline use."
                })
            }
        }
    }
}
