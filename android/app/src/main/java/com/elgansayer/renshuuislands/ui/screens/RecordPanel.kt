package com.elgansayer.renshuuislands.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.elgansayer.renshuuislands.core.content.Sentence
import com.elgansayer.renshuuislands.core.walk.Lang
import com.elgansayer.renshuuislands.ui.AppModel
import com.elgansayer.renshuuislands.ui.RiCard
import com.elgansayer.renshuuislands.ui.SecondaryButton
import com.elgansayer.renshuuislands.ui.theme.Ri
import java.io.File

/**
 * Record yourself and compare with the model. Recording happens only while this screen is open,
 * after the learner grants the microphone permission. The file stays in app-private cache and is
 * replaced by the next recording; nothing is uploaded or scored.
 */
@Composable
fun RecordPanel(model: AppModel, line: Sentence) {
    val context = LocalContext.current
    val t = Ri.c
    val file = remember { File(context.cacheDir, "recording.m4a") }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var hasTake by remember(line.id) { mutableStateOf(false) }
    var denied by remember { mutableStateOf(false) }

    fun stopAll() {
        recorder?.let { runCatching { it.stop() }; it.release() }
        recorder = null
        player?.release(); player = null
    }

    fun start() {
        stopAll()
        model.preview.stop()
        model.player.pause()
        val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
        try {
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioSamplingRate(44_100)
            r.setOutputFile(file.path)
            r.prepare()
            r.start()
            recorder = r
        } catch (e: Exception) {
            r.release()
            model.toast("The microphone could not start.")
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        denied = !ok
        if (ok) start()
    }

    // Recordings are only for the moment: delete when the line or screen changes.
    DisposableEffect(line.id) { onDispose { stopAll(); file.delete() } }

    RiCard {
        Text("Record yourself", style = MaterialTheme.typography.titleSmall, color = t.text)
        Text("Say the line, then compare it with the model. Recordings stay on this phone.", style = MaterialTheme.typography.bodySmall, color = t.muted)
        if (denied) Text("Microphone access is off. You can allow it in Android settings for Renshuu Islands.", color = t.red, style = MaterialTheme.typography.bodySmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (recorder == null) {
                SecondaryButton("Record", {
                    if (granted(context)) start() else permission.launch(Manifest.permission.RECORD_AUDIO)
                }, icon = Icons.Filled.Mic)
            } else {
                SecondaryButton("Stop recording", { recorder?.let { runCatching { it.stop() }; it.release() }; recorder = null; hasTake = file.length() > 0 }, icon = Icons.Filled.Stop, selected = true)
            }
            SecondaryButton("Play my recording", {
                player?.release()
                player = MediaPlayer().apply { setDataSource(file.path); prepare(); start() }
            }, icon = Icons.Filled.PlayArrow, enabled = hasTake && recorder == null)
            SecondaryButton("Play the model", { model.preview.line(line, Lang.JA) }, enabled = recorder == null)
        }
    }
}

private fun granted(c: Context) = ContextCompat.checkSelfPermission(c, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
