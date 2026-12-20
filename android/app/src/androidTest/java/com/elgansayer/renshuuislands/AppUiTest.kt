package com.elgansayer.renshuuislands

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
        val graph = (InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as RenshuuApp).graph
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
        rule.onNodeWithText("More").performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Tools and settings").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Backup & restore").performScrollTo().performClick()
        rule.waitUntil(10_000) { rule.onAllNodes(hasText("Keep your progress safe")).fetchSemanticsNodes().isNotEmpty() }
    }

    /** Every More destination opens without crashing and returns to More with Back. */
    @Test
    fun everyMoreDestinationOpensAndReturns() {
        finishOnboarding()
        rule.onNodeWithText("More").performClick()
        val destinations = listOf(
            "Course journey" to null,
            "Vocabulary" to "Word list, search and drills",
            "Kanji journey" to "Learn kanji",
            "Exam centre" to "Quick diagnostic",
            "Native listening" to "Real Japanese, a few minutes at a time.",
            "New personal island" to null,
            "Coach (optional AI)" to "A minute in your own words.",
            "Lab (optional AI)" to "Make your next listen feel familiar.",
            "Voices" to "Japanese (ja-JP)",
            "Online voices (optional)" to null,
            "Settings" to null,
            "Backup & restore" to "Keep your progress safe",
        )
        for ((link, expect) in destinations) {
            rule.waitUntil(15_000) { rule.onAllNodesWithText("Tools and settings").fetchSemanticsNodes().isNotEmpty() }
            rule.onNodeWithText(link).performScrollTo().performClick()
            rule.waitUntil(15_000) { rule.onAllNodesWithText("Tools and settings").fetchSemanticsNodes().isEmpty() }
            if (expect != null && expect != "Word list, search and drills") {
                try {
                    rule.waitUntil(30_000) { rule.onAllNodesWithText(expect, substring = true).fetchSemanticsNodes().isNotEmpty() }
                } catch (e: Throwable) {
                    throw AssertionError("\"$link\" did not show \"$expect\"", e)
                }
            }
            rule.waitForIdle()
            backToMore()
        }
        rule.onNodeWithText("Progress").performClick()
        rule.waitUntil(30_000) { rule.onAllNodesWithText("Exam history").fetchSemanticsNodes().isNotEmpty() }
    }

    /** Tapping Islands while an island page is open returns to the map, not to the same island. */
    @Test
    fun reselectingIslandsTabReturnsToTheMap() {
        finishOnboarding()
        rule.onAllNodesWithText("Island 1")[0].performClick()
        rule.waitUntil(15_000) { rule.onAllNodesWithContentDescription("Enter focus mode").fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithText("Islands").onLast().performClick()
        rule.waitUntil(15_000) { rule.onAllNodesWithText("Your islands").fetchSemanticsNodes().isNotEmpty() }
        rule.waitUntil(5_000) { rule.onAllNodesWithContentDescription("Enter focus mode").fetchSemanticsNodes().isEmpty() }
    }

    /** Screens with inner levels (course map, kanji list) take Back one level at a time. */
    private fun backToMore() {
        repeat(4) {
            if (rule.onAllNodesWithText("Tools and settings").fetchSemanticsNodes().isNotEmpty()) return
            rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
            rule.waitForIdle()
            runCatching { rule.waitUntil(5_000) { rule.onAllNodesWithText("Tools and settings").fetchSemanticsNodes().isNotEmpty() } }
        }
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Tools and settings").fetchSemanticsNodes().isNotEmpty() }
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
