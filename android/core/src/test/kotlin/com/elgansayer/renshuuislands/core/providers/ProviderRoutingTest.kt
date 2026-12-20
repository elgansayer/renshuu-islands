package com.elgansayer.renshuuislands.core.providers

import com.elgansayer.renshuuislands.core.walk.Lang
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProviderRoutingTest {
    @Test fun deviceVoiceUnlessChosenAndConsented() {
        for (lang in Lang.entries) {
            assertNull(ProviderRouting.route(null, true, lang))
            for (p in ProviderId.entries) assertNull("no consent, no provider", ProviderRouting.route(p, false, lang))
        }
    }

    @Test fun japaneseAlwaysUsesTheChosenProvider() {
        for (p in ProviderId.entries) {
            assertEquals(p, ProviderRouting.route(p, true, Lang.JA))
            assertEquals(p, ProviderRouting.route(p, true, Lang.JA, englishWithProvider = false))
        }
    }

    @Test fun englishUsesCloudProvidersButNeverJapaneseOnlyServers() {
        for (p in listOf(ProviderId.GEMINI, ProviderId.OPENAI, ProviderId.AZURE, ProviderId.ELEVEN)) assertEquals(p, ProviderRouting.route(p, true, Lang.EN))
        assertNull(ProviderRouting.route(ProviderId.VOICEVOX, true, Lang.EN))
        assertNull(ProviderRouting.route(ProviderId.AIVIS, true, Lang.EN))
    }

    @Test fun livePlayerModeKeepsEnglishOnTheDevice() {
        for (p in ProviderId.entries) assertNull(ProviderRouting.route(p, true, Lang.EN, englishWithProvider = false))
    }
}
