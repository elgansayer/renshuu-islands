package com.elgansayer.shimasanpo

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** First launch (voice check), the islands map, an island's lines and the More menu. */
@RunWith(AndroidJUnit4::class)
class AppUiTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Before
    fun resetOnboarding(): Unit = runBlocking {
        val graph = (InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as ShimaSanpoApp).graph
        graph.prefs.update { it.copy(onboardingDone = false) }
    }

    @Test
    fun onboardingThenIslandsThenIsland() {
        rule.waitUntil(30_000) { rule.onAllNodesWithText("Check your voices").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Hear a bilingual sample").assertIsDisplayed()
        // Either button finishes onboarding; which one shows depends on the installed voices.
        rule.waitUntil(30_000) {
            rule.onAllNodesWithText("Start learning").fetchSemanticsNodes().isNotEmpty() ||
                rule.onAllNodesWithText("Continue without both voices").fetchSemanticsNodes().isNotEmpty()
        }
        val start = if (rule.onAllNodesWithText("Start learning").fetchSemanticsNodes().isNotEmpty()) "Start learning" else "Continue without both voices"
        rule.onNodeWithText(start).performScrollTo().performClick()

        rule.waitUntil(30_000) { rule.onAllNodesWithText("Your islands").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("N4").performClick()
        rule.onNodeWithText("N5").performClick()
        rule.openFromSettings("Backup & restore")
        rule.waitUntil(10_000) { rule.onAllNodes(hasText("Import a backup")).fetchSemanticsNodes().isNotEmpty() }
    }

    /** Every Study and Settings destination opens without crashing and returns to its tab with Back. */
    @Test
    fun everyStudyAndSettingsDestinationOpensAndReturns() {
        finishOnboarding()
        // Each destination and the title its header shows.
        val study = listOf(
            "Course journey" to "Course journey",
            "Vocabulary" to "Vocabulary",
            "Kanji journey" to "Kanji journey",
            "Exam centre" to "Exam centre",
            "Native listening" to "Native listening",
            "New personal island" to "New personal island",
            "Coach (optional AI)" to "Kana coach",
            "Lab (optional AI)" to "Lab",
        )
        val settings = listOf(
            "Offline voices" to "Offline voices",
            "Online voices (optional)" to "Online voices",
            "Backup & restore" to "Backup & restore",
        )
        visitAll("Study", STUDY_HUB, study)
        visitAll("Settings", SETTINGS_ROOT, settings)
        rule.openTab("Progress")
        rule.waitUntil(30_000) { rule.onAllNodesWithText("Exam history").fetchSemanticsNodes().isNotEmpty() }
    }

    private fun visitAll(tab: String, marker: String, destinations: List<Pair<String, String>>) {
        rule.openTab(tab)
        for ((link, title) in destinations) {
            rule.waitUntil(15_000) { rule.shows(marker) }
            rule.onNodeWithText(link).performScrollTo().performClick()
            try {
                rule.waitUntil(30_000) { !rule.shows(marker) && rule.shows(title) }
            } catch (e: Throwable) {
                throw AssertionError("\"$link\" did not open \"$title\"", e)
            }
            rule.waitForIdle()
            backTo(marker)
        }
    }

    /** Tapping Islands while an island page is open returns to the map, not to the same island. */
    @Test
    fun reselectingIslandsTabReturnsToTheMap() {
        finishOnboarding()
        rule.onAllNodesWithText("Island 1")[0].performClick()
        rule.waitUntil(15_000) { rule.onAllNodesWithContentDescription("Enter focus mode").fetchSemanticsNodes().isNotEmpty() }
        rule.openTab("Islands")
        rule.waitUntil(15_000) { rule.onAllNodesWithText("Your islands").fetchSemanticsNodes().isNotEmpty() }
        rule.waitUntil(5_000) { rule.onAllNodesWithContentDescription("Enter focus mode").fetchSemanticsNodes().isEmpty() }
    }

    /** Screens with inner levels (course map, kanji list) take Back one level at a time. */
    private fun backTo(marker: String) {
        repeat(4) {
            if (rule.shows(marker)) return
            rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
            rule.waitForIdle()
            runCatching { rule.waitUntil(5_000) { rule.shows(marker) } }
        }
        rule.waitUntil(5_000) { rule.shows(marker) }
    }

    private fun finishOnboarding() {
        rule.waitUntil(30_000) {
            rule.onAllNodesWithText("Start learning").fetchSemanticsNodes().isNotEmpty() ||
                rule.onAllNodesWithText("Continue without both voices").fetchSemanticsNodes().isNotEmpty()
        }
        val start = if (rule.onAllNodesWithText("Start learning").fetchSemanticsNodes().isNotEmpty()) "Start learning" else "Continue without both voices"
        rule.onNodeWithText(start).performScrollTo().performClick()
        rule.waitUntil(30_000) { rule.onAllNodesWithText("Your islands").fetchSemanticsNodes().isNotEmpty() }
    }
}
