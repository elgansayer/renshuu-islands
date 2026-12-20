package com.elgansayer.shimasanpo

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo

/** Text that is only on the Study tab's first screen. */
const val STUDY_HUB = "Listen and speak"

/** Text that is only on the Settings tab's first screen. */
const val SETTINGS_ROOT = "Appearance"

fun ComposeTestRule.shows(text: String) = onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

/** Taps a navigation tab. A screen title can share the tab's label, so this matches the tab role too. */
fun ComposeTestRule.openTab(label: String) {
    onNode(hasText(label) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).performClick()
}

fun ComposeTestRule.openFromStudy(link: String) {
    openTab("Study")
    waitUntil(15_000) { shows(STUDY_HUB) }
    onNodeWithText(link).performScrollTo().performClick()
}

fun ComposeTestRule.openFromSettings(link: String) {
    openTab("Settings")
    waitUntil(15_000) { shows(SETTINGS_ROOT) }
    onNodeWithText(link).performScrollTo().performClick()
}
