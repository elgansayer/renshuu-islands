package com.elgansayer.shimasanpo.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** When a choice shows as equal-width segments and when it falls back to chips. */
class ChoicesTest {
    @Test fun twoOrThreeShortOptionsAreSegments() {
        assertTrue(segmentedFits(listOf("System", "Light", "Dark"), 1f))
        assertTrue(segmentedFits(listOf("Once", "Twice"), 1.3f))
    }

    @Test fun fourOrMoreOptionsAreChips() {
        assertFalse(segmentedFits(listOf("Small", "Medium", "Large", "Largest"), 1f))
    }

    @Test fun aSingleOptionIsAChip() {
        assertFalse(segmentedFits(listOf("Only"), 1f))
    }

    @Test fun longLabelsAreChips() {
        assertFalse(segmentedFits(listOf("Say it in Japanese", "Answer the questions"), 1f))
    }

    @Test fun largeFontScalesAreChips() {
        assertFalse(segmentedFits(listOf("System", "Light", "Dark"), 1.31f))
        assertFalse(segmentedFits(listOf("2", "5", "10"), 2f))
    }
}
