package com.elgansayer.renshuuislands.core.session

import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.support.TestData
import com.elgansayer.renshuuislands.core.walk.ClipPlanner
import com.elgansayer.renshuuislands.core.walk.ListenOrder
import com.elgansayer.renshuuislands.core.walk.Phase
import com.elgansayer.renshuuislands.core.walk.PracticeSettings
import com.elgansayer.renshuuislands.core.walk.RouteInputs
import com.elgansayer.renshuuislands.core.walk.RoutePlanner
import com.elgansayer.renshuuislands.core.walk.WalkMode
import com.elgansayer.renshuuislands.core.walk.WalkSettings
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SessionRulesTest {
    private val catalog = TestData.catalog
    private val day = "2026-12-20"

    @Test fun `walk credit counts a pass, a listen, tomorrow for a first listen, and a daily touch`() {
        val id = catalog.courseIslands.first().let { catalog.builtinLines(it.id).first().id }
        var s = WalkActions.credit(UserState(), id, WalkMode.LISTEN, day)
        assertEquals(1, s.passes[id])
        assertEquals(1L, s.progress.records[id]!!.listens)
        assertEquals("2026-12-21", s.progress.records[id]!!.nextReview)
        assertEquals(1.0, s.activity[day]!!.input, 0.0)
        assertEquals(listOf(id), s.activity[day]!!.ids)
        // A second listen keeps the review date and counts once towards the daily goal.
        s = WalkActions.credit(s, id, WalkMode.REPEAT, day)
        assertEquals(2, s.passes[id])
        assertEquals("2026-12-21", s.progress.records[id]!!.nextReview)
        assertEquals(1.0, s.activity[day]!!.shadow, 0.0)
        assertEquals(listOf(id), s.activity[day]!!.ids)
        // Listening never marks a line as known.
        assertFalse(com.elgansayer.renshuuislands.core.progress.Progress.status(s.progress.records[id]!!).known)
    }

    @Test fun `walk point syncs the course cursor and active island`() {
        val walk = WalkSettings.NEW_INSTALL
        val route = RoutePlanner(catalog).path(walk, RouteInputs(), null)
        val line = route.lines[7]
        val s = WalkActions.point(UserState(), route, line.id, false)
        assertEquals(line.id, s.walk.id)
        assertEquals(line.islandId, s.activeIslandId)
        assertEquals(JsonPrimitive(line.islandId), s.course["unit"])
        assertEquals(JsonPrimitive(line.id), s.course["line"])
        assertEquals(JsonPrimitive("lesson"), s.course["view"])
        // The first N5 unit is a story island: stops 0,2,4,6,9,... so line index 7 is in part 3.
        assertEquals(JsonPrimitive(3), s.course["part"])
    }

    @Test fun `part stops match journey js`() {
        assertEquals(0, WalkActions.partAt(false, 0)); assertEquals(1, WalkActions.partAt(false, 3)); assertEquals(4, WalkActions.partAt(false, 14))
        assertEquals(0, WalkActions.partAt(true, 1)); assertEquals(3, WalkActions.partAt(true, 6)); assertEquals(5, WalkActions.partAt(true, 14))
        assertEquals(0, WalkActions.partAt(false, 15))
    }

    @Test fun `speaking time grows only the learner's turn and never shortens it`() {
        val long = catalog.courseIslands.flatMap { catalog.builtinLines(it.id) }.first { it.ttsText.length > 30 }
        val walk = WalkSettings(order = ListenOrder.GUIDED)
        val clips = ClipPlanner.clips(walk, PracticeSettings(), long)
        val more = WalkActions.withSpeakingTime(clips, long)
        clips.zip(more).forEach { (a, b) ->
            if (a.phase == Phase.PROMPT) assertTrue(b.gapMs > a.gapMs) else assertEquals(a.gapMs, b.gapMs)
            assertTrue(b.gapMs - a.gapMs <= 6_000)
        }
        val short = catalog.courseIslands.flatMap { catalog.builtinLines(it.id) }.first { it.ttsText.count { c -> !c.isWhitespace() } <= 12 }
        val c2 = ClipPlanner.clips(walk, PracticeSettings(), short)
        assertEquals(c2, WalkActions.withSpeakingTime(c2, short))
    }

    @Test fun `practice answers adjust comprehension and record a check`() {
        val id = catalog.builtinLines(catalog.courseIslands.first().id).first().id
        var s = Study.answer(UserState(), id, true, Study.Mode.MEANING, false, day)
        assertEquals(1, s.comprehension[id]); assertEquals(1L, s.progress.records[id]!!.attempts); assertEquals(1.0, s.activity[day]!!.practice, 0.0)
        s = Study.answer(s, id, false, Study.Mode.MEANING, false, day)
        s = Study.answer(s, id, false, Study.Mode.MEANING, false, day)
        assertEquals(0, s.comprehension[id])
    }

    @Test fun `recall grades follow gradeRecall`() {
        val id = "x"
        var s = Study.gradeRecall(UserState(), id, Study.Grade.HARD, false, day); assertEquals(1, s.speaking[id])
        s = Study.gradeRecall(s, id, Study.Grade.EASY, false, day); assertEquals(2, s.speaking[id])
        s = Study.gradeRecall(s, id, Study.Grade.EASY, true, day); assertEquals(2, s.speaking[id]) // hinted: no increase
        s = Study.gradeRecall(s, id, Study.Grade.MISSED, false, day); assertEquals(0, s.speaking[id])
        assertEquals(4.0, s.activity[day]!!.recall, 0.0)
        assertNull(s.progress.records[id]) // recall never gives listening credit
    }

    @Test fun `questions always contain the answer and use other lines for meanings`() {
        val lines = catalog.builtinLines(catalog.courseIslands.first().id)
        val pool = catalog.courseIslands.take(5).flatMap { catalog.builtinLines(it.id) }
        val rng = Random(1)
        for (l in lines) {
            for (mode in listOf(Study.Mode.BLANK, Study.Mode.MEANING)) {
                val q = Study.question(l, mode, pool, rng)
                assertTrue(q.correct in q.options)
                assertEquals(q.options.size, q.options.distinct().size)
                assertTrue(q.options.size in 2..4)
            }
            val b = Study.question(l, Study.Mode.BUILDER, pool, rng)
            assertTrue(Study.builderCorrect(l, l.tokens.indices.toList()))
            assertEquals(l.tokens.size, b.tokenOrder.size)
        }
    }
}
