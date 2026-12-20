package com.elgansayer.renshuuislands.ui.ai

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elgansayer.renshuuislands.ai.AiPrefs
import com.elgansayer.renshuuislands.ai.AiPrefsState
import com.elgansayer.renshuuislands.ai.JapaneseRecognizer
import com.elgansayer.renshuuislands.ai.RecognizerAvailability
import com.elgansayer.renshuuislands.core.ai.AiTerms
import com.elgansayer.renshuuislands.core.ai.RecognitionErrors
import com.elgansayer.renshuuislands.core.ai.RecognitionGate
import com.elgansayer.renshuuislands.core.ai.RecognitionProblem
import com.elgansayer.renshuuislands.core.ai.RecognizerChoice
import com.elgansayer.renshuuislands.core.ai.RecognizerPolicy
import com.elgansayer.renshuuislands.core.ai.SpeechRules
import com.elgansayer.renshuuislands.ui.AppModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** A one-utterance mic check (app.js 641) or up to a minute of transcription (app.js 640). */
enum class CaptureMode { MIC_CHECK, TRANSCRIBE }

/**
 * One microphone at a time for Japanese recognition. Permission is asked only when the learner
 * starts; leaving the screen or sending the app to the background stops the microphone at once,
 * and callbacks from an older session are ignored ([RecognitionGate]).
 */
