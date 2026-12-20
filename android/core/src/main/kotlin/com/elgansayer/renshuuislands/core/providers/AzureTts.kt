package com.elgansayer.renshuuislands.core.providers

import com.elgansayer.renshuuislands.core.playback.SpeechFailure
import com.elgansayer.renshuuislands.core.walk.Lang
import java.util.Locale

/**
 * Azure Speech (engine.js 251-256, 318-321). Same endpoint, key header and SSML as the web,
 * except `X-Microsoft-OutputFormat: riff-24khz-16bit-mono-pcm` instead of MP3, and a `prosody`
 * rate when the learner's speed is not 1.
 */
class AzureTts(private val http: ProviderHttp, private val endpoints: ProviderEndpoints, private val timeouts: ProviderTimeouts) {

    fun config(s: ProviderSettings, lang: Lang): VoiceConfig {
        val region = s.azureRegion.ifEmpty { "japaneast" }
        if (!REGION.matches(region)) throw SpeechFailure.Provider("Enter a valid Azure region, such as japaneast.", false)
        val english = lang == Lang.EN
        val voice = if (english) s.azureEnglishVoice.ifEmpty { "en-GB-SoniaNeural" } else s.azureVoice.ifEmpty { "ja-JP-NanamiNeural" }
        // Azure voices are tied to one language: never read a line with the other language's voice.
        if (english && !ENGLISH_VOICE.matches(voice)) throw SpeechFailure.VoiceMissing(Lang.EN, "Choose an English Azure voice (such as en-GB-SoniaNeural) for English lines.")
        if (!english && !JAPANESE_VOICE.matches(voice)) throw SpeechFailure.VoiceMissing(Lang.JA, "Choose a Japanese Azure voice (such as ja-JP-NanamiNeural) for Japanese lines.")
        val endpoint = endpoints.azure.replace("{region}", region) + "/cognitiveservices/v1"
        return VoiceConfig(ProviderId.AZURE, endpoint, "neural", voice, lang)
    }

    fun request(c: VoiceConfig, text: String, speed: Float, key: String): HttpRequest {
        val spoken = xml(text)
        val inner = if (Speech.isNormal(speed)) spoken else "<prosody rate=\"${ratePercent(speed)}\">$spoken</prosody>"
        val ssml = "<speak version=\"1.0\" xml:lang=\"${c.lang.tag}\"><voice name=\"${xml(c.voice)}\">$inner</voice></speak>"
        val headers = mapOf(
            "Ocp-Apim-Subscription-Key" to key,
            "Content-Type" to "application/ssml+xml",
            "X-Microsoft-OutputFormat" to OUTPUT_FORMAT,
        )
        return HttpRequest("POST", c.endpoint, headers, ssml.toByteArray(), timeouts.synthesisMs)
    }

    fun decode(response: HttpResponse): ProviderAudio = ProviderAudioDecoder.fromWav(response.body, "Azure Speech")

    suspend fun synthesize(c: VoiceConfig, text: String, speed: Float, key: String): ProviderAudio =
        decode(http.call(request(c, text, speed, key), ProviderId.AZURE))

    companion object {
        const val OUTPUT_FORMAT = "riff-24khz-16bit-mono-pcm"
        private val REGION = Regex("^[a-z0-9-]+$")
        private val ENGLISH_VOICE = Regex("^en-[A-Za-z]{2}-[A-Za-z0-9:-]+$")
        private val JAPANESE_VOICE = Regex("^ja-[A-Za-z]{2}-[A-Za-z0-9:-]+$")

        /** engine.js `xml()`: escapes `< > & " '`. */
        fun xml(value: String): String = buildString(value.length) {
            for (ch in value) append(
                when (ch) { '<' -> "&lt;"; '>' -> "&gt;"; '&' -> "&amp;"; '"' -> "&quot;"; '\'' -> "&apos;"; else -> ch.toString() },
            )
        }

        /** SSML relative rate, for example 0.9 to "-10%". */
        fun ratePercent(speed: Float): String {
            val pct = Math.round((Speech.speedValue(speed) - 1.0) * 100).toInt()
            return String.format(Locale.ROOT, "%+d%%", pct)
        }
    }
}
