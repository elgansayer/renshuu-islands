package com.elgansayer.renshuuislands.core.session

import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.backup.WebNormaliser
import com.elgansayer.renshuuislands.core.content.Sentence
import com.elgansayer.renshuuislands.core.content.parseObject
import com.elgansayer.renshuuislands.core.progress.DayActivity
import com.elgansayer.renshuuislands.core.progress.Progress
import com.elgansayer.renshuuislands.core.progress.ProgressState
import com.elgansayer.renshuuislands.core.support.Ids
import com.elgansayer.renshuuislands.core.support.TestData
import com.elgansayer.renshuuislands.core.walk.Clip
import com.elgansayer.renshuuislands.core.walk.Lang
import com.elgansayer.renshuuislands.core.walk.Phase
import com.elgansayer.renshuuislands.core.walk.WalkMode
import com.elgansayer.renshuuislands.core.walk.WalkSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Speaking breaks, recall timing, question pairs and rounds, and practice time (native additions). */
class ShortsReviewRulesTest {
    private val day = "2026-12-20"
    private val line = listOf(Clip("こんにちは。", Lang.JA, 2000, "Listen", Phase.MODEL))
    private fun roundTrip(s: UserState): UserState = WebNormaliser.normalise(WebNormaliser.toWebJson(s, null), Ids.ids).state

    @Test fun `speaking break follows every Nth line and is off by default`() {
        val off = WalkSettings.NEW_INSTALL
        assertEquals(0, off.talkEvery)
        assertEquals(line, WalkActions.withTalkBreak(line, 4, off))

        val walk = off.copy(talkEvery = 5, talkSeconds = 30)
        assertEquals(line, WalkActions.withTalkBreak(line, 3, walk))
        val clips = WalkActions.withTalkBreak(line, 4, walk)
        assertEquals(3, clips.size)
        val (prompt, back) = clips.drop(1)
        assertEquals(listOf(Phase.TALK, Phase.TALK), listOf(prompt.phase, back.phase))
        assertEquals(Lang.EN, prompt.lang)
        assertEquals(30_000, prompt.gapMs)
        assertTrue(prompt.text.contains("half a minute"))
        assertEquals(WalkActions.TALK_END, back.text)
        assertTrue(back.gapMs >= 1000)
        assertTrue(WalkActions.talkPrompt(120).contains("2 minutes"))
        // English-only listening heard no Japanese, so it gets no break.
        assertEquals(line, WalkActions.withTalkBreak(line, 4, walk.copy(mode = WalkMode.LISTEN, englishOnly = true)))
        assertEquals(emptyList<Clip>(), WalkActions.withTalkBreak(emptyList(), 4, walk))
    }

    @Test fun `speaking break settings are cleaned and round-trip`() {
        val bad = WalkSettings.clean(parseObject("""{"talkEvery":7,"talkSeconds":45}"""), { true })
        assertEquals(0, bad.talkEvery)
        assertEquals(60, bad.talkSeconds)
        val good = WalkSettings.clean(parseObject("""{"talkEvery":10,"talkSeconds":120}"""), { true })
        assertEquals(10, good.talkEvery)
        assertEquals(120, good.talkSeconds)
        val s = roundTrip(UserState(walk = WalkSettings.NEW_INSTALL.copy(talkEvery = 20, talkSeconds = 30)))
        assertEquals(20, s.walk.talkEvery)
        assertEquals(30, s.walk.talkSeconds)
    }

    @Test fun `quick unaided answers on two days make a line automatic and a miss resets it`() {
        val id = TestData.catalog.allSentences.first().id
        var p = ProgressState()
        p = Progress.recordRecallTime(p, id, missed = false, easy = true, hinted = false, elapsedMs = 2400, day = day)
        assertEquals(2400L, p.record(id).recallMs)
        assertEquals(listOf(day), p.record(id).quickDays)
        assertFalse(Progress.automatic(p.record(id)))
        // A slow answer or a hinted one is not "at once".
        p = Progress.recordRecallTime(p, id, false, true, false, 5000, "2026-12-21")
        assertEquals(listOf(day), p.record(id).quickDays)
        assertEquals(5000L, p.record(id).recallMs)
        p = Progress.recordRecallTime(p, id, false, true, true, 1000, "2026-12-21")
        assertEquals(listOf(day), p.record(id).quickDays)
        p = Progress.recordRecallTime(p, id, false, true, false, 1500, "2026-12-22")
        assertTrue(Progress.automatic(p.record(id)))
        // The same day twice still counts once.
        assertEquals(2, Progress.recordRecallTime(p, id, false, true, false, 1500, "2026-12-22").record(id).quickDays.size)
        p = Progress.recordRecallTime(p, id, missed = true, easy = false, hinted = false, elapsedMs = null, day = "2026-12-23")
        assertEquals(emptyList<String>(), p.record(id).quickDays)
        assertFalse(Progress.automatic(p.record(id)))
        assertEquals("You said it at once.", RecallRounds.timeNote(Progress.QUICK_MS))
        assertTrue(RecallRounds.timeNote(Progress.QUICK_MS + 1).startsWith("Aim to say it within 3 seconds"))
        assertEquals("2.4 s", RecallRounds.seconds(2400))
        assertEquals("12 s", RecallRounds.seconds(12_400))
    }

