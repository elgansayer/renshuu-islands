package com.elgansayer.renshuuislands.core.words

import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.backup.WebNormaliser
import com.elgansayer.renshuuislands.core.support.Ids
import com.elgansayer.renshuuislands.core.words.WordsFixture.vocab
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Native: word-drill misses and the memory-hook suggestions for words that keep slipping. */
class StickyWordsTest {
    private val today = "2026-12-20"
    private val empty = JsonObject(emptyMap())

    private fun miss(dict: JsonObject, id: String, times: Int): JsonObject =
        (1..times).fold(dict) { d, _ -> WordBank.answer(d, id, Skill.MEANING, right = false, today = today) }

    @Test fun `wrong answers are counted and right ones keep the count`() {
        val id = vocab.entries.first().id
        var d = miss(empty, id, 2)
        assertEquals(2, WordBank.from(d).misses(id))
        assertFalse(WordBank.from(d).sticky(id))
        d = WordBank.answer(d, id, Skill.MEANING, right = true, today = today)
        assertEquals(2, WordBank.from(d).misses(id))
        d = miss(d, id, 1)
        assertTrue(WordBank.from(d).sticky(id))
        assertEquals(JsonPrimitive(3), (d[id] as JsonObject)["misses"])
    }

    @Test fun `sticky words are suggested most missed first, without hooks or parked words`() {
        val (a, b, c, e) = vocab.entries.distinctBy { it.k }.take(4)
        var d = miss(empty, a.id, 3)
        d = miss(d, b.id, 5)
        d = miss(d, c.id, 4)
        d = WordBank.togglePark(d, c.id)
        d = miss(d, e.id, 2)
        val bank = WordBank.from(d)
        assertEquals(listOf(b.id, a.id), vocab.sticky(bank, emptyMap()).map { it.id })
        assertEquals(listOf(a.id), vocab.sticky(bank, mapOf(b.k to "A hook")).map { it.id })
        assertEquals(listOf(b.id, a.id), vocab.sticky(bank, mapOf(b.k to "  ")).map { it.id })
        assertEquals(1, vocab.sticky(bank, emptyMap(), limit = 1).size)
    }

    @Test fun `misses survive a backup and bad counts are dropped`() {
        val id = vocab.entries.first().id
        val d = miss(empty, id, 3)
        val back = WebNormaliser.normalise(WebNormaliser.toWebJson(UserState(dictionary = d), null), Ids.ids).state
        assertEquals(3, WordBank.from(back.dictionary).misses(id))

        fun imported(v: String) = WebNormaliser.normalise(
            com.elgansayer.renshuuislands.core.content.parseObject("""{"version":1,"customIslands":[],"customSentences":[],"dictionary":{"$id":{"parked":true,"misses":$v}}}"""), Ids.ids,
        ).state.dictionary[id] as JsonObject
        assertEquals(JsonPrimitive(7), imported("7")["misses"])
        for (bad in listOf("0", "-2", "1.5", "\"4\"")) assertEquals(bad, null, imported(bad)["misses"])
    }
}
