package com.elgansayer.renshuuislands.core.course

import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.backup.WebNormaliser
import com.elgansayer.renshuuislands.core.progress.Progress
import com.elgansayer.renshuuislands.core.session.WalkActions
import com.elgansayer.renshuuislands.core.support.Ids
import com.elgansayer.renshuuislands.core.support.TestData
import com.elgansayer.renshuuislands.core.time.Days
import com.elgansayer.renshuuislands.core.walk.RouteInputs
import com.elgansayer.renshuuislands.core.walk.RoutePlanner
import com.elgansayer.renshuuislands.core.walk.WalkSettings
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ports of the course cases in web/tests/app.test.mjs (line numbers in each test name comment). */
class JourneyTest {
    private val journey = Shared.journey
    private val book = journey.book

    /** A learner driving the course screen like the web test helper `act(r, name, id)`. */
    private inner class Sim(var s: UserState = UserState(), var day: String = "2026-12-20") {
        var ui = CourseUi()
        var step: Step? = null
        val c: Course get() = journey.course(s)

        fun act(name: String, id: String = ""): Sim {
            when (name) {
                // The screen plays the clip; a completed play unlocks the answer (journey.js:413).
                "audio" -> when (id) {
                    "question" -> ui = ui.copy(heard = true)
                    "pair", "whole" -> journey.playlist(s, c, id).forEach { s = journey.creditListen(s, it.id, day) }
                }
                "model" -> ui = ui.copy(model = true)
                "show-ask" -> ui = ui.copy(showAsk = true)
                else -> {
                    val st = journey.handle(s, name, id, day, ui) ?: return this
                    step = st
                    s = st.state
                    if (st.clearQuiz) ui = ui.copy(heard = false)
                    ui = if (st.retell != null) CourseUi(retell = st.retell) else ui.copy(retell = null)
                }
            }
            return this
        }

        /** Reload: the saved state passes through the web-format normaliser. */
        fun reload(): Sim = Sim(roundTrip(s), day)
        fun nextDay(): Sim { day = Days.add(day, 1); return this }
        fun results() = journey.results(c, c.quiz!!)
        fun today() = s.activity[day]?.ids?.size ?: 0
    }

    private fun roundTrip(s: UserState): UserState = WebNormaliser.normalise(WebNormaliser.toWebJson(s, null), Ids.ids).state

    /** app.test.mjs:536 `passCourseCheck`. */
    private fun Sim.pass(id: String, type: String = "unit", last: String = "0") {
        act(type, id); act("answer", "0"); act("advance")
        act("audio", "question"); act("answer", "0"); act("advance")
        if (type == "later") { act("answer", last); act("advance") }
    }

    @Test fun `levels have stable islands, 15 lines each and 3 + 6 checks (app_test 405, 541)`() {
        assertEquals(620, book.units.size)
        assertEquals(listOf(80, 120, 180, 240), book.levels.map { book.group(it).size })
        var questions = 0
        for (l in book.levels) {
            questions += book.exams[l]!!.start.size + book.exams[l]!!.final.size
            assertEquals(3, book.exams[l]!!.start.size); assertEquals(6, book.exams[l]!!.final.size)
        }
        for (u in book.units) {
            assertEquals(u.id, 15, book.lines(u).size)
            assertTrue(u.focusIndex in 0..5)
            assertNotNull(book.targets("later", u.id)); assertEquals(2, book.targets("grammar-test", u.id)!!.size)
            assertEquals(3, u.reverse!!.readings!!.toSet().size)
            questions += u.questions.size + u.later.size
            for (q in u.questions + u.later + listOfNotNull(u.probe, u.reverse)) assertEquals(3, q.options.toSet().size)
            // Grammar labels, explanations and prompts read entirely in kana through the guide.
            val prose = ReadingGuide.apply(u.grammar + " " + u.focusExplain + " " + u.prompt)
            assertFalse("${u.id}: $prose", prose.codePoints().anyMatch { Character.UnicodeScript.of(it) == Character.UnicodeScript.HAN })
        }
        assertEquals(2516, questions)
        assertEquals(118, book.syllabary.sumOf { it.pairs.size })
        assertEquals(17, book.syllabary.size)
        assertEquals(48, book.units.count { it.story && it.context != null })
    }

