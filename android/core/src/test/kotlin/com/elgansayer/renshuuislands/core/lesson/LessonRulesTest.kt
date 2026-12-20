package com.elgansayer.renshuuislands.core.lesson

import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.backup.WebNormaliser
import com.elgansayer.renshuuislands.core.content.Sentence
import com.elgansayer.renshuuislands.core.progress.Progress
import com.elgansayer.renshuuislands.core.support.Ids
import com.elgansayer.renshuuislands.core.support.TestData
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Island Study-tab rules. Web cases from web/tests/app.test.mjs are cited by line. */
class LessonRulesTest {
    private val day = "2026-12-08"
    private val deck: List<Sentence> = TestData.catalog.builtinLines("routine")
    private val ids = deck.map { it.id }

    private fun overviewToday(s: UserState) = Progress.overview(s.progress, s.activity, ids.toSet(), day, 2).today

    @Test fun defaultsMatchTheWebSettings() {
        val s = UserState()
        assertEquals("learning", LessonRules.deckFocus(s))
        assertEquals("2", LessonRules.sessionSize(s))
        assertEquals(2, LessonRules.sessionLimit(s))
        assertTrue(LessonRules.spacing(s))
        assertEquals(1, LessonRules.listeningStage(s))
        // A missing spacing value is still the web default (true), not false.
        assertTrue(LessonRules.spacing(s.copy(settings = JsonObject(s.settings - "spacing"))))
        assertNull(LessonRules.sessionLimit(LessonRules.withDeckSetting(s, "sessionSize", "all")))
    }

    // app.test.mjs:223 "too-easy sentences are parked from learning, retained in known/all, and can be restored"
    @Test fun tooEasyIsParkedFromLearningButKeptInKnownOnlyAndAll() {
        var s = UserState()
        val d = LessonRules.difficulty(s, "routine-1", "easy", day)!!
        s = d.state
        assertEquals("Parked as known · you marked. It stays in All and Known only.", d.toast)
        assertFalse(LessonRules.currentDeck(s, deck, 1, day).any { it.id == "routine-1" })
        assertTrue(s.progress.records["routine-1"]!!.parked)
        s = LessonRules.setStage(s, 3)
        assertTrue(LessonRules.currentDeck(s, deck, LessonRules.listeningStage(s), day).any { it.id == "routine-1" })
        s = LessonRules.withDeckSetting(LessonRules.setStage(s, 1), "deckFocus", "all")
        assertTrue(LessonRules.currentDeck(s, deck, 1, day).any { it.id == "routine-1" })
        s = LessonRules.difficulty(s, "routine-1", "restore", day)!!.state
        s = LessonRules.withDeckSetting(s, "deckFocus", "learning")
        assertTrue(LessonRules.currentDeck(s, deck, 1, day).any { it.id == "routine-1" })
        assertFalse(s.progress.records["routine-1"]!!.parked)
        assertEquals(2, s.comprehension["routine-1"])
    }

    // app.test.mjs:213 "marking known and clearing it persist honestly without inflating daily practice"
    @Test fun understoodMarksKnownWithoutDailyCreditAndLearningClearsIt() {
        var s = UserState(passes = mapOf("routine-1" to 9), speaking = mapOf("routine-1" to 1))
        s = LessonRules.understood(s, "routine-1", day)
        assertTrue(s.progress.records["routine-1"]!!.manualKnown)
        assertEquals(2, s.comprehension["routine-1"])
        assertEquals(0, overviewToday(s))
        val d = LessonRules.difficulty(s, "routine-1", "learning", day)!!
        s = d.state
        assertFalse(s.progress.records["routine-1"]!!.manualKnown)
        assertFalse(s.progress.records["routine-1"]!!.legacyKnown)
        assertEquals(1, s.comprehension["routine-1"])
        assertEquals(9, s.passes["routine-1"])
        assertEquals(1, s.speaking["routine-1"])
        assertFalse(d.needsSupport)
    }

