package com.elgansayer.renshuuislands.core.ai

import java.text.Normalizer

/**
 * Pure rules for the mic check (app.js 641-652 `micCheck`) and studio transcription (app.js 640
 * `startTranscription`, 658 `coachText`, 660 `sendChat`). Recognition text is compared, never
 * scored: a match only means the words were recognised.
 */
object SpeechRules {
    private val CLEAN = Regex("[${AiText.JS_SPACE}。、！？!?]")
    /** Extra marks a recogniser may add or drop, after width folding (NFKC turns ，． into ,.). */
    private val FOLD = Regex("[${AiText.JS_SPACE}。、！？!?,.・「」『』…]")

    /** app.js 649 `clean`: whitespace and 。、！？!? removed. */
    fun clean(text: String): String = text.replace(CLEAN, "")

    /** [clean] plus NFKC width folding, so half-width katakana or full-width digits still compare equal. */
    fun fold(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFKC).replace(FOLD, "")

    /**
     * app.js 649: the heard text matches when, cleaned, it equals any expected form (the line's
     * speech text or its kana). Width-folded forms are also compared. Empty speech never matches.
     */
    fun matches(heard: String, expected: List<String>): Boolean {
        if (clean(heard).isEmpty()) return false
        return expected.filter { clean(it).isNotEmpty() }.any { e -> clean(heard) == clean(e) || fold(heard) == fold(e) }
    }

    // app.js 643-651: mic-check wording.
    const val LISTENING = "Listening… say your Japanese answer."
    const val MATCHED = "Your words matched the sentence. Reveal it and judge your own speaking."
    const val CAPTURED = "Speech captured. Reveal the answer to compare. Recognition is not a pronunciation score."
    const val MIC_PERMISSION = "Microphone permission is needed for mic check."
    const val NO_SPEECH = "No usable speech was captured. Try again, or reveal the answer."
    const val MIC_UNAVAILABLE = "Mic check is unavailable here. Reveal and self-grade instead."
    const val MIC_UNSUPPORTED = "Speech recognition is not available on this phone. Say the sentence, then reveal and self-grade."

    /** The mic-check result line (app.js 649). */
    fun micResult(heard: String, expected: List<String>): String = if (matches(heard, expected)) MATCHED else CAPTURED

    // app.js 640 and 603: studio transcription wording.
    const val SPOKEN_PLACEHOLDER = "[Spoken transcript captured]"
    const val SPOKEN_TURN = "Your spoken turn"
    const val CAPTURED_HIDDEN = "Your spoken transcript is captured. Original text stays hidden until the coach returns kana."
    const val CAPTURED_KANA = "Your words have been captured."
    const val READY_FOR_COACH = "Your spoken words are ready for the coach."
    const val TRANSCRIBE_BLOCKED = "Speech recognition is blocked here. You can still type in kana."
    const val TRANSCRIBE_PAUSED = "Transcription paused. You can try again, or type in kana."
    const val TRANSCRIBE_UNSUPPORTED = "This phone cannot transcribe speech here. Type your words in kana to get feedback."
    const val TRANSCRIBE_UNAVAILABLE = "Transcription is unavailable here. Type your words in kana for feedback."

    /** What the coach text box shows for a transcript: the text if kana-only, else the placeholder (app.js 640). */
    fun boxText(transcript: String): String = if (AiText.HAN.containsMatchIn(transcript)) SPOKEN_PLACEHOLDER else transcript

    /** The status line after a transcript arrives (app.js 640). */
    fun capturedStatus(transcript: String): String = if (AiText.HAN.containsMatchIn(transcript)) CAPTURED_HIDDEN else CAPTURED_KANA

    /** app.js 658 `coachText`: the placeholder stands for the hidden transcript; typed text is trimmed. */
    fun coachText(typed: String, spoken: String): String = if (typed == SPOKEN_PLACEHOLDER) spoken else AiText.jsTrim(typed)

    /** app.js 660: what the chat log shows for the learner's turn (never kanji). */
    fun visibleTurn(text: String): String = if (AiText.HAN.containsMatchIn(text)) SPOKEN_TURN else text

    /** Heard text that may be shown: kana-only text, or null when it contains kanji. */
    fun showable(heard: String): String? = AiText.jsTrim(heard).takeIf { it.isNotEmpty() && !AiText.HAN.containsMatchIn(it) }

    /** app.js 640: final results of one session joined with spaces. */
    fun join(parts: List<String>): String = parts.map(AiText::jsTrim).filter { it.isNotEmpty() }.joinToString(" ")

    /** app.js 639: recordings and transcription stop after one minute. */
    const val LIMIT_SECONDS = 60

    /** app.js 603 timer: `mm:ss`. */
    fun timer(seconds: Int): String = String.format(java.util.Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60)

    /** A spoken form of [timer] for accessibility ("12 seconds", "1 minute"). */
    fun timerSpoken(seconds: Int): String = when {
        seconds >= 60 && seconds % 60 == 0 -> "${seconds / 60} minute" + if (seconds / 60 == 1) "" else "s"
        seconds >= 60 -> "${seconds / 60} minute ${seconds % 60} seconds"
        else -> "$seconds second" + if (seconds == 1) "" else "s"
    }
}

