package com.elgansayer.renshuuislands.core.providers

import com.elgansayer.renshuuislands.core.walk.Lang
import java.net.URI
import java.util.Locale

/**
 * The optional voice providers, in the web app's order (engine.js `names`). [web] is the value of
 * the `provider` setting; [keyName] is the SecretStore name of the provider's API key.
 */
enum class ProviderId(val web: String, val label: String, val cloud: Boolean, val keyName: String?, val speaksEnglish: Boolean) {
    GEMINI("gemini", "Gemini", true, "geminiKey", true),
    AIVIS("aivis", "AivisSpeech", false, null, false),
    VOICEVOX("voicevox", "VOICEVOX", false, null, false),
    AZURE("azure", "Azure Speech", true, "azureKey", true),
    OPENAI("openai", "OpenAI", true, "openaiKey", true),
    ELEVEN("eleven", "ElevenLabs", true, "elevenKey", true);

    val needsKey: Boolean get() = keyName != null

    companion object {
        /** Null for "browser" (the device voice) and for anything unknown, as on the web. */
        fun fromWeb(value: String?): ProviderId? = entries.firstOrNull { it.web == value }
    }
}

/**
 * Provider settings by their web names. Empty values fall back to the web engine's defaults
 * (engine.js `config()`), so an unset field behaves exactly as it does in the browser.
 */
data class ProviderSettings(
    val geminiVoice: String = "",
    val geminiEnglishVoice: String = "",
    val geminiModel: String = "",
    val openaiModel: String = "",
    val openaiVoice: String = "",
    val openaiEnglishVoice: String = "",
    val azureRegion: String = "",
    val azureVoice: String = "",
    val azureEnglishVoice: String = "",
    val elevenVoiceId: String = "",
    val elevenEnglishVoiceId: String = "",
    val aivisUrl: String = "",
    val aivisSpeaker: String = "",
    val voicevoxUrl: String = "",
    val voicevoxSpeaker: String = "",
) {
    companion object {
        /** Reads every field through [get] (for example `UserState::settingString`). */
        fun read(get: (String) -> String): ProviderSettings = ProviderSettings(
            geminiVoice = get("geminiVoice").trim(), geminiEnglishVoice = get("geminiEnglishVoice").trim(),
            geminiModel = get("geminiModel").trim(),
            openaiModel = get("openaiModel").trim(), openaiVoice = get("openaiVoice").trim(),
            openaiEnglishVoice = get("openaiEnglishVoice").trim(),
            azureRegion = get("azureRegion").trim(), azureVoice = get("azureVoice").trim(),
            azureEnglishVoice = get("azureEnglishVoice").trim(),
            elevenVoiceId = get("elevenVoiceId").trim(), elevenEnglishVoiceId = get("elevenEnglishVoiceId").trim(),
            aivisUrl = get("aivisUrl").trim(), aivisSpeaker = get("aivisSpeaker").trim(),
            voicevoxUrl = get("voicevoxUrl").trim(), voicevoxSpeaker = get("voicevoxSpeaker").trim(),
        )

        const val DEFAULT_GEMINI_MODEL = "gemini-3.8-flash-tts"
        const val DEFAULT_OPENAI_MODEL = "gpt-4o-mini-tts"
        const val DEFAULT_AIVIS_URL = "http://127.0.0.1:10101"
        const val DEFAULT_VOICEVOX_URL = "http://127.0.0.1:50021"
    }
}

/**
 * Everything that decides what a clip sounds like (the web's `config()` result plus language).
 * Two requests with the same config, text and speed produce interchangeable audio.
 */
data class VoiceConfig(val provider: ProviderId, val endpoint: String, val model: String, val voice: String, val lang: Lang) {
    /** Cache key: provider, endpoint, model, voice, language, speed and output format, then text. */
    fun cacheKey(text: String, speed: Float): String =
        listOf("v1", "provider", provider.web, endpoint, model, voice, lang.tag, "%.2f".format(Locale.ROOT, speed), FORMAT, text)
            .joinToString("|")

    companion object {
        /** Every provider clip is stored as 16-bit PCM WAV. */
        const val FORMAT = "wav16"
    }
}

/** Base URLs. Production values are HTTPS; tests point them at a loopback mock server. */
data class ProviderEndpoints(
    val gemini: String = "https://generativelanguage.googleapis.com",
    val openai: String = "https://api.openai.com",
    val eleven: String = "https://api.elevenlabs.io",
    /** `{region}` is replaced by the learner's Azure region. */
    val azure: String = "https://{region}.tts.speech.microsoft.com",
) {
    init {
        listOf(gemini, openai, eleven, azure.replace("{region}", "region")).forEach { url ->
            require(url.startsWith("https://") || LocalEndpoint.isLoopback(url)) { "cloud voice endpoints must use HTTPS" }
        }
    }
}

/** Per-request limits, matching engine.js (speakers 8 s, audio_query 10 s, synthesis 45 s). */
data class ProviderTimeouts(val synthesisMs: Int = 45_000, val queryMs: Int = 10_000, val speakersMs: Int = 8_000)

/** One speaker style offered by a local VOICEVOX or AivisSpeech server. */
data class LocalSpeaker(val id: String, val name: String, val style: String)

/** Local voice server addresses: loopback only, HTTP(S), no credentials (WebNormaliser rules). */
object LocalEndpoint {
    private val LOOPBACK = setOf("localhost", "127.0.0.1", "[::1]", "::1")

    fun isLoopback(url: String): Boolean = try {
        val u = URI(url)
        u.scheme in setOf("http", "https") && u.host in LOOPBACK
    } catch (_: Exception) { false }

    /**
     * The web's `safeEndpoint`: origin plus path without trailing slashes. Returns null when the
     * value is not a valid loopback HTTP(S) URL without credentials.
     */
    fun normalise(value: String): String? = try {
        val u = URI(value.trim())
        when {
            u.scheme !in setOf("http", "https") || u.userInfo != null || u.host !in LOOPBACK -> null
            else -> {
                val port = if (u.port >= 0) ":${u.port}" else ""
                "${u.scheme}://${u.host}$port${(u.rawPath ?: "").trimEnd('/')}"
            }
        }
    } catch (_: Exception) { null }
}
