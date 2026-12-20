package com.elgansayer.shimasanpo.tts

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.elgansayer.shimasanpo.core.audio.Wav
import com.elgansayer.shimasanpo.core.playback.RenderRequest
import com.elgansayer.shimasanpo.core.playback.RenderedClip
import com.elgansayer.shimasanpo.core.playback.SpeechFailure
import com.elgansayer.shimasanpo.core.playback.SpeechRenderer
import com.elgansayer.shimasanpo.core.walk.Lang
import com.elgansayer.shimasanpo.data.NativeSettings
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** Voice choice rules shared by the renderer and the voice check screen. */
object VoiceRules {
    fun matches(v: Voice, lang: Lang): Boolean = when (lang) {
        Lang.JA -> v.locale.language == "ja"
        Lang.EN -> v.locale.language == "en"
    }

    fun isLocal(v: Voice): Boolean =
        !v.isNetworkConnectionRequired && !v.features.orEmpty().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)

    /** Best offline voice: preferred name, then UK (or Japan), then quality and latency. */
    fun choose(voices: Collection<Voice>, lang: Lang, preferred: String?): Voice? {
        val local = voices.filter { matches(it, lang) && isLocal(it) }
        preferred?.takeIf { it.isNotEmpty() }?.let { name -> local.firstOrNull { it.name == name }?.let { return it } }
        val country = if (lang == Lang.JA) "JP" else "GB"
        return local.sortedWith(
            compareByDescending<Voice> { it.locale.country == country }
                .thenByDescending { it.quality }
                .thenBy { it.latency }
                .thenBy { it.name },
        ).firstOrNull()
    }

    fun locale(lang: Lang): Locale = if (lang == Lang.JA) Locale.JAPAN else Locale.UK
}

/**
 * Renders speech with on-device Android TextToSpeech to app-private WAV files. Each language has
 * its own TextToSpeech instance (no language switching on a shared synthesiser) and its own lock.
 */
