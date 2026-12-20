package com.elgansayer.renshuuislands.core.playback

import com.elgansayer.renshuuislands.core.session.WalkActions
import com.elgansayer.renshuuislands.core.support.FakeRenderer
import com.elgansayer.renshuuislands.core.support.FakeSink
import com.elgansayer.renshuuislands.core.support.TestData
import com.elgansayer.renshuuislands.core.support.VirtualClock
import com.elgansayer.renshuuislands.core.walk.ClipPlanner
import com.elgansayer.renshuuislands.core.walk.Lang
import com.elgansayer.renshuuislands.core.walk.ListenOrder
import com.elgansayer.renshuuislands.core.walk.Phase
import com.elgansayer.renshuuislands.core.walk.PracticeSettings
import com.elgansayer.renshuuislands.core.walk.Route
import com.elgansayer.renshuuislands.core.walk.RouteInputs
import com.elgansayer.renshuuislands.core.walk.RoutePlanner
import com.elgansayer.renshuuislands.core.walk.Section
import com.elgansayer.renshuuislands.core.walk.WalkScope
import com.elgansayer.renshuuislands.core.walk.WalkSettings
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LessonEngineTest {
    private val catalog = TestData.catalog
    private val guided = WalkSettings.NEW_INSTALL

    private class Recorder : EngineListener {
        val heard = mutableListOf<HeardEvent>()
        val bookmarks = mutableListOf<Pair<String, Boolean>>()
        val checkpoints = mutableListOf<Checkpoint>()
        override fun onHeard(event: HeardEvent) { heard += event }
        override fun onBookmark(lineId: String, done: Boolean) { bookmarks += lineId to done }
        override fun onCheckpoint(checkpoint: Checkpoint) { checkpoints += checkpoint }
    }

    private class Rig(val scope: TestScope, walk: WalkSettings, val route: Route) {
        val sink = FakeSink(scope)
        val renderer = FakeRenderer()
        val rec = Recorder()
        val planner = LinePlanner { r, i, starting ->
            val s = r.lines[i]
            val clips = ClipPlanner.clips(walk, PracticeSettings(), s, r.sections[s.islandId]?.let { Section(it.island, it.firstLine) }, starting)
            WalkActions.withTalkBreak(clips, i, walk)
        }
        val engine = LessonEngine(scope.backgroundScope, VirtualClock(scope), renderer, sink, rec)
        fun load(index: Int = 0, play: Boolean = true) = engine.load(route, planner, 1f, index, 0, play)
    }

    private fun route(walk: WalkSettings, from: String? = null, scope: WalkScope = WalkScope.ALL): Route =
        RoutePlanner(catalog).path(walk.copy(scope = scope), RouteInputs(), from)

    private fun dur(t: String) = FakeRenderer.durationFor(t)

    @Test fun guidedLineTimelineIsExactToTheMillisecond() = runTest {
        val r = route(guided)
        val rig = Rig(this, guided, r)
        rig.load()
        val s = r.lines[0]
        // Let the first line play fully and the next one start.
        advanceTimeBy(dur(s.ttsText) * 2 + dur(s.english) + 2000 + 5000 + 2000 + 1_000)
        runCurrent()
        val starts = rig.sink.starts()
        val t0 = starts[0].atMs
        val offsets = starts.take(6).map { it.atMs - t0 }
        val ja = dur(s.ttsText); val en = dur(s.english)
        assertEquals(listOf(0L, ja, ja + 2000, ja + 2000 + en, ja + 2000 + en + 5000, ja + 2000 + en + 5000 + ja), offsets)
        val silences = starts.filter { it.id.contains(".g.") }.take(3).map { it.durationMs }
        assertEquals(listOf(2000L, 5000L, 2000L), silences)
        // The next line starts exactly after the trailing 2 s gap.
        assertEquals(ja + 2000 + en + 5000 + ja + 2000, starts[6].atMs - t0)
        assertTrue(starts[6].id.contains(".s.1.0"))
    }

    @Test fun creditsOnlyCompletedJapaneseAndAdvancesBookmarkAfterFinish() = runTest {
        val r = route(guided)
        val rig = Rig(this, guided, r)
        rig.load()
        val s = r.lines[0]
        val ja = dur(s.ttsText); val en = dur(s.english)
        advanceTimeBy(50 + ja + 2000 + en + 5000 + ja / 2); runCurrent()
        assertEquals(1, rig.rec.heard.size) // model only; English prompt earns nothing
        assertEquals(Phase.MODEL, rig.rec.heard[0].phase)
        assertTrue(rig.rec.bookmarks.isEmpty())
        advanceTimeBy(ja / 2 + 10); runCurrent()
        assertEquals(listOf(Phase.MODEL, Phase.FINISH), rig.rec.heard.map { it.phase })
        // Bookmark moves to line 2 as soon as the finish clip completes...
        assertEquals(r.lines[1].id to false, rig.rec.bookmarks.last())
        // ...while the visible line stays on line 1 during the trailing silence.
        assertEquals(0, rig.engine.state.value.visibleIndex)
        assertTrue(rig.engine.state.value.inGap)
        assertEquals(1, rig.engine.state.value.bookmarkIndex)
    }

    @Test fun speakingBreakPlaysAfterTheLineWithoutHoldingBackItsCredit() = runTest {
        val walk = guided.copy(talkEvery = 1, talkSeconds = 30)
        val r = route(walk)
        val rig = Rig(this, walk, r)
        val clips = rig.planner.clips(r, 0, true)
        assertEquals(listOf(Phase.TALK, Phase.TALK), clips.takeLast(2).map { it.phase })
        rig.load()
        val s = r.lines[0]
        val ja = dur(s.ttsText); val en = dur(s.english)
        advanceTimeBy(50 + ja + 2000 + en + 5000 + ja + 10); runCurrent()
        // The line is credited and the bookmark moves when the last Japanese clip ends, before the break.
        assertEquals(listOf(Phase.MODEL, Phase.FINISH), rig.rec.heard.map { it.phase })
        assertEquals(r.lines[1].id to false, rig.rec.bookmarks.last())
        val starts = rig.sink.starts().size
        advanceTimeBy(clips.sumOf { dur(it.text) + it.gapMs } + 1_000); runCurrent()
        val played = rig.sink.starts().drop(starts).map { it.id }
        assertTrue(played.any { it.contains(".s.0.${clips.size - 2}") })
        assertTrue(played.any { it.contains(".s.1.0") })
        assertTrue(rig.rec.heard.none { it.phase == Phase.TALK })
    }

    @Test fun pauseInAnswerGapResumesTheRemainderOfTheSameExercise() = runTest {
        val r = route(guided)
        val rig = Rig(this, guided, r)
        rig.load()
        val s = r.lines[0]
        val ja = dur(s.ttsText); val en = dur(s.english)
        advanceTimeBy(50 + ja + 2000 + en + 1_234); runCurrent() // 1.234 s into the 5 s answer gap
        assertTrue(rig.engine.state.value.inGap)
        rig.sink.externalPause(PauseReason.USER) // headset pause
        val cp = rig.rec.checkpoints.last()
        assertTrue(cp.inGap)
        assertEquals(1_234L, cp.offsetMs)
        assertEquals(5_000L - 1_234L, cp.remainingGapMs)
        advanceTimeBy(30_000); runCurrent()
        assertEquals(EngineStatus.PAUSED, rig.engine.state.value.status)
        val before = rig.sink.log.size
        rig.engine.play()
        advanceTimeBy(5_000 - 1_234 - 1); runCurrent()
        assertTrue("still in the same gap 1 ms before its end", rig.engine.state.value.inGap)
        advanceTimeBy(2); runCurrent()
        val next = rig.sink.log.drop(before).first { it.kind == "start" }
        assertTrue("answer clip follows", next.id.contains(".s.0.2"))
        assertEquals(0, rig.engine.state.value.visibleIndex)
    }

    @Test fun skipDuringFinalSilenceMovesToTheNextLineWithoutDuplicateCredit() = runTest {
        val r = route(guided)
        val rig = Rig(this, guided, r)
        rig.load()
        val s = r.lines[0]
        val ja = dur(s.ttsText); val en = dur(s.english)
        advanceTimeBy(50 + ja + 2000 + en + 5000 + ja + 500); runCurrent()
        assertEquals(0, rig.engine.state.value.visibleIndex)
        rig.engine.nextLine()
        runCurrent()
        assertEquals(1, rig.engine.state.value.visibleIndex)
        assertEquals(1, rig.engine.state.value.bookmarkIndex)
        advanceTimeBy(100); runCurrent()
        assertEquals(2, rig.rec.heard.count { it.lineId == s.id })
        assertEquals(2, rig.rec.heard.map { it.instanceId }.toSet().size)
    }

    @Test fun seekingOverALineGivesNoCredit() = runTest {
        val r = route(guided)
        val rig = Rig(this, guided, r)
        rig.load()
        advanceTimeBy(60); runCurrent()
        rig.engine.nextLine(); runCurrent()
        rig.engine.nextLine(); runCurrent()
        advanceTimeBy(dur(r.lines[2].ttsText) + 100); runCurrent()
        assertTrue(rig.rec.heard.none { it.lineId == r.lines[0].id || it.lineId == r.lines[1].id })
        assertEquals(listOf(r.lines[2].id), rig.rec.heard.map { it.lineId })
    }

    @Test fun staleSynthesisAfterNavigationIsDiscarded() = runTest {
        val r = route(guided)
        val rig = Rig(this, guided, r)
        val gate = CompletableDeferred<Unit>()
        rig.renderer.gates[r.lines[0].ttsText] = gate
        rig.load()
        runCurrent()
        rig.engine.jumpTo(5); runCurrent()
        gate.complete(Unit) // the old line's audio arrives late
        advanceTimeBy(60); runCurrent()
        val appended = rig.sink.log.filter { it.kind == "append" }.map { it.id }
        assertTrue(appended.none { it.contains(".s.0.") })
        assertTrue(rig.sink.starts().first().id.contains(".s.5.0"))
    }

    @Test fun delayedSynthesisIsReportedAsUnderrunAndThenContinues() = runTest {
        val r = route(guided)
        val rig = Rig(this, guided, r)
        val s = r.lines[0]
        val gate = CompletableDeferred<Unit>()
        rig.renderer.gates[s.english] = gate
        rig.load()
        advanceTimeBy(50 + dur(s.ttsText) + 2000 + 10); runCurrent()
        assertEquals(EngineStatus.WAITING_FOR_VOICE, rig.engine.state.value.status)
        assertEquals(1, rig.engine.state.value.underruns)
        gate.complete(Unit)
        advanceTimeBy(60); runCurrent()
        assertEquals(EngineStatus.PLAYING, rig.engine.state.value.status)
        assertEquals(Phase.PROMPT, rig.engine.state.value.clip?.phase)
    }

    @Test fun corruptAudioIsRetriedThenSucceeds() = runTest {
        val r = route(guided)
        val rig = Rig(this, guided, r)
        rig.renderer.corruptOnce += r.lines[0].ttsText
        rig.load()
        advanceTimeBy(3_000); runCurrent()
        assertEquals(EngineStatus.PLAYING, rig.engine.state.value.status)
        assertTrue(rig.renderer.requests.count { it.text == r.lines[0].ttsText } >= 2)
    }

    @Test fun persistentCorruptionStopsWithThePlaceKept() = runTest {
        val r = route(guided)
        val rig = Rig(this, guided, r)
        rig.renderer.corruptAlways += r.lines[3].ttsText
        rig.load(index = 3)
        advanceTimeBy(5_000); runCurrent()
        val st = rig.engine.state.value
        assertEquals(EngineStatus.ERROR, st.status)
        assertEquals(3, st.visibleIndex)
        assertNotNull(st.error)
    }

    @Test fun missingJapaneseVoiceExplainsAndRetryResumesAtTheSamePlace() = runTest {
        val r = route(guided)
        val rig = Rig(this, guided, r)
        rig.renderer.missing += Lang.JA
        rig.load(index = 7)
        advanceTimeBy(100); runCurrent()
        val st = rig.engine.state.value
        assertEquals(EngineStatus.ERROR, st.status)
        assertEquals(Lang.JA, st.errorLang)
        assertEquals(7, st.visibleIndex)
        rig.renderer.missing.clear() // learner installed the voice
        rig.engine.retry()
        advanceTimeBy(100); runCurrent()
        assertEquals(EngineStatus.PLAYING, rig.engine.state.value.status)
        assertEquals(7, rig.engine.state.value.visibleIndex)
    }

    @Test fun neverRendersTheWholeCourseAhead() = runTest {
        val r = route(guided)
        val rig = Rig(this, guided, r)
        rig.load()
        advanceTimeBy(500); runCurrent()
        assertTrue("window bounded: ${rig.renderer.requests.size}", rig.renderer.requests.size <= 12)
    }

    @Test fun crossesIslandBoundariesWithoutStopping() = runTest {
        val walk = guided.copy(announce = true)
        val r = route(walk)
        val rig = Rig(this, walk, r)
        rig.load(index = 13) // two lines before the end of island 1
        advanceTimeBy(5 * 60_000); runCurrent()
        val st = rig.engine.state.value
        assertTrue("reached island 3: ${st.visibleIndex}", st.visibleIndex >= 30)
        assertEquals(EngineStatus.PLAYING, st.status)
        val titles = rig.renderer.requests.filter { it.text.startsWith("Level N5. Island") }.map { it.text }
        assertTrue(titles.any { it.contains("Island 2.") })
        assertTrue(titles.any { it.contains("Island 3.") })
    }

    @Test fun endOfRouteStopsClearlyWithoutWrapping() = runTest {
        val r = route(guided, from = catalog.builtinLines(catalog.courseIslands.first().id)[13].id, scope = WalkScope.ISLAND)
        val rig = Rig(this, guided, r)
        rig.load(index = r.at)
        advanceTimeBy(5 * 60_000); runCurrent()
        val st = rig.engine.state.value
        assertEquals(EngineStatus.ENDED, st.status)
        assertTrue(st.done)
        assertEquals(r.lines.size - 1, st.visibleIndex)
        rig.engine.play(); runCurrent()
        assertEquals(EngineStatus.ENDED, rig.engine.state.value.status)
        assertTrue(rig.rec.bookmarks.last().second)
    }

    @Test fun sleepTimerEndOfIslandPausesAtTheBoundary() = runTest {
        val r = route(guided)
        val rig = Rig(this, guided, r)
        rig.load(index = 14)
        rig.engine.setSleepTimer(SleepTimer(endOfIsland = true))
        advanceTimeBy(2 * 60_000); runCurrent()
        val st = rig.engine.state.value
        assertEquals(EngineStatus.PAUSED, st.status)
        assertEquals(15, st.visibleIndex)
        assertEquals(1, rig.rec.heard.map { it.lineId }.distinct().size)
    }

    @Test fun routineChangeMidSessionKeepsTheCurrentLine() = runTest {
        val r = route(guided)
        val rig = Rig(this, guided, r)
        rig.load(index = 4)
        advanceTimeBy(800); runCurrent()
        val other = WalkSettings(order = ListenOrder.JA_EN)
        rig.engine.replan({ rr, i, st -> ClipPlanner.clips(other, PracticeSettings(), rr.lines[i], null, st) }, 1f)
        advanceTimeBy(100); runCurrent()
        val st = rig.engine.state.value
        assertEquals(4, st.visibleIndex)
        assertEquals(3, st.clipCount) // ja, ja, en
        assertFalse(st.done)
    }

    @Test fun stopKeepsPlaceAndPlayRebuilds() = runTest {
        val r = route(guided)
        val rig = Rig(this, guided, r)
        rig.load(index = 2)
        advanceTimeBy(1_000); runCurrent()
        rig.engine.stop()
        assertEquals(EngineStatus.IDLE, rig.engine.state.value.status)
        assertEquals(0, rig.rec.checkpoints.last().clipIndex)
        assertEquals(r.lines[2].id, rig.rec.checkpoints.last().lineId)
        rig.engine.play()
        advanceTimeBy(100); runCurrent()
        assertEquals(EngineStatus.PLAYING, rig.engine.state.value.status)
        assertEquals(2, rig.engine.state.value.visibleIndex)
    }

    @Test fun duplicateSinkEventsCreditOnce() = runTest {
        val r = route(guided)
        val rig = Rig(this, guided, r)
        rig.load()
        advanceTimeBy(50 + dur(r.lines[0].ttsText) + 1); runCurrent()
        val id = rig.sink.log.first { it.kind == "end" }.id
        rig.engine.onItemEnded(id, true)
        assertEquals(1, rig.rec.heard.size)
    }

    @Test fun nextAndPreviousIslandAndRestart() = runTest {
        val r = route(guided)
        val rig = Rig(this, guided, r)
        rig.load(index = 20)
        runCurrent()
        rig.engine.nextIsland(); runCurrent()
        assertEquals(30, rig.engine.state.value.visibleIndex)
        rig.engine.previousIsland(); runCurrent()
        assertEquals(15, rig.engine.state.value.visibleIndex)
        rig.engine.jumpTo(18); runCurrent()
        rig.engine.restartIsland(); runCurrent()
        assertEquals(15, rig.engine.state.value.visibleIndex)
        rig.engine.previousOrRestart(elapsedInLineMs = 5_000); runCurrent()
        assertEquals(15, rig.engine.state.value.visibleIndex)
        rig.engine.previousOrRestart(elapsedInLineMs = 1_000); runCurrent()
        assertEquals(14, rig.engine.state.value.visibleIndex)
    }
}