    @Test fun `graded recall stores the answer time and it round-trips`() {
        val id = TestData.catalog.allSentences.first().id
        val s = Study.gradeRecall(UserState(), id, Study.Grade.EASY, hinted = false, day = day, elapsedMs = 2000)
        assertEquals(2000L, s.progress.records[id]!!.recallMs)
        assertEquals(listOf(day), s.progress.records[id]!!.quickDays)
        val back = roundTrip(s)
        assertEquals(s.progress.records[id], back.progress.records[id])
        // No timer, no time.
        assertNull(Study.gradeRecall(UserState(), id, Study.Grade.EASY, false, day).progress.records[id])
    }

    @Test fun `practice time adds up, is capped, survives a backup and shows in the overview`() {
        var s = WalkActions.addStudyTime(UserState(), day, 90.0)
        s = WalkActions.addStudyTime(s, day, 45.0)
        assertEquals(135.0, s.activity[day]!!.seconds, 0.0)
        assertEquals(s, WalkActions.addStudyTime(s, day, -5.0))
        assertEquals(s, WalkActions.addStudyTime(s, "not-a-day", 5.0))
        assertEquals(DayActivity.MAX_SECONDS, WalkActions.addStudyTime(s, day, 1e9).activity[day]!!.seconds, 0.0)
        assertEquals(135.0, roundTrip(s).activity[day]!!.seconds, 0.0)
        val o = Progress.overview(s.progress, s.activity, Ids.ids.coreSentenceIds, day, 10)
        assertEquals(2, o.minutesToday)
        assertEquals(1, o.activeDays)
    }

    @Test fun `minutes goal setting accepts the offered values only`() {
        fun goal(v: String) = WebNormaliser.normalise(parseObject("""{"version":1,"customIslands":[],"customSentences":[],"settings":{"minutesGoal":"$v"}}"""), Ids.ids).state.settingString("minutesGoal")
        assertEquals("15", goal("15"))
        assertEquals("0", goal("7"))
    }

    private fun sentence(id: String, english: String, tts: String, island: String = "i") =
        Sentence(id, island, "N5", tts, english, emptyList(), null, emptyList(), null, null)

    @Test fun `question lines pair with the answer that follows them`() {
        val lines = listOf(
            sentence("1", "Where do you live?", "どこに住んでいますか？"),
            sentence("2", "I live in Osaka.", "大阪に住んでいます。"),
            sentence("3", "Hello.", "こんにちは。"),
            sentence("4", "Do you like cats?", "猫が好きですか？"),
            sentence("5", "What about dogs?", "犬は？"),
            sentence("6", "Yes, I do.", "はい、好きです。"),
            sentence("7", "Why?", "なぜ？"),
            sentence("8", "Because.", "だから。", island = "other"),
        )
        assertTrue(RecallRounds.isQuestion(sentence("x", "Tell me", "教えて?")))
        assertEquals(listOf("1" to "2", "5" to "6"), RecallRounds.pairs(lines).map { it.question.id to it.answer.id })
    }

    @Test fun `rounds repeat only the lines whose last answer was not clean`() {
        assertTrue(RecallRounds.clean(Study.Grade.EASY, hinted = false))
        assertFalse(RecallRounds.clean(Study.Grade.EASY, hinted = true))
        assertFalse(RecallRounds.clean(Study.Grade.HARD, hinted = false))
        val r = listOf(
            RecallRounds.Result("a", false), RecallRounds.Result("b", true), RecallRounds.Result("c", false),
            RecallRounds.Result("a", true), RecallRounds.Result("c", false), RecallRounds.Result("d", false),
        )
        assertEquals(listOf("c", "d"), RecallRounds.nextRound(r))
        assertEquals(emptyList<String>(), RecallRounds.nextRound(listOf(RecallRounds.Result("a", true))))
    }
}
