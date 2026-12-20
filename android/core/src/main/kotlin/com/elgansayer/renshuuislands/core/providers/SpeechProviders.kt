package com.elgansayer.renshuuislands.core.providers

import com.elgansayer.renshuuislands.core.playback.SpeechFailure
import com.elgansayer.renshuuislands.core.walk.Lang

/**
 * Entry point for the optional voice providers. Pure JVM: it builds each provider's request,
 * sends it through [HttpTransport] and returns 16-bit PCM WAV. Consent, keys storage and caching
 * belong to the caller; this class only refuses to send without a key where one is needed.
 */
class SpeechProviders(
    transport: HttpTransport = UrlConnectionTransport(),
    endpoints: ProviderEndpoints = ProviderEndpoints(),
    timeouts: ProviderTimeouts = ProviderTimeouts(),
    retryDelaysMs: List<Long> = listOf(600, 1200),
) {
    private val http = ProviderHttp(transport, retryDelaysMs)
    val gemini = GeminiTts(http, endpoints, timeouts)
    val openai = OpenAiTts(http, endpoints, timeouts)
    val eleven = ElevenLabsTts(http, endpoints, timeouts)
    val azure = AzureTts(http, endpoints, timeouts)
    val local = LocalVoiceServer(http, timeouts)

    /** True when [provider] can read [lang]. VOICEVOX and AivisSpeech are Japanese only. */
    fun supports(provider: ProviderId, lang: Lang): Boolean = lang == Lang.JA || provider.speaksEnglish

    /**
     * The web's `config()`: voice, model and endpoint for one language. Local servers with no
     * speaker chosen are asked for their speakers (one loopback request).
     */
    suspend fun resolve(provider: ProviderId, settings: ProviderSettings, lang: Lang): VoiceConfig = when (provider) {
        ProviderId.GEMINI -> gemini.config(settings, lang)
        ProviderId.OPENAI -> openai.config(settings, lang)
        ProviderId.ELEVEN -> eleven.config(settings, lang)
        ProviderId.AZURE -> azure.config(settings, lang)
        ProviderId.AIVIS, ProviderId.VOICEVOX -> local.config(provider, settings, lang)
    }

    /** Synthesises [text] at [speed]. [key] is required for cloud providers and never logged. */
    suspend fun synthesize(config: VoiceConfig, text: String, speed: Float, key: String?): ProviderAudio {
        if (text.isBlank()) throw SpeechFailure.CorruptAudio("Empty speech text.")
        if (text.length > MAX_TEXT) throw SpeechFailure.Provider("This line is too long to send to ${config.provider.label} (over $MAX_TEXT characters).", false)
        return when (config.provider) {
            ProviderId.GEMINI -> gemini.synthesize(config, text, speed, requireKey(key, config.provider))
            ProviderId.OPENAI -> openai.synthesize(config, text, speed, requireKey(key, config.provider))
            ProviderId.ELEVEN -> eleven.synthesize(config, text, speed, requireKey(key, config.provider))
            ProviderId.AZURE -> azure.synthesize(config, text, speed, requireKey(key, config.provider))
            ProviderId.AIVIS, ProviderId.VOICEVOX -> local.synthesize(config, text, speed)
        }
    }

    /** Lists a local server's speaker styles. [url] is validated as a loopback address first. */
    suspend fun localSpeakers(provider: ProviderId, url: String): List<LocalSpeaker> {
        val endpoint = LocalEndpoint.normalise(url)
            ?: throw SpeechFailure.Provider("Enter a local voice server address on this phone, such as http://127.0.0.1:50021.", false)
        return local.speakers(provider, endpoint)
    }

    companion object {
        /** Per-line text limit of the web's prepared lessons (background.js LIMIT.text). */
        const val MAX_TEXT = 2000

        fun requireKey(key: String?, provider: ProviderId): String {
            val k = key?.trim().orEmpty()
            if (k.isEmpty()) throw SpeechFailure.Provider("Add your ${provider.label} API key in Voice providers first.", false)
            return k
        }
    }
}