    // app.js:705: "Needs support" returns to Study with English shown and saves stage 1.
    @Test fun needsSupportReturnsToTheStudyStage() {
        val s = LessonRules.setStage(UserState(comprehension = mapOf("routine-2" to 3)), 2)
        val d = LessonRules.difficulty(s, "routine-2", "hard", day)!!
        assertTrue(d.needsSupport)
        assertEquals(1, LessonRules.listeningStage(d.state))
        assertEquals(1, d.state.comprehension["routine-2"])
        assertEquals("hard", d.state.progress.records["routine-2"]!!.difficulty)
        assertEquals("Marked for support. English and word help are ready.", d.toast)
        assertNull(LessonRules.difficulty(s, "routine-2", "bogus", day))
    }

    // app.test.mjs:284 "visibility loss leaves active shadow playback running and completed input progress saves"
    @Test fun inputOnlyStudyLoopHearsTwoSentencesOnceEachThenStops() {
        var s = LessonRules.withSetting(UserState(), "inputOnly", true)
        assertEquals(1, LessonRules.reps(s))
        assertEquals(700, LessonRules.gapMs(s))
        assertEquals("input", LessonRules.touchKind(s))
        var index = 0
        var completed = 0
        var stopped: LessonRules.Advance? = null
        while (stopped == null) {
            val list = LessonRules.currentDeck(s, deck, 1, day)
            val line = list[index]
            repeat(LessonRules.reps(s)) { s = LessonRules.heard(s, line.id, LessonRules.touchKind(s), day) }
            completed++
            val a = LessonRules.afterSentence(index, list.size, completed, LessonRules.sessionSize(s), 1)
            index = a.index
            if (a.stop) stopped = a
        }
        assertEquals("2 sentences listened to. Your progress is saved.", stopped.toast)
        assertEquals(2, index)
        assertEquals(2, overviewToday(s))
        assertEquals(2, s.passes.size)
        assertEquals(1L, s.progress.records["routine-1"]!!.listens)
        assertFalse(s.progress.records["routine-1"]!!.manualKnown)
        assertEquals(2.0, s.activity[day]!!.input, 0.0)
        assertEquals(0.0, s.activity[day]!!.shadow, 0.0)
    }

    // app.test.mjs:326: a heard Japanese line is exposure, never known proof.
    @Test fun heardNeverMarksKnown() {
        var s = UserState()
        repeat(5) { s = LessonRules.heard(s, "routine-1", "shadow", day) }
        assertFalse(LessonRules.known(s, "routine-1"))
        assertEquals(5, s.passes["routine-1"])
        assertEquals(5.0, s.activity[day]!!.shadow, 0.0)
        assertEquals(1, overviewToday(s))
        assertEquals(s, LessonRules.heard(s, "routine-1", "shadow", "not-a-day"))
    }

    // app.js:88-95 `listenCourse`: the first course listen schedules tomorrow; Study listens schedule today.
    @Test fun courseListenSchedulesTomorrowOnlyTheFirstTime() {
        var s = LessonRules.heardCourse(UserState(), "routine-1", day)
        assertEquals("2026-12-09", s.progress.records["routine-1"]!!.nextReview)
        assertEquals(1.0, s.activity[day]!!.input, 0.0)
        s = LessonRules.heardCourse(s, "routine-1", "2026-12-12")
        assertEquals("2026-12-09", s.progress.records["routine-1"]!!.nextReview)
        assertEquals(2, s.passes["routine-1"])
        assertEquals(day, LessonRules.heard(UserState(), "routine-2", "shadow", day).progress.records["routine-2"]!!.nextReview)
        assertFalse(LessonRules.known(s, "routine-1"))
    }

    // app.js:536: the island end stops Study and Listen, but Known only loops.
    @Test fun shadowLoopEndOfIslandAndSessionSize() {
        assertEquals(LessonRules.Advance(7, true, "Island complete. A little more natural each time."), LessonRules.afterSentence(7, 8, 1, "all", 1))
        assertEquals(LessonRules.Advance(7, true, "Island complete. A little more natural each time."), LessonRules.afterSentence(7, 8, 1, "all", 2))
        assertEquals(LessonRules.Advance(0, false, null), LessonRules.afterSentence(7, 8, 1, "all", 3))
        assertEquals(LessonRules.Advance(4, false, null), LessonRules.afterSentence(3, 8, 4, "5", 1))
        // The session limit wins over the island end and wraps to the first line.
        assertEquals(LessonRules.Advance(0, true, "5 sentences listened to. Your progress is saved."), LessonRules.afterSentence(7, 8, 5, "5", 3))
    }

