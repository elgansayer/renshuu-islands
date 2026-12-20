package com.elgansayer.renshuuislands.notify

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.elgansayer.renshuuislands.MainActivity
import com.elgansayer.renshuuislands.R
import com.elgansayer.renshuuislands.core.time.ReminderTime
import com.elgansayer.renshuuislands.data.NativeSettings
import com.elgansayer.renshuuislands.graph
import kotlinx.coroutines.launch
import java.time.ZoneId

/**
 * Native: the daily practice reminder and the end of an outside-listening timer. Both are
 * inexact alarms (`setWindow`), so no exact-alarm permission is needed; they may arrive a few
 * minutes late. Nothing is shown when notifications are not allowed.
 */
object Reminders {
    const val CHANNEL = "practice"
    const val ACTION_DAILY = "com.elgansayer.renshuuislands.action.DAILY_REMINDER"
    const val ACTION_LISTENING = "com.elgansayer.renshuuislands.action.LISTENING_DONE"
    private const val ID_DAILY = 4101
    private const val ID_LISTENING = 4102
    private const val DAILY_WINDOW_MS = 10 * 60_000L
    private const val LISTENING_WINDOW_MS = 60_000L

    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun alarm(context: Context, action: String, code: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context, code, Intent(context, ReminderReceiver::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    /** Schedules the next daily reminder, or cancels it when it is off. */
    fun scheduleDaily(context: Context, settings: NativeSettings, nowMs: Long = System.currentTimeMillis()) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = alarm(context, ACTION_DAILY, ID_DAILY)
        if (!settings.reminderOn || !ReminderTime.valid(settings.reminderMinute)) { am.cancel(pi); return }
        am.setWindow(AlarmManager.RTC_WAKEUP, ReminderTime.next(nowMs, ZoneId.systemDefault(), settings.reminderMinute), DAILY_WINDOW_MS, pi)
    }

    /**
     * Schedules the end-of-timer notice at [endsAt] (wall clock), or cancels it when 0. Android may
     * widen an inexact alarm's window (up to 75% of the delay, at most 10 minutes), so while the
     * timer runs a silent notification counts down to the exact end.
     */
    fun scheduleListening(context: Context, endsAt: Long) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = alarm(context, ACTION_LISTENING, ID_LISTENING)
        if (endsAt <= 0) { am.cancel(pi); NotificationManagerCompat.from(context).cancel(ID_LISTENING); return }
        am.setWindow(AlarmManager.RTC_WAKEUP, endsAt, LISTENING_WINDOW_MS, pi)
        val left = endsAt - System.currentTimeMillis()
        if (left > 0) {
            show(context, ID_LISTENING, "Listening", "Listen in your video or podcast app. Open Renshuu Islands to stop and rate.", "listening") {
                setUsesChronometer(true).setChronometerCountDown(true).setWhen(endsAt).setShowWhen(true)
                    .setOngoing(true).setSilent(true).setAutoCancel(false).setTimeoutAfter(left)
                    .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            }
        }
    }

    private fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Practice reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "The daily practice reminder and the end of a listening timer."
            })
        }
    }

    internal fun show(context: Context, id: Int, title: String, text: String, route: String?, extra: NotificationCompat.Builder.() -> Unit = {}) {
        if (!canNotify(context)) return
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context, id,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP).apply { route?.let { putExtra(MainActivity.EXTRA_OPEN_ROUTE, it) } },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_island)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .apply(extra)
            .build()
        try { NotificationManagerCompat.from(context).notify(id, n) } catch (_: SecurityException) { }
    }

    internal fun showDaily(context: Context) = show(
        context, ID_DAILY, "Time for Japanese",
        "A few minutes counts: listen, repeat, then say your sentences from memory.", null,
    )

    internal fun showListeningDone(context: Context) = show(
        context, ID_LISTENING, "Listening time is up",
        "How much did you understand? Log it to see your progress over the weeks.", "listening",
    )
}

/** Fires the reminders and re-schedules them after a restart, an update or a clock change. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val done = goAsync()
        app.graph.scope.launch {
            try {
                val n = app.graph.prefs.current()
                when (intent.action) {
                    Reminders.ACTION_DAILY -> {
                        if (n.reminderOn) Reminders.showDaily(app)
                        Reminders.scheduleDaily(app, n)
                    }
                    Reminders.ACTION_LISTENING -> if (n.listeningEndsAt > 0) Reminders.showListeningDone(app)
                    else -> {
                        Reminders.scheduleDaily(app, n)
                        if (n.listeningEndsAt > System.currentTimeMillis()) Reminders.scheduleListening(app, n.listeningEndsAt)
                    }
                }
            } finally {
                done.finish()
            }
        }
    }
}
