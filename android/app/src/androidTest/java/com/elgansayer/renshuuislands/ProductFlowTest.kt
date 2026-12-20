package com.elgansayer.renshuuislands

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.elgansayer.renshuuislands.core.backup.UserState
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Product flows through the real screens, on synthetic data: the personal-island builder and a
 * full exam run (quick diagnostic to results and history). The rules behind them are covered by
 * the core tests; these check that the screens drive them and that the results are saved.
 */
@RunWith(AndroidJUnit4::class)
class ProductFlowTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    private val graph get() = (InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as RenshuuApp).graph
    private fun state(): UserState = runBlocking { graph.ready.await().repo.state.value }

    @Before
    fun cleanStart(): Unit = runBlocking {
        graph.ready.await().repo.replaceAll(UserState(), "test")
        graph.prefs.update { it.copy(onboardingDone = false) }
    }

    @Test
    fun builderCreatesAPersonalIslandFromTheScreen() {
        finishOnboarding()
        openFromMore("New personal island")
        rule.waitUntil(15_000) { rule.onAllNodesWithText("Create island").fetchSemanticsNodes().isNotEmpty() }
        val fields = rule.onAllNodes(hasSetTextAction())
        fields[0].performTextInput("Station phrases")
        fields[1].performTextInput("I walk. | あるきます。\nLet’s go. | いきましょう。 | Suggest a plan")
        rule.onNodeWithText("Create island").performScrollTo().performClick()

        // The new island opens, and both sentences are saved with it.
        rule.waitUntil(15_000) { rule.onAllNodesWithContentDescription("Enter focus mode").fetchSemanticsNodes().isNotEmpty() }
        rule.waitUntil(15_000) { rule.onAllNodesWithText("Station phrases").fetchSemanticsNodes().isNotEmpty() }
        val s = state()
        val island = s.customIslands.single()
        assertEquals("Station phrases", (island["name"] as JsonPrimitive).content)
        assertEquals(2, s.customSentences.size)
        assertTrue(s.customSentences.all { (it["islandId"] as JsonPrimitive).content == (island["id"] as JsonPrimitive).content })
    }

    @Test
    fun quickDiagnosticRunsToResultsAndIsSavedInHistory() {
        finishOnboarding()
        openFromMore("Exam centre")
        rule.waitUntil(30_000) { rule.onAllNodesWithText("Quick diagnostic").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Quick diagnostic").performScrollTo().performClick()

        // Step through every question (unanswered questions count as wrong), then submit.
        var done = false
        repeat(200) {
            if (done) return@repeat
            rule.waitForIdle()
            val confirm = listOf("Finish paper now", "Submit section now").firstOrNull { has(it) }
            when {
                has(" correct", substring = true) && !has("Next question") -> done = true
                confirm != null -> rule.onNodeWithText(confirm).performScrollTo().performClick()
                has("Next question") -> rule.onNodeWithText("Next question").performScrollTo().performClick()
                has("Finish paper") -> rule.onNodeWithText("Finish paper").performScrollTo().performClick()
                has("Submit section") -> rule.onNodeWithText("Submit section").performScrollTo().performClick()
                else -> Thread.sleep(300)
            }
        }
        rule.waitUntil(30_000) { has(" correct", substring = true) }
        val history = state().exams["history"] as JsonArray
        assertEquals("the finished run is saved in the exam history", 1, history.size)
    }

    private fun has(text: String, substring: Boolean = false) =
        rule.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()

    private fun openFromMore(link: String) {
        rule.onNodeWithText("More").performClick()
        rule.waitUntil(15_000) { has("Tools and settings") }
        rule.onNodeWithText(link).performScrollTo().performClick()
    }

    private fun finishOnboarding() {
        rule.waitUntil(30_000) { has("Start learning") || has("Continue without both voices") }
        val start = if (has("Start learning")) "Start learning" else "Continue without both voices"
        rule.onNodeWithText(start).performScrollTo().performClick()
        rule.waitUntil(30_000) { has("Your islands") }
    }
}
