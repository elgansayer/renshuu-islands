package com.elgansayer.renshuuislands.ai

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.elgansayer.renshuuislands.core.ai.RecognitionErrors

/** What this phone offers for speech recognition. */
data class RecognizerAvailability(
    /** An on-device recogniser exists (Android 12+). It may still lack the Japanese model. */
    val onDevice: Boolean,
    /** Some recognition service exists. It is treated as online: it may send audio to a server. */
    val online: Boolean,
) {
    companion object {
        fun of(context: Context): RecognizerAvailability = RecognizerAvailability(
            onDevice = Build.VERSION.SDK_INT >= 31 && runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(context) }.getOrDefault(false),
            online = runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false),
        )
    }
}

/**
 * One Japanese (ja-JP) recogniser. Must be used on the main thread. Final results only; partial
 * text is never shown. Nothing is recorded or kept: the service returns text.
 */
class JapaneseRecognizer(context: Context, val onDevice: Boolean, private val callbacks: Callbacks) {
    interface Callbacks {
        /** A final result (the top hypothesis). */
        fun onResult(text: String)
        /** A `SpeechRecognizer.ERROR_*` code; see [RecognitionErrors]. */
        fun onProblem(code: Int)
    }

    private val recognizer: SpeechRecognizer =
        if (onDevice && Build.VERSION.SDK_INT >= 31) SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
        else SpeechRecognizer.createSpeechRecognizer(context)

    private val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, LANGUAGE)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, LANGUAGE)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        if (onDevice) putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
    }

    init {
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.takeIf { it.isNotBlank() }
                if (text == null) callbacks.onProblem(RecognitionErrors.NO_MATCH) else callbacks.onResult(text)
            }
            override fun onError(error: Int) = callbacks.onProblem(error)
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
    }

    /** Starts (or restarts, after a result) listening. */
    fun listen() = recognizer.startListening(intent)

    /** Stops listening; the service still delivers a final result or an error. */
    fun finish() = runCatching { recognizer.stopListening() }

    /** Stops at once and frees the service. Later callbacks are not delivered. */
    fun release() {
        runCatching { recognizer.cancel() }
        runCatching { recognizer.destroy() }
    }

    /**
     * Asks the on-device service to download Japanese (Android 13+). Returns false when that is not
     * possible here; the learner can then add Japanese in the phone's settings.
     */
    fun downloadJapanese(): Boolean {
        if (!onDevice || Build.VERSION.SDK_INT < 33) return false
        return runCatching { recognizer.triggerModelDownload(intent) }.isSuccess
    }

    companion object {
        const val LANGUAGE = "ja-JP"
    }
}