    // app.test.mjs:336 (donor presses next twice: the bookmark is routine-3) and app.js:461 wrapping.
    @Test fun nextAndPreviousWrap() {
        assertEquals(2, LessonRules.nav(LessonRules.nav(0, 1, 8), 1, 8))
        assertEquals("routine-3", deck[2].id)
        assertEquals(7, LessonRules.nav(0, -1, 8))
        assertEquals(0, LessonRules.nav(7, 1, 8))
        assertEquals(0, LessonRules.nav(0, -1, 0))
        assertEquals(0, LessonRules.clamp(5, 0))
        assertEquals(2, LessonRules.clamp(5, 3))
    }

    @Test fun studyDeckAppliesFocusLevelRetiredAndReview() {
        var s = Progress.mark(UserState().progress, "routine-1", "easy", day).let { UserState(progress = it) }
        assertEquals(deck.size - 1, LessonRules.studyDeck(s, deck, day).size)
        // routine-8 is the island's only N4 line.
        s = LessonRules.withDeckSetting(s, "levelFilter", "N4")
        assertEquals(listOf("routine-8"), LessonRules.studyDeck(s, deck, day).map { it.id })
        s = LessonRules.withDeckSetting(s, "levelFilter", "N2")
        assertTrue(LessonRules.studyDeck(s, deck, day).isEmpty())
        s = LessonRules.withDeckSetting(s, "levelFilter", "all")
        // Retired islands leave learning and review decks but stay in "all".
        val retired = s.copy(course = JsonObject(s.course + ("retired" to JsonArray(listOf(JsonPrimitive("routine"))))))
        assertTrue(LessonRules.studyDeck(retired, deck, day).isEmpty())
        assertEquals(deck.size, LessonRules.studyDeck(LessonRules.withDeckSetting(retired, "deckFocus", "all"), deck, day).size)
        // Review keeps due lines: new lines are due, a line reviewed for next week is not.
        val review = LessonRules.withDeckSetting(LessonRules.understood(s, "routine-2", day), "deckFocus", "review")
        val due = LessonRules.studyDeck(review, deck, day).map { it.id }
        assertFalse("routine-1" in due)
        assertFalse("routine-2" in due)
        assertTrue("routine-3" in due)
    }

    @Test fun recallQueueIsCutToTheSessionSize() {
        val s = UserState()
        assertEquals(2, LessonRules.recallQueue(deck, s, Random(1)).size)
        assertEquals(5, LessonRules.recallQueue(deck, LessonRules.withDeckSetting(s, "sessionSize", "5"), Random(1)).size)
        assertEquals(deck.map { it.id }.toSet(), LessonRules.recallQueue(deck, LessonRules.withDeckSetting(s, "sessionSize", "all"), Random(1)).toSet())
    }

    // app.js:726 `jump`: show every line, open it in Study; a parked line returns to the Study stage.
    @Test fun jumpShowsAllLinesAndOpensTheLine() {
        var s = LessonRules.difficulty(UserState(), "routine-4", "easy", day)!!.state
        s = LessonRules.withDeckSetting(s, "levelFilter", "N5")
        val fromLines = LessonRules.jump(s, deck, "routine-4", fromStudyTab = false, stage = 2, day = day)
        assertEquals("all", LessonRules.deckFocus(fromLines.state))
        assertEquals("all", LessonRules.levelFilter(fromLines.state))
        assertEquals(1, fromLines.stage)
        assertEquals(3, fromLines.index)
        // Within Study at Known only, a known line keeps the stage; an unknown one returns to Study.
        val known = LessonRules.jump(s, deck, "routine-4", fromStudyTab = true, stage = 3, day = day)
        assertEquals(3, known.stage)
        assertEquals(0, known.index)
        val unknown = LessonRules.jump(s, deck, "routine-6", fromStudyTab = true, stage = 3, day = day)
        assertEquals(1, unknown.stage)
        assertEquals(5, unknown.index)
        // The stage from a jump is not saved.
        assertEquals(1, LessonRules.listeningStage(unknown.state))
    }

