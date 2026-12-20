package com.elgansayer.renshuuislands.ui.course

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.elgansayer.renshuuislands.ui.SecondaryButton
import com.elgansayer.renshuuislands.ui.theme.Ri
import kotlinx.coroutines.delay
import java.io.File

/**
 * `record` and `my-voice` for a spoken retelling (app.js:639). Recording starts only after the
 * learner grants the microphone and stops after 60 seconds. The take stays in app-private cache,
 * is replaced by the next one and is never uploaded or scored.
 */
@Composable
internal fun RetellRecorder(ctl: CourseController, unitId: String) {
    val context = LocalContext.current
    val file = remember { File(context.cacheDir, "retell.m4a") }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    // Which retelling the saved take belongs to (`ui.recordFor`).
    var takeFor by rememberSaveable { mutableStateOf<String?>(null) }
    var seconds by remember { mutableIntStateOf(0) }
    var denied by remember { mutableStateOf(false) }

    fun finish() {
        val r = recorder ?: return
        val ok = runCatching { r.stop() }.isSuccess
        r.release()
        recorder = null
        takeFor = if (ok && file.length() > 0) "retell-$unitId" else takeFor
        if (!ok) ctl.model.toast("The microphone could not finish the recording. Try again.")
    }

    fun start() {
        ctl.stopAudio()
        ctl.model.player.pause()
        player?.release(); player = null
        val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
        try {
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioSamplingRate(44_100)
            r.setOutputFile(file.path)
            r.prepare()
            r.start()
            seconds = 0
            takeFor = null
            recorder = r
        } catch (e: Exception) {
            r.release()
            ctl.model.toast("The microphone is unavailable. Check the app’s microphone permission.")
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        denied = !ok
        if (ok) start() else ctl.model.toast("Microphone access was not granted. You can still listen and practise without recording.")
    }

    val active = recorder
    LaunchedEffect(active) {
        while (active != null && recorder === active) {
            delay(1000)
            if (recorder !== active) break
            seconds++
            if (seconds >= 60) finish()
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            recorder?.let { runCatching { it.stop() }; it.release() }
            recorder = null
            player?.release(); player = null
            file.delete()
        }
    }

    if (denied) Text("Microphone access is off. You can allow it in Android settings for Renshuu Islands.", color = Ri.c.red, style = MaterialTheme.typography.bodySmall)
    Buttons {
        if (recorder == null) SecondaryButton("Record a reply", {
            if (granted(context)) start() else permission.launch(Manifest.permission.RECORD_AUDIO)
        }, icon = Icons.Filled.Mic)
        else SecondaryButton("Stop · ${seconds}s", { finish() }, icon = Icons.Filled.Stop, selected = true)
        SecondaryButton("Play my reply", {
            ctl.stopAudio()
            player?.release()
            player = runCatching { MediaPlayer().apply { setDataSource(file.path); prepare(); start() } }
                .onFailure { ctl.model.toast("Your recording could not be played.") }.getOrNull()
        }, icon = Icons.Filled.PlayArrow, enabled = recorder == null && takeFor == "retell-$unitId" && file.exists())
    }
}

private fun granted(c: Context) = ContextCompat.checkSelfPermission(c, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