    @Test fun `manual skip persists across reload without credit, then restores progress (app_test 430)`() {
        val id = "n5-hello"
        val r = Sim().act("open", id).act("follow")
        assertEquals(2, r.today())
        r.act("skip", id)
        assertEquals("Island skipped. Find it under Skipped islands.", r.step!!.toast)
        val r2 = r.reload()
        assertEquals(listOf(id), r2.c.retired)
        assertEquals(0, Progress.overview(r2.s.progress, r2.s.activity, book.coreIds, r2.day, 2).known)
        assertEquals("map", r2.c.view)
        r2.act("skip", id).act("open", id)
        assertEquals(1, r2.c.part)
        assertEquals(2, journey.reached(r2.s, r2.c, book.unit(id)!!))
        assertTrue(r2.c.passed.isEmpty())
    }

    @Test fun `two fresh situations require both answers and keep support through reload (app_test 447)`() {
        val r = Sim().act("open", "n5-hello").act("unit", "n5-hello")
        r.act("answer", "0").act("advance")
        r.act("answer", "0") // listening without hearing it: ignored
        assertEquals(1, r.c.quiz!!.answers.size)
        r.act("hint")
        val back = r.reload()
        assertEquals("quiz", back.c.view)
        back.act("answer", "0").act("advance")
        assertEquals(false, back.c.passed["n5-hello"]!!.audio)
        assertEquals("2 of 2 correct · Used text for listening", back.results().detail)
        back.act("unit", "n5-hello").act("answer", "0").act("advance")
        back.act("audio", "question").act("answer", "0").act("advance")
        assertEquals(true, back.c.passed["n5-hello"]!!.audio)
        assertEquals("With text", back.c.first["n5-hello-check-1"]!!.kind)
        assertTrue(back.results().actions.any { it.label == "Next island" })
    }

    @Test fun `wrong answer offers review and keeps the first result when retried (app_test 462)`() {
        val id = "n3-rail"
        val r = Sim().act("open", id)
        for (choice in listOf("1", "0")) {
            r.act("unit", id).act("answer", choice).act("advance").act("hint").act("answer", "0").act("advance")
            if (choice == "1") {
                assertNull(r.c.passed[id])
                assertTrue(r.results().actions.any { it.label == "Try again" })
                assertEquals(true, r.c.memory[id]!!.needs)
            }
        }
        assertEquals(false, r.c.first["n3-rail-check-0"]!!.correct)
        assertTrue(r.results().actions.any { it.label == "Same topic · N2" && it.id == "n2-rail" })
        val n3 = journey.firstScores(r.c).first { it.level == "N3" }
        assertTrue(n3.kinds.contains(Triple("Reading", 0, 1)))
    }

    @Test fun `placement and checkpoint questions gate listening and results reload (app_test 472)`() {
        val r = Sim()
        for (level in book.levels) for (type in listOf("start", "final")) {
            r.act(type, level)
            for (item in book.targets(type, level)!!) {
                if (item.listening) {
                    val before = r.c.quiz!!.answers.size
                    r.act("answer", "0")
                    assertEquals("a listening answer needs the audio first", before, r.c.quiz!!.answers.size)
                    r.act("audio", "question")
                }
                r.act("answer", "0").act("advance")
            }
            val title = r.results().title
            if (type == "start") assertTrue(title, title.endsWith("looks comfortable") || title == "Try N2")
            else assertEquals("Checkpoint reached", title)
        }
        val c = r.reload().c
        assertEquals(36, c.first.size)
        assertTrue(c.retired.isEmpty())
        for (level in book.levels) { assertEquals(6, c.scores[level]!!.correct); assertTrue(c.scores[level]!!.independent) }
    }

    @Test fun `parked course lines leave the queue and pair playback credits played lines (app_test 488)`() {
        val r = Sim().act("open", "n2-rail")
        r.act("park", "n2-rail-1").act("audio", "pair")
        assertEquals(listOf("n2-rail-2"), journey.playlist(r.s, r.c, "pair").map { it.id })
        assertEquals(1, r.today())
        r.act("follow")
        assertEquals(1, r.today())
        r.act("map")
        assertTrue(journey.reviews(r.s, r.c, r.day).isEmpty())
        r.nextDay().act("map")
        assertEquals(listOf("n2-rail-2"), journey.reviews(r.s, r.c, r.day))
        val go = journey.handle(r.s, "review", "", r.day)!!.go as CourseGo.Review
        assertEquals(listOf("n2-rail-2"), go.ids)
        r.act("skip", "n2-rail")
        assertTrue(journey.reviews(r.s, r.c, r.day).isEmpty())
    }

