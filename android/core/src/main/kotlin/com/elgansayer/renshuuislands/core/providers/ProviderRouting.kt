package com.elgansayer.renshuuislands.core.providers

import com.elgansayer.renshuuislands.core.walk.Lang

/** Which voice reads a line. Pure, so the rules are tested without Android. */
object ProviderRouting {
    /**
     * Returns the provider for a [lang] line, or null for the device voice.
     *
     * - No provider chosen ([selected] null, the web's "browser"), or no consent: device voice.
     * - Japanese: the chosen provider.
     * - English: the chosen provider only if it speaks English and [englishWithProvider] is set
     *   (the web's screen-off tracks); otherwise the device's English voice (the web's live player).
     */
    fun route(selected: ProviderId?, consented: Boolean, lang: Lang, englishWithProvider: Boolean = true): ProviderId? {
        if (selected == null || !consented) return null
        if (lang == Lang.EN && (!englishWithProvider || !selected.speaksEnglish)) return null
        return selected
    }
}