/** Why a recognition session ended without a result. */
enum class RecognitionProblem { PERMISSION, NO_SPEECH, NETWORK, LANGUAGE_MISSING, BUSY, OTHER }

/**
 * Android `SpeechRecognizer.ERROR_*` codes (kept as numbers so this stays pure JVM) mapped to
 * problems and wording for the mic check and studio transcription.
 */
object RecognitionErrors {
    const val NETWORK_TIMEOUT = 1
    const val NETWORK = 2
    const val AUDIO = 3
    const val SERVER = 4
    const val CLIENT = 5
    const val SPEECH_TIMEOUT = 6
    const val NO_MATCH = 7
    const val RECOGNIZER_BUSY = 8
    const val INSUFFICIENT_PERMISSIONS = 9
    const val TOO_MANY_REQUESTS = 10
    const val SERVER_DISCONNECTED = 11
    const val LANGUAGE_NOT_SUPPORTED = 12
    const val LANGUAGE_UNAVAILABLE = 13

    fun problem(code: Int): RecognitionProblem = when (code) {
        INSUFFICIENT_PERMISSIONS -> RecognitionProblem.PERMISSION
        SPEECH_TIMEOUT, NO_MATCH -> RecognitionProblem.NO_SPEECH
        NETWORK_TIMEOUT, NETWORK, SERVER, SERVER_DISCONNECTED -> RecognitionProblem.NETWORK
        LANGUAGE_NOT_SUPPORTED, LANGUAGE_UNAVAILABLE -> RecognitionProblem.LANGUAGE_MISSING
        RECOGNIZER_BUSY, TOO_MANY_REQUESTS -> RecognitionProblem.BUSY
        else -> RecognitionProblem.OTHER
    }

    const val LANGUAGE_TEXT = "Japanese speech recognition is not installed on this phone. Add Japanese to your phone's speech recognition (offline speech) languages, or type instead."
    const val NETWORK_TEXT = "The speech recognition service could not be reached. Check your connection, then try again."
    const val BUSY_TEXT = "The speech recognition service is busy. Wait a moment, then try again."

    /** app.js 650 wording for the mic check, with Android-specific causes. */
    fun micCheck(problem: RecognitionProblem): String = when (problem) {
        RecognitionProblem.PERMISSION -> SpeechRules.MIC_PERMISSION
        RecognitionProblem.LANGUAGE_MISSING -> LANGUAGE_TEXT
        RecognitionProblem.NETWORK -> NETWORK_TEXT
        RecognitionProblem.BUSY -> BUSY_TEXT
        RecognitionProblem.NO_SPEECH, RecognitionProblem.OTHER -> SpeechRules.NO_SPEECH
    }

    /** app.js 640 wording for studio transcription, with Android-specific causes. */
    fun transcription(problem: RecognitionProblem): String = when (problem) {
        RecognitionProblem.PERMISSION -> SpeechRules.TRANSCRIBE_BLOCKED
        RecognitionProblem.LANGUAGE_MISSING -> LANGUAGE_TEXT
        RecognitionProblem.NETWORK -> NETWORK_TEXT
        RecognitionProblem.BUSY -> BUSY_TEXT
        RecognitionProblem.NO_SPEECH, RecognitionProblem.OTHER -> SpeechRules.TRANSCRIBE_PAUSED
    }
}

/**
 * Which recogniser one session uses. On-device recognition is preferred; an online recogniser is
 * used only after the learner agrees to [AiTerms.onlineSpeech].
 */
enum class RecognizerChoice { ON_DEVICE, ONLINE, NEEDS_CONSENT, NONE }

object RecognizerPolicy {
    /**
     * [onDevice]: an on-device recogniser exists (API 31+). [onDeviceLacksJapanese]: it reported
     * that Japanese is not installed. [online]: some other recognition service exists.
     */
    fun choose(onDevice: Boolean, onDeviceLacksJapanese: Boolean, online: Boolean, onlineConsented: Boolean): RecognizerChoice = when {
        onDevice && !onDeviceLacksJapanese -> RecognizerChoice.ON_DEVICE
        online && onlineConsented -> RecognizerChoice.ONLINE
        online -> RecognizerChoice.NEEDS_CONSENT
        else -> RecognizerChoice.NONE
    }
}

/**
 * Guards a recogniser's asynchronous callbacks (app.js 646-651 `recognition!==rec`; app.test.mjs
 * 299 and 312). Each session gets a token; results, errors and end events of an older session are
 * ignored, and an older session's late end cannot clear the active one, so stopping (for example
 * when the app goes to the background) always reaches the microphone that is really on.
 */
class RecognitionGate {
    private var current = 0
    private var active = false

    /** Starts a session (including a pending permission request) and returns its token. */
    fun begin(): Int { current++; active = true; return current }

    /** True while [token] is the active session. */
    fun isCurrent(token: Int): Boolean = active && token == current

    /** An end event. Returns true only when it ended the active session. */
    fun ended(token: Int): Boolean {
        if (!isCurrent(token)) return false
        active = false
        return true
    }

    /** Stops whatever is active. Returns its token (the caller stops that recogniser), or null. */
    fun stop(): Int? {
        val t = if (active) current else null
        current++
        active = false
        return t
    }

    val isActive: Boolean get() = active
}