class DeviceSpeechRenderer(
    private val context: Context,
    private val cache: ClipCache,
    private val settings: () -> NativeSettings,
) : SpeechRenderer {

    private val synths = ConcurrentHashMap<Lang, Synth>()
    private val initLock = Mutex()

    override fun pin(keys: Set<String>) = cache.pin(keys)

    override suspend fun render(request: RenderRequest): RenderedClip {
        if (request.text.isBlank()) throw SpeechFailure.CorruptAudio("Empty speech text.")
        // reset() (a Voices check, or a newly chosen voice) can release a voice while a line is being
        // rendered with it. That is not a speech failure: render again with the fresh voice.
        var attempt = 1
        while (true) {
            val synth = synthFor(request.lang)
            try {
                return renderWith(synth, request)
            } catch (e: SpeechFailure.EngineUnavailable) {
                if (!synth.released || attempt++ >= RELEASE_RETRIES) throw e
            }
        }
    }

    /** Cache keys for [lang] text with the voice now chosen, exactly as [render] keys its clips. */
    suspend fun keys(lang: Lang, speed: Float): (String) -> String {
        val synth = synthFor(lang)
        val voice = synth.voice ?: throw missing(lang)
        return { text -> key(synth, voice, lang, speed, text) }
    }

    private fun key(synth: Synth, voice: Voice, lang: Lang, speed: Float, text: String): String =
        listOf("v1", "device", synth.engine, synth.engineVersion, voice.name, lang.tag, "%.2f".format(Locale.ROOT, speed), "wav16", text).joinToString("|")

    private suspend fun renderWith(synth: Synth, request: RenderRequest): RenderedClip {
        val voice = synth.voice ?: throw missing(request.lang)
        val key = key(synth, voice, request.lang, request.speed, request.text)
        withContext(Dispatchers.IO) { cache.lookup(key) }?.let { (file, info) ->
            return RenderedClip(file.toURI().toString(), info.durationMs, key, fromCache = true)
        }
        return withContext(Dispatchers.IO) {
            if (cache.usableBytes() < MIN_FREE_BYTES) {
                cache.trim(extraNeeded = MIN_FREE_BYTES)
                if (cache.usableBytes() < MIN_FREE_BYTES) throw SpeechFailure.LowStorage("Your phone is almost out of storage. Free some space, then tap Play.")
            }
            val tmp = cache.newTempFile()
            try {
                synth.synthesize(request.text, request.speed, tmp)
                val (file, info) = try { cache.publish(key, tmp) } catch (e: Wav.Invalid) {
                    throw SpeechFailure.CorruptAudio("The voice produced unusable audio (${e.message}).")
                }
                RenderedClip(file.toURI().toString(), info.durationMs, key, fromCache = false)
            } finally {
                tmp.delete()
            }
        }
    }

    private fun missing(lang: Lang) = SpeechFailure.VoiceMissing(
        lang,
        if (lang == Lang.JA) "No offline Japanese voice is installed. Open Voices to install one, then tap Retry."
        else "No offline UK English voice is installed. Open Voices to install one, then tap Retry.",
    )

    private suspend fun synthFor(lang: Lang): Synth {
        val prefs = settings()
        val engine = if (lang == Lang.JA) prefs.jaEngine else prefs.enEngine
        val voiceName = if (lang == Lang.JA) prefs.jaVoice else prefs.enVoice
        synths[lang]?.let { s -> if (s.alive && s.requestedEngine == engine && s.requestedVoice == voiceName) return s }
        return initLock.withLock {
            synths[lang]?.let { s -> if (s.alive && s.requestedEngine == engine && s.requestedVoice == voiceName) return@withLock s }
            synths.remove(lang)?.shutdown()
            val s = Synth(context, lang, engine, voiceName)
            s.start()
            synths[lang] = s
            s
        }
    }

    /** Drops voice instances so the next clip picks up a newly installed or chosen voice. */
    fun reset() {
        synths.values.forEach { it.shutdown() }
        synths.clear()
    }

    fun release() = reset()

    private class Synth(private val context: Context, val lang: Lang, val requestedEngine: String, val requestedVoice: String) {
        private lateinit var tts: TextToSpeech
        private val pending = ConcurrentHashMap<String, CompletableDeferred<Unit>>()
        private val lock = Mutex()
        @Volatile var alive = false
        /** Set once [shutdown] runs; a render that fails after this was cut short, not refused. */
        @Volatile var released = false
        var voice: Voice? = null
        var engine: String = ""
        var engineVersion: String = "0"

        suspend fun start() {
            val ready = CompletableDeferred<Int>()
            withContext(Dispatchers.Main) {
                val listener = TextToSpeech.OnInitListener { status -> ready.complete(status) }
                tts = if (requestedEngine.isNotEmpty()) TextToSpeech(context, listener, requestedEngine) else TextToSpeech(context, listener)
            }
            val status = try { withTimeout(INIT_TIMEOUT_MS) { ready.await() } } catch (_: TimeoutCancellationException) {
                shutdown(); throw SpeechFailure.EngineUnavailable("The text-to-speech engine did not start. Check Voices, then tap Retry.")
            }
            if (status != TextToSpeech.SUCCESS) { shutdown(); throw SpeechFailure.EngineUnavailable("The text-to-speech engine could not start. Check Voices, then tap Retry.") }
            engine = tts.defaultEngine ?: requestedEngine
            engineVersion = try {
                val info = context.packageManager.getPackageInfo(engine, 0)
                if (Build.VERSION.SDK_INT >= 28) info.longVersionCode.toString() else @Suppress("DEPRECATION") info.versionCode.toString()
            } catch (_: PackageManager.NameNotFoundException) { "0" }
            val available = tts.isLanguageAvailable(VoiceRules.locale(lang))
            val voices = try { tts.voices.orEmpty() } catch (_: Exception) { emptySet() }
            voice = VoiceRules.choose(voices, lang, requestedVoice)
            if (available < TextToSpeech.LANG_AVAILABLE && voice == null) { voice = null; alive = true; return }
            voice?.let { v ->
                if (tts.setVoice(v) != TextToSpeech.SUCCESS) voice = null
            }
            if (voice == null) {
                // Some engines expose no Voice objects; accept the language only if its data is installed.
                if (available >= TextToSpeech.LANG_AVAILABLE && tts.setLanguage(VoiceRules.locale(lang)) >= TextToSpeech.LANG_AVAILABLE) {
                    voice = tts.voice?.takeIf { VoiceRules.matches(it, lang) && VoiceRules.isLocal(it) }
                }
            }
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String) {}
                override fun onDone(utteranceId: String) { pending.remove(utteranceId)?.complete(Unit) }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String) { pending.remove(utteranceId)?.completeExceptionally(SpeechFailure.Provider("Speech failed.", true)) }
                override fun onError(utteranceId: String, errorCode: Int) { pending.remove(utteranceId)?.completeExceptionally(mapError(errorCode)) }
                override fun onStop(utteranceId: String, interrupted: Boolean) { pending.remove(utteranceId)?.completeExceptionally(SpeechFailure.Provider("Speech was interrupted.", true)) }
            })
            alive = true
        }

        private fun mapError(code: Int): SpeechFailure = when (code) {
            TextToSpeech.ERROR_NOT_INSTALLED_YET -> SpeechFailure.VoiceMissing(lang, "The ${if (lang == Lang.JA) "Japanese" else "English"} voice is still downloading or not installed. Open Voices, then tap Retry.")
            TextToSpeech.ERROR_NETWORK, TextToSpeech.ERROR_NETWORK_TIMEOUT -> SpeechFailure.VoiceMissing(lang, "This voice needs the internet. Choose an offline voice in Voices.")
            TextToSpeech.ERROR_OUTPUT -> SpeechFailure.CorruptAudio("The voice could not write audio.")
            TextToSpeech.ERROR_SERVICE, TextToSpeech.ERROR_SYNTHESIS -> SpeechFailure.Provider("The voice failed to speak this line.", true)
            else -> SpeechFailure.Provider("The voice failed ($code).", false)
        }

        suspend fun synthesize(text: String, speed: Float, file: File) = lock.withLock {
            if (!alive) throw SpeechFailure.EngineUnavailable("The voice was released.")
            val id = "ri-" + UUID.randomUUID()
            val done = CompletableDeferred<Unit>()
            pending[id] = done
            tts.setSpeechRate(speed.coerceIn(0.5f, 2f))
            val params = Bundle().apply { putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, id) }
            val rc = tts.synthesizeToFile(text, params, file, id)
            if (rc != TextToSpeech.SUCCESS) { pending.remove(id); throw SpeechFailure.Provider("The voice rejected this line.", true) }
            try {
                done.await()
            } catch (e: kotlinx.coroutines.CancellationException) {
                pending.remove(id)
                runCatching { tts.stop() }
                throw e
            }
        }

        fun shutdown() {
            released = true
            alive = false
            pending.values.forEach { it.completeExceptionally(SpeechFailure.EngineUnavailable("Voice released.")) }
            pending.clear()
            if (::tts.isInitialized) runCatching { tts.stop(); tts.shutdown() }
        }
    }

    companion object {
        private const val TAG = "DeviceSpeech"
        private const val INIT_TIMEOUT_MS = 12_000L
        private const val MIN_FREE_BYTES = 40L * 1024 * 1024
        private const val RELEASE_RETRIES = 3
        init { Log.d(TAG, "device speech renderer available") }
    }
}
