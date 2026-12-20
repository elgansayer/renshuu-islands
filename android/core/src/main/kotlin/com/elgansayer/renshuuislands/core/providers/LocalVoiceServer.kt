package com.elgansayer.renshuuislands.core.providers

import com.elgansayer.renshuuislands.core.playback.SpeechFailure
import com.elgansayer.renshuuislands.core.walk.Lang
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.util.concurrent.ConcurrentHashMap

/**
 * VOICEVOX and AivisSpeech engines (engine.js 222-247, 297-303). Japanese only. The address must
 * be a loopback URL. `POST /audio_query`, then `POST /synthesis` with the query, which returns WAV.
 * The web sets `speedScale` to 1 and changes the playback rate; Android sends the learner's speed.
 */
class LocalVoiceServer(private val http: ProviderHttp, private val timeouts: ProviderTimeouts) {
    /** First speaker per address when none is chosen, as the web's `localDefaults`. */
    private val defaults = ConcurrentHashMap<String, String>()

    fun endpoint(provider: ProviderId, s: ProviderSettings): String {
        val raw = (if (provider == ProviderId.AIVIS) s.aivisUrl else s.voicevoxUrl)
            .ifEmpty { if (provider == ProviderId.AIVIS) ProviderSettings.DEFAULT_AIVIS_URL else ProviderSettings.DEFAULT_VOICEVOX_URL }
        return LocalEndpoint.normalise(raw)
            ?: throw SpeechFailure.Provider("Enter a local voice server address on this phone, such as http://127.0.0.1:50021.", false)
    }

    suspend fun config(provider: ProviderId, s: ProviderSettings, lang: Lang): VoiceConfig {
        require(provider == ProviderId.AIVIS || provider == ProviderId.VOICEVOX)
        if (lang != Lang.JA) throw SpeechFailure.VoiceMissing(Lang.EN, "${provider.label} speaks Japanese only. English lines need the device voice or a cloud voice.")
        val endpoint = endpoint(provider, s)
        var voice = (if (provider == ProviderId.AIVIS) s.aivisSpeaker else s.voicevoxSpeaker).ifEmpty { defaults[endpoint].orEmpty() }
        if (voice.isEmpty()) {
            val list = speakers(provider, endpoint)
            if (list.isEmpty()) throw SpeechFailure.VoiceMissing(Lang.JA, "Install a voice in ${provider.label} first.")
            voice = list.first().id
            defaults[endpoint] = voice
        }
        if (!DIGITS.matches(voice)) throw SpeechFailure.Provider("Choose a valid ${provider.label} speaker in Voice providers.", false)
        return VoiceConfig(provider, endpoint, "native", voice, lang)
    }

    /** `GET /speakers`, flattened to one entry per style. [endpoint] must already be normalised. */
    suspend fun speakers(provider: ProviderId, endpoint: String): List<LocalSpeaker> {
        val response = http.call(HttpRequest("GET", "$endpoint/speakers", timeoutMs = timeouts.speakersMs), provider, endpoint)
        val list = ProviderHttp.json(response, provider) as? JsonArray
            ?: throw SpeechFailure.Provider("${provider.label} returned no speakers.", false)
        return list.mapNotNull { it.obj() }.flatMap { speaker ->
            (speaker["styles"] as? JsonArray).orEmpty().mapNotNull { it.obj() }.mapNotNull { style ->
                val id = (style["id"] as? JsonPrimitive)?.content ?: return@mapNotNull null
                LocalSpeaker(id, speaker.str("name").orEmpty(), style.str("name").orEmpty())
            }
        }
    }

    fun queryRequest(c: VoiceConfig, text: String): HttpRequest =
        HttpRequest("POST", "${c.endpoint}/audio_query?speaker=${encodeUriComponent(c.voice)}&text=${encodeUriComponent(text)}", body = ByteArray(0), timeoutMs = timeouts.queryMs)

    fun synthesisRequest(c: VoiceConfig, query: JsonObject, speed: Float): HttpRequest {
        val body = JsonObject(query + ("speedScale" to JsonPrimitive(Speech.speedValue(speed))))
        return HttpRequest("POST", "${c.endpoint}/synthesis?speaker=${encodeUriComponent(c.voice)}", ProviderHttp.JSON_HEADERS, body.toString().toByteArray(), timeouts.synthesisMs)
    }

    suspend fun synthesize(c: VoiceConfig, text: String, speed: Float): ProviderAudio {
        val query = ProviderHttp.json(http.call(queryRequest(c, text), c.provider, c.endpoint), c.provider) as? JsonObject
            ?: throw SpeechFailure.CorruptAudio("${c.provider.label} returned a reply this app could not read. Please try again.")
        val response = http.call(synthesisRequest(c, query, speed), c.provider, c.endpoint)
        return ProviderAudioDecoder.fromWav(response.body, c.provider.label)
    }

    private companion object {
        val DIGITS = Regex("^\\d+$")
    }
}
