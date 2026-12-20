package com.elgansayer.renshuuislands.ui.lesson

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.elgansayer.renshuuislands.core.walk.Lang
import com.elgansayer.renshuuislands.ui.AppModel
import com.elgansayer.renshuuislands.ui.PreviewPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * One foreground practice loop at a time (the web's `run`/`runKind`, app.js `stopRun`), built on
 * the app's preview player. Each clip is played on its own with no automatic credit, so the loop
 * credits a line only when its Japanese clip reports `onDone(true)`.
 */
class LessonRunner internal constructor(private val model: AppModel, private val scope: CoroutineScope) {
    /** "shadow" or "pattern" while a loop runs, else null. */
    var kind by mutableStateOf<String?>(null)
        private set
    /** `#player-status` text and `#loop-progress` fraction. */
    var status by mutableStateOf("")
    var fraction by mutableFloatStateOf(0f)
    /** Index of the card being played (the web's `is-playing`), or -1. */
    var current by mutableIntStateOf(-1)
    private var job: Job? = null

    val running: Boolean get() = kind != null

    /** app.js `stopRun`: cancel the loop and silence the preview. */
    fun stop() {
        val j = job ?: return
        job = null
        kind = null
        current = -1
        fraction = 0f
        j.cancel()
        model.preview.stop()
    }

    fun start(kind: String, block: suspend LessonRunner.() -> Unit) {
        stop()
        this.kind = kind
        lateinit var j: Job
        j = scope.launch(start = CoroutineStart.LAZY) {
            try { block() } finally {
                if (job === j) { job = null; this@LessonRunner.kind = null; current = -1 }
            }
        }
        job = j
        j.start()
    }

    /** Plays one clip; true only when it played to the end. Never credits by itself. */
    suspend fun speak(key: String, text: String, lang: Lang): Boolean = suspendCancellableCoroutine { c ->
        model.preview.play(key, listOf(PreviewPlayer.Part(text, lang, null))) { ok -> if (c.isActive) c.resume(ok) }
    }

    /** app.js `pauseGap`: a timed pause with a countdown ("Your turn · 1.4s"). */
    suspend fun pause(ms: Int, label: String) {
        val start = SystemClock.elapsedRealtime()
        val end = start + ms
        while (true) {
            val remaining = (end - SystemClock.elapsedRealtime()).coerceAtLeast(0)
            status = "$label · ${"%.1f".format(java.util.Locale.UK, remaining / 1000.0)}s"
            fraction = if (ms > 0) (ms - remaining).toFloat() / ms else 1f
            if (remaining == 0L) break
            delay(minOf(150L, remaining))
        }
    }
}

@Composable
fun rememberLessonRunner(model: AppModel): LessonRunner {
    val scope = rememberCoroutineScope()
    val runner = remember(model) { LessonRunner(model, scope) }
    DisposableEffect(runner) { onDispose { runner.stop() } }
    return runner
}

/** The web's `single(text, lang)`: stop any loop, then say one clip. No listening credit. */
fun AppModel.single(runner: LessonRunner, key: String, text: String, lang: Lang) {
    runner.stop()
    preview.play(key, listOf(PreviewPlayer.Part(text, lang, null)))
}