@Stable
class SpeechCapture internal constructor(
    private val context: Context,
    private val mode: CaptureMode,
    private val scope: CoroutineScope,
) {
    var listening by mutableStateOf(false); private set
    var waiting by mutableStateOf(false); private set
    var status by mutableStateOf<String?>(null)
    var seconds by mutableIntStateOf(0); private set
    var lacksJapanese by mutableStateOf(false); private set
    var availability by mutableStateOf(RecognizerAvailability(onDevice = false, online = false)); internal set
    var probed by mutableStateOf(false); internal set
    var onlineConsented by mutableStateOf(false); internal set

    /** Receives recognised text; returns a new status line, or null to keep the current one. */
    internal var onText: (String) -> String? = { null }
    internal var beforeStart: () -> Unit = {}
    internal var requestPermission: () -> Unit = {}
    /**
     * Native hands-free turns: when true, transcription ends at the first pause after speech and
     * [onTurnEnd] receives the turn, instead of listening on until Finish. It receives null when
     * the session ends without a turn (silence, an error, no permission), so the caller never waits
     * for a turn that will not come. [cancel] reports nothing.
     */
    internal var singleTurn: Boolean = false
    internal var onTurnEnd: (String?) -> Unit = {}

    private fun noTurn() { if (singleTurn && mode == CaptureMode.TRANSCRIBE) onTurnEnd(null) }

    val choice: RecognizerChoice get() = RecognizerPolicy.choose(availability.onDevice, lacksJapanese, availability.online, onlineConsented)
    val busy: Boolean get() = listening || waiting

    private val gate = RecognitionGate()
    private var token = 0
    private var recognizer: JapaneseRecognizer? = null
    private var downloader: JapaneseRecognizer? = null
    private var timer: Job? = null
    private var wanted = false
    private var onDeviceSession = false
    private val segments = ArrayList<String>()

    fun toggle() = if (busy) finish() else start()

    fun start() {
        if (busy) return
        when (choice) {
            RecognizerChoice.NONE -> { status = if (mode == CaptureMode.MIC_CHECK) SpeechRules.MIC_UNSUPPORTED else SpeechRules.TRANSCRIBE_UNSUPPORTED; noTurn(); return }
            RecognizerChoice.NEEDS_CONSENT -> { status = NEEDS_CONSENT; noTurn(); return }
            else -> Unit
        }
        beforeStart()
        val t = gate.begin()
        token = t
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) begin(t)
        else { waiting = true; requestPermission() }
    }

    internal fun permissionResult(granted: Boolean) {
        val t = token
        // A late answer after the screen was left or hidden must not turn the microphone on.
        if (!gate.isCurrent(t)) return
        waiting = false
        if (!granted) {
            gate.ended(t)
            status = if (mode == CaptureMode.MIC_CHECK) SpeechRules.MIC_PERMISSION else PERMISSION_TRANSCRIBE
            noTurn()
            return
        }
        begin(t)
    }

    private fun begin(t: Int) {
        val onDevice = choice == RecognizerChoice.ON_DEVICE
        val rec = try { JapaneseRecognizer(context, onDevice, callbacks(t)) } catch (_: Exception) {
            gate.ended(t)
            status = unavailable()
            noTurn()
            return
        }
        recognizer = rec
        onDeviceSession = onDevice
        segments.clear()
        wanted = true
        seconds = 0
        listening = true
        status = if (mode == CaptureMode.MIC_CHECK) SpeechRules.LISTENING else LISTENING_LONG
        timer = scope.launch {
            while (true) {
                delay(1000)
                seconds++
                if (seconds >= SpeechRules.LIMIT_SECONDS) { finish(); break }
            }
        }
        try { rec.listen() } catch (_: Exception) { end(t, unavailable()) }
    }

    private fun callbacks(t: Int) = object : JapaneseRecognizer.Callbacks {
        override fun onResult(text: String) {
            if (!gate.isCurrent(t)) return
            if (mode == CaptureMode.MIC_CHECK) {
                onText(text)?.let { status = it }
                end(t, null)
                return
            }
            segments += text
            val joined = SpeechRules.join(segments)
            status = onText(joined) ?: SpeechRules.capturedStatus(joined)
            if (singleTurn && joined.isNotBlank()) { end(t, null); return }
            if (wanted && seconds < SpeechRules.LIMIT_SECONDS) relisten(t) else end(t, null)
        }

        override fun onProblem(code: Int) {
            if (!gate.isCurrent(t)) return
            val problem = RecognitionErrors.problem(code)
            if (mode == CaptureMode.TRANSCRIBE) {
                // A pause while thinking: keep listening until Finish or the minute is up.
                if (problem == RecognitionProblem.NO_SPEECH && wanted && seconds < SpeechRules.LIMIT_SECONDS) { relisten(t); return }
                // Some services report a client error after Finish; keep what was already captured.
                if (segments.isNotEmpty() && problem != RecognitionProblem.PERMISSION && problem != RecognitionProblem.LANGUAGE_MISSING) { end(t, null); return }
            }
            if (problem == RecognitionProblem.LANGUAGE_MISSING && onDeviceSession) lacksJapanese = true
            end(t, if (mode == CaptureMode.MIC_CHECK) RecognitionErrors.micCheck(problem) else RecognitionErrors.transcription(problem))
        }
    }

    private fun relisten(t: Int) {
        scope.launch {
            delay(150)
            if (gate.isCurrent(t) && wanted) {
                try { recognizer?.listen() } catch (_: Exception) { end(t, SpeechRules.TRANSCRIBE_PAUSED) }
            }
        }
    }

    private fun end(t: Int, message: String?) {
        if (!gate.ended(t)) return
        stopHardware()
        if (message != null) status = message
        else if (mode == CaptureMode.TRANSCRIBE && segments.isEmpty()) status = SpeechRules.TRANSCRIBE_PAUSED
        if (singleTurn && mode == CaptureMode.TRANSCRIBE) onTurnEnd(SpeechRules.join(segments).takeIf { it.isNotBlank() })
    }

    /** "Finish speaking": the service still returns what it heard. */
    fun finish() {
        if (waiting) { cancel(); status = null; return }
        if (!listening) return
        wanted = false
        recognizer?.finish()
        val t = token
        scope.launch {
            delay(3000)
            if (gate.isCurrent(t)) end(t, null)
        }
    }

    /** Stops immediately (screen left, app in the background). Late callbacks are ignored. */
    fun cancel() {
        gate.stop()
        stopHardware()
        downloader?.release()
        downloader = null
    }

    private fun stopHardware() {
        timer?.cancel()
        timer = null
        recognizer?.release()
        recognizer = null
        listening = false
        waiting = false
        wanted = false
    }

    /** Asks the on-device service for Japanese (Android 13+). */
    fun downloadJapanese() {
        val d = runCatching {
            JapaneseRecognizer(context, true, object : JapaneseRecognizer.Callbacks {
                override fun onResult(text: String) {}
                override fun onProblem(code: Int) {}
            })
        }.getOrNull()
        downloader?.release()
        downloader = d
        status = if (d?.downloadJapanese() == true) {
            lacksJapanese = false
            "Your phone is adding Japanese to on-device recognition. This can take a few minutes; then try again."
        } else RecognitionErrors.LANGUAGE_TEXT
    }

    val canDownloadJapanese: Boolean get() = lacksJapanese && availability.onDevice && android.os.Build.VERSION.SDK_INT >= 33

    private fun unavailable() = if (mode == CaptureMode.MIC_CHECK) SpeechRules.MIC_UNAVAILABLE else SpeechRules.TRANSCRIBE_UNAVAILABLE

    companion object {
        const val NEEDS_CONSENT = "This phone has no on-device Japanese recognition. Agree to online speech recognition below to use the microphone, or type instead."
        const val PERMISSION_TRANSCRIBE = "Microphone access was not granted. You can still type your words in kana."
        const val LISTENING_LONG = "Listening… speak for up to a minute, then choose Finish speaking."
    }
}

/**
 * Remembers a [SpeechCapture] for this screen: wires the permission request, the learner's
 * online-recognition consent, and stops the microphone when the screen stops or leaves.
 */
@Composable
internal fun rememberSpeechCapture(model: AppModel, mode: CaptureMode, onText: (String) -> String?): SpeechCapture {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val capture = remember { SpeechCapture(context, mode, scope) }
    val prefs = remember { AiPrefs(context) }
    val ai by prefs.state.collectAsStateWithLifecycle(initialValue = AiPrefsState())
    val latest by rememberUpdatedState(onText)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { capture.permissionResult(it) }
    SideEffect {
        capture.onlineConsented = ai.accepts(AiTerms.onlineSpeech)
        capture.onText = { latest(it) }
        capture.beforeStart = { model.preview.stop(); model.player.pause() }
        capture.requestPermission = { launcher.launch(Manifest.permission.RECORD_AUDIO) }
    }
    LaunchedEffect(Unit) {
        capture.availability = RecognizerAvailability.of(context)
        capture.probed = true
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { capture.cancel() }
    DisposableEffect(Unit) { onDispose { capture.cancel() } }
    return capture
}
