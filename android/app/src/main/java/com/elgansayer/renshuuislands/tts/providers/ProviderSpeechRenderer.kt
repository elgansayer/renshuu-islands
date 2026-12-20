package com.elgansayer.renshuuislands.tts.providers

import com.elgansayer.renshuuislands.core.audio.Wav
import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.playback.RenderRequest
import com.elgansayer.renshuuislands.core.playback.RenderedClip
import com.elgansayer.renshuuislands.core.playback.SpeechFailure
import com.elgansayer.renshuuislands.core.playback.SpeechRenderer
import com.elgansayer.renshuuislands.core.providers.ProviderId
import com.elgansayer.renshuuislands.core.providers.ProviderSettings
import com.elgansayer.renshuuislands.core.providers.SpeechProviders
import com.elgansayer.renshuuislands.core.walk.Lang
import com.elgansayer.renshuuislands.data.SecretStore
import com.elgansayer.renshuuislands.tts.ClipCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/**
 * Renders speech with the learner's chosen cloud or local provider into the shared [ClipCache].
 * It refuses to send anything without the learner's consent to the current consent text, and
 * without a key where the provider needs one. Cached clips play without a key or network.
 *
 * [learner] supplies the web settings (`provider`, voices, models, server addresses).
 */
class ProviderSpeechRenderer(
    private val cache: ClipCache,
    private val prefs: ProviderPrefs,
    private val secrets: SecretStore,
    private val learner: () -> UserState,
    private val providers: SpeechProviders = SpeechProviders(),
) : SpeechRenderer {
    /** At most two provider requests at once, to stay inside typical rate limits. */
    private val gate = Semaphore(2)

    /** The provider chosen in settings, or null when the device voice ("browser") is chosen. */
    fun selected(): ProviderId? = ProviderId.fromWeb(learner().settingString("provider"))

    /** The provider to use now: chosen in settings and consented to; otherwise null. */
    suspend fun active(): ProviderId? = selected()?.takeIf { prefs.current().consented(it) }

    /** True when [provider] can read [lang] (VOICEVOX and AivisSpeech are Japanese only). */
    fun supports(provider: ProviderId, lang: Lang): Boolean = providers.supports(provider, lang)

    override fun pin(keys: Set<String>) = cache.pin(keys)

    override suspend fun render(request: RenderRequest): RenderedClip {
        val provider = selected() ?: throw SpeechFailure.Provider("Choose a voice provider in Voice providers first.", false)
        return render(request, provider)
    }

    /** Renders with [provider]. Failures are thrown as they are; there is no fallback here. */
    suspend fun render(request: RenderRequest, provider: ProviderId): RenderedClip {
        if (request.text.isBlank()) throw SpeechFailure.CorruptAudio("Empty speech text.")
        val state = prefs.current()
        if (!state.consented(provider)) {
            throw SpeechFailure.Provider("You have not agreed to send text to ${provider.label}. Turn on consent in Voice providers, or choose the device voice.", false)
        }
        if (!providers.supports(provider, request.lang)) {
            throw SpeechFailure.VoiceMissing(request.lang, "${provider.label} speaks Japanese only. English lines need the device voice or a cloud voice.")
        }
        val user = learner()
        val settings = ProviderSettings.read { k -> state.extra(k).ifEmpty { user.settingString(k) } }
        return withContext(Dispatchers.IO) {
            val config = providers.resolve(provider, settings, request.lang)
            val key = config.cacheKey(request.text, request.speed)
            cache.lookup(key)?.let { (file, info) ->
                return@withContext RenderedClip(file.toURI().toString(), info.durationMs, key, fromCache = true)
            }
            val secret = provider.keyName?.let { secrets.get(it) }
            if (provider.needsKey && secret.isNullOrBlank()) {
                throw SpeechFailure.Provider("Add your ${provider.label} API key in Voice providers first.", false)
            }
            if (cache.usableBytes() < MIN_FREE_BYTES) {
                cache.trim(extraNeeded = MIN_FREE_BYTES)
                if (cache.usableBytes() < MIN_FREE_BYTES) throw SpeechFailure.LowStorage("Your phone is almost out of storage. Free some space, then tap Play.")
            }
            val audio = gate.withPermit { providers.synthesize(config, request.text, request.speed, secret) }
            val tmp = cache.newTempFile()
            try {
                tmp.writeBytes(audio.wav)
                val (file, info) = try { cache.publish(key, tmp) } catch (e: Wav.Invalid) {
                    throw SpeechFailure.CorruptAudio("${provider.label} returned audio this app cannot play (${e.message}).")
                }
                RenderedClip(file.toURI().toString(), info.durationMs, key, fromCache = false)
            } finally {
                tmp.delete()
            }
        }
    }

    /** Lists a local server's speakers; needs consent because it contacts the server. */
    suspend fun localSpeakers(provider: ProviderId, url: String) = withContext(Dispatchers.IO) {
        if (!prefs.current().consented(provider)) throw SpeechFailure.Provider("Turn on consent for ${provider.label} first.", false)
        providers.localSpeakers(provider, url)
    }

    private companion object {
        const val MIN_FREE_BYTES = 40L * 1024 * 1024
    }
}
