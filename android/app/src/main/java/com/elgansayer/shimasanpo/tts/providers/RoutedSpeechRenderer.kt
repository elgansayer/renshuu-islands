package com.elgansayer.shimasanpo.tts.providers

import com.elgansayer.shimasanpo.core.playback.RenderRequest
import com.elgansayer.shimasanpo.core.playback.RenderedClip
import com.elgansayer.shimasanpo.core.playback.SpeechRenderer
import com.elgansayer.shimasanpo.core.providers.ProviderId
import com.elgansayer.shimasanpo.core.providers.ProviderRouting
import com.elgansayer.shimasanpo.core.walk.Lang
import com.elgansayer.shimasanpo.tts.DeviceSpeechRenderer

/**
 * Chooses the voice for each line.
 *
 * - The provider is used only when the learner chose it (setting `provider` is not "browser")
 *   AND consented to the current consent text. Otherwise every line uses [device].
 * - Japanese lines always go to a Japanese voice: the provider's (Azure refuses non-Japanese
 *   voices) or the device's Japanese voice. English lines never go to a Japanese-only provider.
 * - English lines follow the web's screen-off tracks: a cloud provider reads them with its English
 *   voice. VOICEVOX and AivisSpeech cannot, so English uses the device voice. With
 *   [englishWithProvider] false, English always uses the device voice (the web's live player).
 * - If the provider fails, the failure is thrown to the player. Nothing falls back to another
 *   voice or service on its own.
 */
class RoutedSpeechRenderer(
    private val device: DeviceSpeechRenderer,
    private val provider: ProviderSpeechRenderer,
    private val englishWithProvider: Boolean = true,
) : SpeechRenderer {

    /** Where [lang] lines go now: a provider, or null for the device voice. */
    suspend fun routeFor(lang: Lang): ProviderId? {
        val p = provider.active() ?: return null
        return ProviderRouting.route(p, consented = true, lang = lang, englishWithProvider = englishWithProvider)
    }

    override suspend fun render(request: RenderRequest): RenderedClip {
        val p = routeFor(request.lang) ?: return device.render(request)
        return provider.render(request, p)
    }

    /** Cache keys for [lang] text with the voice [render] would use now. */
    suspend fun keys(lang: Lang, speed: Float): (String) -> String {
        val p = routeFor(lang) ?: return device.keys(lang, speed)
        return provider.keys(p, lang, speed)
    }

    /** Same as [DeviceSpeechRenderer.reset], so existing `graph.renderer.reset()` calls keep working. */
    fun reset() = device.reset()

    override fun pin(keys: Set<String>) {
        // Both renderers normally share one ClipCache; pinning the same set twice is harmless.
        device.pin(keys)
        provider.pin(keys)
    }
}