    // app.js:72 `setIsland` and app.js:722 `choose-island`.
    @Test fun openingAnIslandResetsAnUnmatchedLevelFilter() {
        val n2 = LessonRules.withDeckSetting(UserState(), "levelFilter", "N2")
        assertEquals("all", LessonRules.levelFilter(LessonRules.levelFilterOnOpen(n2, deck)))
        val n4 = LessonRules.withDeckSetting(UserState(), "levelFilter", "N4")
        assertEquals("N4", LessonRules.levelFilter(LessonRules.levelFilterOnOpen(n4, deck)))
        val n5 = LessonRules.withDeckSetting(UserState(), "levelFilter", "N5")
        assertEquals("N5", LessonRules.levelFilter(LessonRules.levelFilterOnOpen(n5, deck)))
        val chosen = LessonRules.chooseIsland(LessonRules.withDeckSetting(LessonRules.setStage(n2, 3), "deckFocus", "all"), "routine", deck)
        assertEquals("learning", LessonRules.deckFocus(chosen))
        assertEquals(1, LessonRules.listeningStage(chosen))
        assertEquals("shadow", chosen.tab)
        assertEquals("routine", chosen.activeIslandId)
        assertEquals("all", LessonRules.levelFilter(chosen))
    }

    @Test fun stageLabelsAndEnglishVisibility() {
        val s = UserState()
        assertEquals("Listen, then say it with me", LessonRules.overline(s, 1))
        assertEquals("Follow the meaning · speaking is optional", LessonRules.overline(LessonRules.withSetting(s, "inputOnly", true), 1))
        assertEquals("Let the Japanese come first", LessonRules.overline(s, 2))
        assertEquals("Familiar words, natural rhythm", LessonRules.overline(s, 3))
        assertTrue(LessonRules.showEnglish(1, false))
        assertFalse(LessonRules.showEnglish(2, false))
        assertTrue(LessonRules.showEnglish(3, true))
        assertEquals("Listen & repeat", LessonRules.playLabel(s, false))
        assertEquals("Shadow with the voice", LessonRules.playLabel(LessonRules.withSetting(s, "shadowGap", 0), false))
        assertEquals("Listen 2 of 3", LessonRules.repLabel(s, 1))
        assertEquals(Stage.KNOWN, Stage.of(3))
    }

    @Test fun spacingJoinsOrRemovesWordSpaces() {
        val line = deck.first()
        assertEquals(line.tokens.joinToString(" ") { it.kana } + line.ending, LessonRules.kana(line, true))
        assertEquals(line.tokens.joinToString("") { it.kana } + line.ending, LessonRules.kana(line, false))
        assertEquals("パン を たべる。", LessonRules.kanaText("パン  を たべる。", true))
        assertEquals("パンをたべる。", LessonRules.kanaText("パン を たべる。", false))
    }

    // Saved settings survive the normaliser unchanged (the website reads the same JSON).
    @Test fun lessonSettingsRoundTripThroughTheNormaliser() {
        var s = UserState()
        s = LessonRules.setStage(s, 3)
        s = LessonRules.withDeckSetting(s, "deckFocus", "review")
        s = LessonRules.withDeckSetting(s, "sessionSize", "all")
        s = LessonRules.withSetting(s, "spacing", false)
        val back = WebNormaliser.normalise(WebNormaliser.toWebJson(s, null), Ids.ids).state
        assertEquals(s.settings, back.settings)
        assertEquals(3, LessonRules.listeningStage(back))
        assertEquals("review", LessonRules.deckFocus(back))
        assertEquals("all", LessonRules.sessionSize(back))
        assertFalse(LessonRules.spacing(back))
    }
}
