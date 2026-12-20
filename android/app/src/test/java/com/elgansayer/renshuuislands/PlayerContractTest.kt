package com.elgansayer.renshuuislands

import com.elgansayer.renshuuislands.core.walk.WalkMode
import com.elgansayer.renshuuislands.core.walk.WalkSettings
import com.elgansayer.renshuuislands.playback.PlayerView
import com.elgansayer.renshuuislands.ui.screens.Routine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PlayerContractTest {
    @Test fun playerViewSurvivesTheSessionExtrasBundle() {
        val v = PlayerView(
            ready = true, status = "PLAYING", playWhenReady = true, lineId = "n5-hello-3", islandId = "n5-hello", islandName = "Hello",
            level = "N5", islandNumber = 1, lineInIsland = 3, islandLineCount = 15, routeIndex = 2, routeSize = 9300, done = false,
            clipText = "Good morning.", clipLang = "en-GB", clipPhase = "prompt", clipLabel = "Say it in Japanese", clipIndex = 1,
            clipCount = 3, inGap = true, gapMs = 5000, positionMs = 1200, snapshotElapsedMs = 42, sleepDeadlineMs = 7, mode = "listen", order = "guided",
        )
        assertEquals(v, PlayerView.from(PlayerView.wrap(v)))
    }

    @Test fun guidedAndRecallHideTheJapaneseAnswerDuringThePrompt() {
        val guided = PlayerView(mode = "listen", order = "guided", clipPhase = "prompt")
        assertFalse(guided.revealJapanese)
        assertTrue(guided.copy(clipPhase = "finish").revealJapanese)
        assertTrue(guided.copy(clipPhase = "model").revealJapanese)
        assertFalse(PlayerView(mode = "recall", clipPhase = "prompt").revealJapanese)
        assertFalse(PlayerView(mode = "recall").revealJapanese)
        assertTrue(PlayerView(mode = "listen", order = null, clipPhase = "prompt").revealJapanese)
    }

    @Test fun countdownFreezesWhilePaused() {
        val v = PlayerView(status = "PLAYING", playWhenReady = true, inGap = true, gapMs = 5000, positionMs = 1000, snapshotElapsedMs = 10_000)
        assertEquals(3000, v.gapRemainingMs(11_000))
        assertEquals(4000, v.copy(playWhenReady = false, status = "PAUSED").gapRemainingMs(99_000))
    }

    @Test fun routinesRoundTripThroughWebWalkFields() {
        for (r in Routine.entries) assertEquals(r, Routine.of(r.apply(WalkSettings.NEW_INSTALL)))
        assertEquals(Routine.GUIDED, Routine.of(WalkSettings.NEW_INSTALL))
        assertEquals(WalkMode.RECALL, Routine.RECALL.apply(WalkSettings()).mode)
    }
}
