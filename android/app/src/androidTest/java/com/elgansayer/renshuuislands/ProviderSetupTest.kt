package com.elgansayer.renshuuislands

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.providers.ProviderId
import com.elgansayer.renshuuislands.tts.providers.ProviderCatalog
import com.elgansayer.renshuuislands.tts.providers.ProviderPrefs
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Choosing an online voice opens only that provider's setup, asks for its agreement and its key,
 * and switches lessons to it once both are in place. Nothing is sent: the key is never used here.
 */
@RunWith(AndroidJUnit4::class)
class ProviderSetupTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val graph get() = (context.applicationContext as RenshuuApp).graph
    private val gemini = ProviderCatalog.of(ProviderId.GEMINI)
    private fun provider(): String = runBlocking { graph.ready.await().repo.state.value.settingString("provider") }

    @Before
    fun startWithTheDeviceVoice(): Unit = runBlocking {
        graph.ready.await().repo.replaceAll(UserState(), "test")
        graph.prefs.update { it.copy(onboardingDone = false) }
        forgetGemini()
    }

    @After
    fun forgetGeminiAfterwards(): Unit = runBlocking { forgetGemini() }

    private suspend fun forgetGemini() {
        graph.secrets.put(ProviderId.GEMINI.keyName!!, null)
        ProviderPrefs(context).setConsent(ProviderId.GEMINI, false, gemini.consentVersion)
    }

    @Test
    fun choosingGeminiOpensItsSetupAndSwitchesOnceReady() {
        finishOnboarding()
        rule.onNodeWithText("More").performClick()
        rule.waitUntil(15_000) { has("Tools and settings") }
        rule.onNodeWithText("Online voices (optional)").performScrollTo().performClick()
        rule.waitUntil(15_000) { has("Voice for lessons") }
        assertFalse("no setup is open before a choice", has("Gemini API key"))

        rule.onNodeWithText("Gemini").performScrollTo().performClick()
        rule.waitUntil(5_000) { has("Gemini API key") }
        assertTrue(has("Get a Gemini key"))
        assertFalse("only the chosen provider's setup is shown", has("Azure Speech key"))
        assertTrue(has("Finish setting up Gemini below", substring = true))
        assertNotEquals("lessons keep the device voice until Gemini is ready", "gemini", provider())

        rule.onNodeWithText(gemini.consentText).performScrollTo().performClick()
        rule.onNodeWithText("Gemini API key").performScrollTo().performTextInput("test-key-not-real")
        rule.onNodeWithText("Save key").performScrollTo().performClick()

        rule.waitUntil(10_000) { provider() == "gemini" }
        assertEquals("gemini", provider())
        assertTrue(runBlocking { graph.secrets.has(ProviderId.GEMINI.keyName!!) })
        rule.waitUntil(5_000) { has("Key saved") }
    }

    private fun has(text: String, substring: Boolean = false) =
        rule.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()

    private fun finishOnboarding() {
        rule.waitUntil(30_000) { has("Start learning") || has("Continue without both voices") }
        val start = if (has("Start learning")) "Start learning" else "Continue without both voices"
        rule.onNodeWithText(start).performScrollTo().performClick()
        rule.waitUntil(30_000) { has("Your islands") }
    }
}
