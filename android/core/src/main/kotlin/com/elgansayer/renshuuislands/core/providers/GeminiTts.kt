package com.elgansayer.renshuuislands.core.providers

import com.elgansayer.renshuuislands.core.playback.SpeechFailure
import com.elgansayer.renshuuislands.core.walk.Lang
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import java.util.Base64

/**
 * Gemini speech (engine.js 277-296). The default model uses the Interactions API with a WAV
 * response; `gemini-2.5*` and `gemini-3.1*` models use `generateContent`, which returns base64
 * 16-bit PCM. The key is sent only in the `x-goog-api-key` header.
 */
class GeminiTts(private val http: ProviderHttp, private val endpoints: ProviderEndpoints, private val timeouts: ProviderTimeouts) {

    fun config(s: ProviderSettings, lang: Lang): VoiceConfig {
        val english = lang == Lang.EN
        val voice = (if (english) s.geminiEnglishVoice else "").ifEmpty { s.geminiVoice }.ifEmpty { "Kore" }
        val model = s.geminiModel.ifEmpty { ProviderSettings.DEFAULT_GEMINI_MODEL }
        val endpoint = if (isLegacy(model)) "${endpoints.gemini}/v1beta/models/${encodeUriComponent(model)}:generateContent"
        else "${endpoints.gemini}/v1beta/interactions"
        return VoiceConfig(ProviderId.GEMINI, endpoint, model, voice, lang)
    }

    fun request(c: VoiceConfig, text: String, speed: Float, key: String): HttpRequest {
        val pronunciation = Speech.pronunciation(c.lang)
        val pace = Speech.paceSentence(speed)
        val body: JsonObject = if (isLegacy(c.model)) buildJsonObject {
            putJsonArray("contents") {
                addJsonObject {
                    putJsonArray("parts") {
                        addJsonObject { put("text", "Read the following text in $pronunciation.$pace Speak only the text: $text") }
                    }
                }
            }
            putJsonObject("generationConfig") {
                putJsonArray("responseModalities") { add("AUDIO") }
                putJsonObject("speechConfig") {
                    putJsonObject("voiceConfig") { putJsonObject("prebuiltVoiceConfig") { put("voiceName", c.voice) } }
                }
            }
        } else buildJsonObject {
            put("model", c.model)
            put("store", false)
            putJsonArray("input") {
                addJsonObject {
                    put("type", "user_input")
                    putJsonArray("content") {
                        addJsonObject {
                            put("type", "text")
                            put("text", text)
                            putJsonArray("annotations") {
                                addJsonObject {
                                    put("type", "speech_metadata")
                                    put("style", "Use $pronunciation. Read the text exactly; do not translate it.$pace")
                                }
                            }
                        }
                    }
                }
            }
            putJsonObject("response_format") { put("type", "audio"); put("mime_type", "audio/wav") }
            putJsonObject("generation_config") { putJsonArray("speech_config") { addJsonObject { put("voice", c.voice) } } }
        }
        val headers = ProviderHttp.JSON_HEADERS + ("x-goog-api-key" to key) +
            (if (isLegacy(c.model)) emptyMap() else mapOf("Api-Revision" to API_REVISION))
        return HttpRequest("POST", c.endpoint, headers, body.toString().toByteArray(), timeouts.synthesisMs)
    }

    fun decode(c: VoiceConfig, response: HttpResponse): ProviderAudio {
        val data = ProviderHttp.json(response, ProviderId.GEMINI) as? JsonObject ?: throw ProviderAudioDecoder.noAudio(WHO)
        return if (isLegacy(c.model)) {
            val inline = (data["candidates"] as? JsonArray).orEmpty()
                .flatMap { ((it.obj()?.get("content")?.obj())?.get("parts") as? JsonArray).orEmpty() }
                .firstNotNullOfOrNull { it.obj()?.get("inlineData")?.obj() }
                ?: throw SpeechFailure.CorruptAudio("Gemini returned no audio. Try another voice.")
            val mime = inline.str("mimeType") ?: "audio/l16;rate=24000"
            audio(inline.str("data"), mime, ProviderAudioDecoder.rateFromMime(mime), legacy = true)
        } else {
            val part = (data["steps"] as? JsonArray).orEmpty()
                .mapNotNull { it.obj() }
                .filter { it.str("type") == "model_output" }
                .flatMap { (it["content"] as? JsonArray).orEmpty() }
                .mapNotNull { it.obj() }
                .lastOrNull { it.str("type") == "audio" }
            if (part == null || part.str("data").isNullOrEmpty()) throw SpeechFailure.CorruptAudio("Gemini returned no audio. Please try again.")
            val mime = part.str("mime_type") ?: "audio/wav"
            audio(part.str("data"), mime, (part["sample_rate"] as? JsonPrimitive)?.intOrNull ?: ProviderAudioDecoder.rateFromMime(mime), legacy = false)
        }
    }

    suspend fun synthesize(c: VoiceConfig, text: String, speed: Float, key: String): ProviderAudio =
        decode(c, http.call(request(c, text, speed, key), ProviderId.GEMINI))

    /**
     * engine.js 287 and 295: generateContent treats anything but WAV/MP3/OGG as raw PCM; the
     * Interactions API treats only L16/PCM as raw. Compressed audio is refused (no decoder here).
     */
    private fun audio(base64: String?, mime: String, rate: Int?, legacy: Boolean): ProviderAudio {
        if (base64.isNullOrEmpty()) throw SpeechFailure.CorruptAudio("Gemini returned no audio. Please try again.")
        val bytes = try { Base64.getDecoder().decode(base64) } catch (_: IllegalArgumentException) {
            try { Base64.getUrlDecoder().decode(base64) } catch (_: IllegalArgumentException) {
                throw SpeechFailure.CorruptAudio("Gemini returned audio this app cannot read. Please try again.")
            }
        }
        val m = mime.lowercase()
        val compressed = Regex("mpeg|mp3|ogg").containsMatchIn(m)
        return when {
            !legacy && ("l16" in m || "pcm" in m) -> ProviderAudioDecoder.fromPcm16(bytes, rate ?: 24000, 1, WHO)
            "wav" in m -> ProviderAudioDecoder.fromWav(bytes, WHO)
            legacy && !compressed -> ProviderAudioDecoder.fromPcm16(bytes, rate ?: 24000, 1, WHO)
            else -> throw SpeechFailure.CorruptAudio("Gemini returned compressed audio ($m) that this app cannot store. Please try again.")
        }
    }

    companion object {
        const val API_REVISION = "2026-05-20"
        private const val WHO = "Gemini"
        private val LEGACY = Regex("^gemini-(?:2\\.5|3\\.1)")
        fun isLegacy(model: String) = LEGACY.containsMatchIn(model)
    }
}

internal fun JsonElement.obj(): JsonObject? = this as? JsonObject
internal fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull

/** Shared wording and speed handling for every provider. */
internal object Speech {
    /** engine.js 276; Android English is en-GB. */
    fun pronunciation(lang: Lang): String =
        if (lang == Lang.EN) "clear natural British English" else "clear natural standard Japanese with Tokyo pronunciation"

    /** Speed rounded to hundredths, as sent to APIs that take a number. */
    fun speedValue(speed: Float): Double = Math.round(speed.toDouble() * 100) / 100.0

    fun isNormal(speed: Float): Boolean = speedValue(speed) == 1.0

    /** Gemini has no speed parameter; the pace is asked for in words instead. */
    fun paceSentence(speed: Float): String =
        if (isNormal(speed)) "" else " Speak at ${Math.round(speedValue(speed) * 100)}% of a normal speaking pace."
}
