package com.elgansayer.renshuuislands.core.providers

import com.elgansayer.renshuuislands.core.playback.SpeechFailure
import com.elgansayer.renshuuislands.core.walk.Lang
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

/**
 * ElevenLabs speech (engine.js 309-317). Same path, `xi-api-key` header and body as the web
 * (Multilingual v2 for Japanese; Flash v2.5 with `language_code` for English), except
 * `output_format=pcm_24000` instead of `mp3_44100_128`, and `voice_settings.speed` when the
 * learner's speed is not 1.
 */
class ElevenLabsTts(private val http: ProviderHttp, private val endpoints: ProviderEndpoints, private val timeouts: ProviderTimeouts) {

    fun config(s: ProviderSettings, lang: Lang): VoiceConfig {
        val english = lang == Lang.EN
        val voice = (if (english) s.elevenEnglishVoiceId else "").ifEmpty { s.elevenVoiceId }
        if (voice.isEmpty()) throw SpeechFailure.Provider("Add an ElevenLabs voice ID in Voice providers.", false)
        val model = if (english) "eleven_flash_v2_5" else "eleven_multilingual_v2"
        return VoiceConfig(ProviderId.ELEVEN, "${endpoints.eleven}/v1/text-to-speech/", model, voice, lang)
    }

    fun request(c: VoiceConfig, text: String, speed: Float, key: String): HttpRequest {
        val body = buildJsonObject {
            put("text", text)
            put("model_id", c.model)
            if (c.lang == Lang.EN) {
                put("language_code", "en")
                put("apply_text_normalization", "on")
            }
            if (!Speech.isNormal(speed)) putJsonObject("voice_settings") { put("speed", Speech.speedValue(speed).coerceIn(0.7, 1.2)) }
        }
        val url = c.endpoint + encodeUriComponent(c.voice) + "?output_format=$OUTPUT_FORMAT"
        val headers = ProviderHttp.JSON_HEADERS + ("xi-api-key" to key)
        return HttpRequest("POST", url, headers, body.toString().toByteArray(), timeouts.synthesisMs)
    }

    fun decode(response: HttpResponse): ProviderAudio {
        if (response.contentType.startsWith("application/json")) throw SpeechFailure.CorruptAudio("ElevenLabs returned no playable audio. Please try again.")
        return ProviderAudioDecoder.fromPcm16(response.body, 24000, 1, "ElevenLabs")
    }

    suspend fun synthesize(c: VoiceConfig, text: String, speed: Float, key: String): ProviderAudio =
        decode(http.call(request(c, text, speed, key), ProviderId.ELEVEN))

    companion object {
        /** Raw 16-bit little-endian mono PCM at 24 kHz. */
        const val OUTPUT_FORMAT = "pcm_24000"
    }
}