    @Test fun `kana guide and writing preference persist (app_test 527)`() {
        val r = Sim().act("map").act("kana").act("row", "15").act("kana-known")
        val back = r.reload()
        assertEquals(15, back.c.kanaRow)
        assertEquals(listOf(15), back.c.kanaRows)
        assertEquals("kana", back.c.view)
        back.act("open", "n2-rail")
        assertFalse(back.c.kanji)
        back.act("kanji")
        assertTrue(back.reload().c.kanji)
        back.act("row", "99")
        assertEquals(15, back.c.kanaRow)
    }

    @Test fun `bulk skip and undo keep studied lines and grammar skips (app_test 557)`() {
        val r = Sim().act("level", "N5").act("open", "n5-hello").act("follow").act("grammar-known", "n5-hello").act("map")
        val atlas = Shared.atlas
        val page = atlas.filtered(r.s, r.c, "map", AtlasFilter(), r.day).take(10).map { it.id }
        val (step, changed) = journey.bulk(r.s, page, skip = true)
        r.s = step.state
        assertEquals(10, r.c.retired.size)
        assertEquals("10 islands set aside.", step.toast)
        val re = r.reload()
        assertEquals(10, re.c.retired.size)
        assertEquals(2, re.c.seen.size)
        assertEquals(listOf("n5-hello"), re.c.grammar)
        r.s = journey.bulk(r.s, changed, skip = false).first.state
        assertEquals(0, r.c.retired.size)
        r.act("grammar")
        assertEquals("grammar", r.c.view)
        val found = atlas.filtered(r.s, r.c, "library", AtlasFilter(query = "次第"), r.day)
        assertTrue(found.any { it.name == "The ridge reopens" })
    }

    @Test fun `later memory needs a second day, a grammar answer and independent listening (app_test 572)`() {
        val id = "n5-hello"
        val r = Sim().act("open", id)
        r.pass(id)
        r.pass(id, "later")
        assertFalse(r.c.memory[id]!!.kept)
        r.act("retell", id).act("show-ask").act("rating", "both")
        r.act("retell", id).act("rating", "said")
        assertEquals(1, r.c.memory[id]!!.retells)
        r.nextDay().act("map")
        assertEquals(" island review due · N5", journey.daily(r.c, r.day)!!.kicker.removePrefix("1"))
        r.pass(id, "later")
        assertTrue(r.c.memory[id]!!.kept)
        r.act("retell", id).act("rating", "said")
        val m = r.c.memory[id]!!
        assertTrue(m.active && m.responded && m.retells == 2)
        assertEquals("Mastered", journey.evidence(r.s, r.c, book.unit(id)!!))
        assertEquals(1, Shared.atlas.totals(r.s, r.c).toMap()["Mastered"])
        val re = r.reload()
        assertTrue(re.c.memory[id]!!.kept)
        re.pass(id, "later", "1")
        assertTrue(re.c.memory[id]!!.needs)
        assertFalse(re.c.memory[id]!!.kept)
    }

    @Test fun `grammar practice cannot stand in for an island pass or spoken evidence (app_test 588)`() {
        val r = Sim().act("grammar-test", "n5-hello")
        repeat(2) { r.act("answer", "0").act("advance") }
        assertEquals("Grammar check complete", r.results().title)
        assertNotNull(r.c.memory["n5-hello"]!!.grammarDate)
        assertTrue(r.c.passed.isEmpty())
        r.act("retell", "n5-hello").act("model").act("rating", "both")
        assertNull(r.c.memory["n5-hello"]!!.retells)
    }

    @Test fun `a missed unit check schedules the island and its example line for today`() {
        val r = Sim().act("open", "n4-rail").act("unit", "n4-rail").act("answer", "2").act("advance")
        r.act("audio", "question").act("answer", "0").act("advance")
        val m = r.c.memory["n4-rail"]!!
        assertEquals(r.day, m.due); assertTrue(m.needs); assertNull(m.date)
        val example = book.lines(book.unit("n4-rail")!!)[book.unit("n4-rail")!!.focusIndex]
        assertEquals(r.day, r.s.progress.records[example.id]!!.nextReview)
        val d = journey.daily(r.c, r.day)!!
        assertEquals("open", d.action.name)
        assertEquals("Go back to the example, then try again.", d.text)
    }

