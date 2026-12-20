package com.elgansayer.renshuuislands.core.providers

import com.elgansayer.renshuuislands.core.playback.SpeechFailure
import com.elgansayer.renshuuislands.core.walk.Lang
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * OpenAI speech (engine.js 304-308). Same endpoint, `Authorization: Bearer` header and body as
 * the web, except `response_format` is `pcm` (raw 24 kHz 16-bit mono) instead of `mp3`, and the
 * learner's speed is sent as `speed` because Android applies speed at synthesis.
 */
class OpenAiTts(private val http: ProviderHttp, private val endpoints: ProviderEndpoints, private val timeouts: ProviderTimeouts) {

    fun config(s: ProviderSettings, lang: Lang): VoiceConfig {
        val english = lang == Lang.EN
        val voice = (if (english) s.openaiEnglishVoice else "").ifEmpty { s.openaiVoice }.ifEmpty { "nova" }
        val model = s.openaiModel.ifEmpty { ProviderSettings.DEFAULT_OPENAI_MODEL }
        return VoiceConfig(ProviderId.OPENAI, "${endpoints.openai}/v1/audio/speech", model, voice, lang)
    }

    fun request(c: VoiceConfig, text: String, speed: Float, key: String): HttpRequest {
        val body = buildJsonObject {
            put("model", c.model)
            put("voice", c.voice)
            put("input", text)
            put("response_format", "pcm")
            if (INSTRUCTED.containsMatchIn(c.model)) {
                put("instructions", "Speak in ${Speech.pronunciation(c.lang)}. Read the text exactly; do not translate it.")
            }
            if (!Speech.isNormal(speed)) put("speed", Speech.speedValue(speed))
        }
        val headers = ProviderHttp.JSON_HEADERS + ("Authorization" to "Bearer $key")
        return HttpRequest("POST", c.endpoint, headers, body.toString().toByteArray(), timeouts.synthesisMs)
    }

    fun decode(response: HttpResponse): ProviderAudio {
        if (response.contentType.startsWith("application/json")) throw SpeechFailure.CorruptAudio("OpenAI returned no playable audio. Please try again.")
        return ProviderAudioDecoder.fromPcm16(response.body, PCM_RATE, 1, "OpenAI")
    }

    suspend fun synthesize(c: VoiceConfig, text: String, speed: Float, key: String): ProviderAudio =
        decode(http.call(request(c, text, speed, key), ProviderId.OPENAI))

    companion object {
        /** OpenAI documents `pcm` as 24 kHz, 16-bit signed, little-endian, mono, no header. */
        const val PCM_RATE = 24000
        private val INSTRUCTED = Regex("^gpt-4o-mini-tts(?:-|$)")
    }
}
