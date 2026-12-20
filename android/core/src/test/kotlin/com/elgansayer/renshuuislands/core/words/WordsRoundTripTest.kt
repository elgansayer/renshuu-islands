package com.elgansayer.renshuuislands.core.words

import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.backup.WebNormaliser
import com.elgansayer.renshuuislands.core.support.Ids
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Test

/** Everything the word and kanji screens write must survive the backup normaliser unchanged. */
class WordsRoundTripTest {
    private fun roundTrip(s: UserState): UserState = WebNormaliser.normalise(WebNormaliser.toWebJson(s, null), Ids.ids).state

    @Test
    fun `word schedules and set-aside words survive a backup round trip`() {
        val vocab = WordsFixture.vocab
        val (a, b, c) = vocab.entries.take(3)
        var dict = JsonObject(emptyMap())
        dict = WordBank.answer(dict, a.id, Skill.MEANING, true, "2026-12-19")
        dict = WordBank.answer(dict, a.id, Skill.MEANING, true, "2026-12-20")
        dict = WordBank.answer(dict, a.id, Skill.LISTENING, false, "2026-12-20")
        dict = WordBank.answer(dict, b.id, Skill.READING, true, "2026-12-20")
        dict = WordBank.togglePark(dict, b.id)
        dict = WordBank.togglePark(dict, c.id)
        dict = WordBank.togglePark(dict, c.id) // brought back: no empty row is left
        val s = UserState(dictionary = dict)
        val back = roundTrip(s)
        assertEquals(dict, back.dictionary)
        assertEquals(setOf(a.id, b.id), back.dictionary.keys)
        assertEquals(2, WordBank.from(back.dictionary).review(a.id, Skill.MEANING)!!.step)
        assertEquals(roundTrip(back).dictionary, back.dictionary)
    }

    @Test
    fun `kanji records, the active set, writing mode and furigana survive a backup round trip`() {
        val journey = WordsFixture.journey
        val today = "2026-12-20"
        var m = journey.start(KanjiPage(), KanjiBank(), today, JsonObject(emptyMap()))
        m = journey.markKnown(m.page, m.bank, today)
        m = journey.advance(m.page, m.bank)
        val rain = journey.choose(m.page, m.bank, "雨")
        m = journey.reset(rain.page, rain.bank, today)
        var bank = m.bank.grade("山", correct = true, manual = false, today = "2026-12-18")
            .grade("山", correct = true, manual = false, today = today)
            .copy(mode = KanjiBank.KANA, ruby = false)
        assertEquals(1, bank.session!!.at)
        val s = UserState(kanji = bank.toJson())
        val back = roundTrip(s)
        assertEquals(bank.toJson(), back.kanji)
        assertEquals(bank, KanjiBank.from(back.kanji))
        assertEquals(KanjiBank().toJson(), WebNormaliser.defaultKanji())

        // Finishing the set clears it; the normaliser keeps that too.
        bank = bank.copy(session = null)
        assertEquals(bank.toJson(), roundTrip(UserState(kanji = bank.toJson())).kanji)
    }

    @Test
    fun `invented characters and forged counters are dropped before the screens read them`() {
        val good = KanjiBank().grade("私", true, false, "2026-12-20")
        val forged = buildJsonObject {
            good.toJson().forEach { (k, v) -> if (k != "records") put(k, v) }
            put("records", buildJsonObject {
                good.toJson()["records"]!!.let { it as JsonObject }.forEach { (k, v) -> put(k, v) }
                put("<bad>", buildJsonObject { put("manual", true); put("step", 5) })
                put("水", buildJsonObject { put("step", 200); put("due", "<bad>") })
            })
            put("session", buildJsonObject { put("keys", JsonArray(listOf(JsonPrimitive("私"), JsonPrimitive("水")))); put("at", 1) })
        }
        val back = KanjiBank.from(roundTrip(UserState(kanji = forged)).kanji)
        assertEquals(good.records["私"], back.records["私"])
        assertEquals(KanjiRecord(0, false, null, null), back.records["水"])
        assertEquals(null, back.records["<bad>"])
        assertEquals(KanjiSession(listOf("私", "水"), 1), back.session)
    }
}