    @Test fun `results copy follows the web for each check type`() {
        val start = Sim().act("start", "N2")
        repeat(3) { start.act("audio", "question").act("answer", "0").act("advance") }
        assertEquals("Try N2", start.results().title)
        assertEquals(listOf("Start N2"), start.results().actions.map { it.label })
        val low = Sim().act("final", "N5")
        repeat(6) { low.act("audio", "question").act("answer", "1").act("advance") }
        assertEquals("Keep practising N5", low.results().title)
        assertEquals(listOf("Revisit N5", "Retry checkpoint"), low.results().actions.map { it.label })
        assertEquals(0, low.c.scores["N5"]!!.correct)
        // Starting a check twice discards the unfinished one; leaving a finished one clears it.
        low.act("map")
        assertNull(low.c.quiz)
    }

    @Test fun `every saved course change survives the web normaliser unchanged`() {
        val r = Sim().act("open", "n5-hello").act("follow").act("part", "3").act("speak").act("grammar-known", "n5-hello")
        r.act("park", "n5-hello-5").act("kanji").act("kana").act("row", "2").act("kana-known")
        r.pass("n5-hello"); r.act("retell", "n5-hello").act("rating", "help")
        r.act("unit", "n4-rail").act("answer", "1") // unfinished quiz with feedback showing
        r.act("skip", "n3-rail")
        r.act("grammar-test", "n2-rail")
        r.s = journey.handle(r.s, "context", "n2-rail", r.day)!!.state
        val back = roundTrip(r.s)
        assertEquals(r.s.course, back.course)
        assertEquals(r.s.course, roundTrip(back).course)
        // A fresh quiz has no answers: the web's `feedback:false` is not kept by either normaliser.
        assertFalse("feedback" in r.s.course["quiz"]!!.jsonObject)
        val c = journey.course(back)
        assertEquals(r.c, c)
        assertEquals(WebNormaliser.defaultCourse(), Course().toJson())
    }

    @Test fun `the island player's bookmark opens the same lesson group`() {
        val u = book.unit("n4-rail")!!
        val route = RoutePlanner(Shared.catalog).path(WalkSettings.NEW_INSTALL, RouteInputs(), null)
        val line = book.lines(u)[7]
        val s = WalkActions.point(UserState(), route, line.id, done = false)
        val c = journey.course(s)
        assertEquals("lesson", c.view); assertEquals(u.id, c.unit); assertEquals(line.id, c.line)
        assertEquals(book.partAt(u, 7), c.part)
        assertEquals(line.id, journey.firstFor(s, c, u.id, book.lines(u)))
        val next = Sim(s).act("follow")
        assertEquals(c.part + 1, next.c.part)
        assertNull(next.c.line)
    }

    @Test fun `suggest ranks shared grammar and kanji at the level, skipping set-aside islands`() {
        val atlas = Shared.atlas
        val target = book.unit("n5-plus-correct")!!
        val text = book.lines(target).take(3).joinToString(" ") { it.ttsText } + " " + target.grammar
        val picks = atlas.suggest(UserState(), "N5", text, "Reading", "2026-12-20")
        assertEquals(3, picks.size)
        assertTrue(picks.all { it.level == "N5" })
        assertEquals(target.id, picks.first().id)
        val skipped = Sim().act("skip", target.id).s
        assertFalse(atlas.suggest(skipped, "N5", text, "Reading", "2026-12-20").any { it.id == target.id })
        // Nothing shared: unpassed islands in book order.
        assertEquals(book.group("N4").take(3), atlas.suggest(UserState(), "N4", "", null, "2026-12-20"))
    }

    @Test fun `reading guide and fold follow atlas js`() {
        assertEquals("くる・こない", ReadingGuide.apply("来る・来ない"))
        assertEquals("じしょけい + ない", ReadingGuide.apply("辞書形 + ない"))
        assertEquals("未知", ReadingGuide.apply("未知"))
        assertEquals("きっぷ", CourseAtlas.fold("キップ"))
        assertEquals("はです", CourseAtlas.fold("は〜です ・"))
    }

    private object Shared {
        val catalog = TestData.catalog
        val journey: Journey by lazy {
            val bookJson = TestData.json("book").jsonObject
            Journey(CourseBook.from(catalog, bookJson["exams"]!!.jsonObject, bookJson["syllabary"]!!.jsonArray))
        }
        val atlas: CourseAtlas by lazy { CourseAtlas(journey) }
    }
}
