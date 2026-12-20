package com.elgansayer.shimasanpo.core.ai

import com.elgansayer.shimasanpo.core.backup.UserState
import com.elgansayer.shimasanpo.core.backup.WebNormaliser
import com.elgansayer.shimasanpo.core.content.Sentence
import com.elgansayer.shimasanpo.core.content.Token
import com.elgansayer.shimasanpo.core.support.Ids
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * What the Coach and Lab save must survive the backup normaliser unchanged (so it stays readable
 * by the website): app.js 656 `addGenerated`, 657 `addManual`, 783-784 mnemonics.
 */
class AiIslandsTest {
    private fun roundTrip(s: UserState): UserState = WebNormaliser.normalise(WebNormaliser.toWebJson(s, null), Ids.ids).state

    private fun JsonObject.s(key: String) = (this[key] as JsonPrimitive).content

    @Test fun generatedIslandSurvivesTheNormaliserUnchanged() {
        val island = AiResults.island(AiFixtures.island())
        val added = AiIslands.addGenerated(UserState(), island, "abc123-wxyz")
        val s = added.state
        assertEquals("custom-abc123-wxyz", added.islandId)
        assertEquals(2, added.count)
        assertEquals(added.islandId, s.activeIslandId)
        assertEquals("all", s.settingString("levelFilter"))
        assertEquals("learning", s.settingString("deckFocus"))
        assertEquals(1.0, s.settingNumber("listeningStage"), 0.0)
        val i = s.customIslands.single()
        assertEquals("A weekend away", i.s("name")); assertEquals("N4", i.s("level")); assertEquals("personal", i.s("track"))
        assertEquals(listOf("custom-abc123-wxyz-0", "custom-abc123-wxyz-1"), s.customSentences.map { it.s("id") })
        val back = roundTrip(s)
        assertEquals(s.customIslands, back.customIslands)
        assertEquals(s.customSentences, back.customSentences)
        assertEquals(s.activeIslandId, back.activeIslandId)
        assertEquals(s.settings, back.settings)
        assertEquals(back.customSentences, roundTrip(back).customSentences)
        // The website's reader sees the same lines.
        assertEquals("I will go to Tokyo.", Sentence.from(back.customSentences[0], custom = true).english)
        assertEquals(AiIslands.readyMessage(2), "Your island is ready. 2 new sentences to make yours.")
    }

    @Test fun aReportedIslandCarriesItsLinesAndIsRemovedWithThem() {
        val island = AiResults.island(AiFixtures.island())
        val kept = AiIslands.addGenerated(UserState(), island, "keep")
        val added = AiIslands.addGenerated(kept.state, island, "drop")
        val text = AiIslands.reportText(added.state, added.islandId)!!
        assertEquals(island.name, text.lines().first())
        assertEquals(island.sentences.size + 1, text.lines().size)
        assertTrue(text.contains(island.sentences.first().english))
        val removed = AiIslands.removeIsland(added.state, added.islandId)
        assertEquals(listOf(kept.islandId), removed.customIslands.map { it.s("id") })
        assertTrue(removed.customSentences.all { it.s("islandId") == kept.islandId })
        assertEquals(kept.count, removed.customSentences.size)
        assertEquals(null, AiIslands.reportText(removed, added.islandId))
    }

    @Test fun islandKanaOutsideTheAppAlphabetBecomesTheDefault() {
        val tilde = AiIslands.addGenerated(UserState(), AiResults.island(AiFixtures.island(AiFixtures.islandJson(islandKana = "しま〜"))), "a")
        assertEquals("わたしの しま", tilde.state.customIslands.single().s("kana"))
        val wide = AiIslands.addGenerated(UserState(), AiResults.island(AiFixtures.island(AiFixtures.islandJson(islandKana = "なつ\u3000の しま"))), "b")
        assertEquals("なつ の しま", wide.state.customIslands.single().s("kana"))
        assertEquals(wide.state.customIslands, roundTrip(wide.state).customIslands)
    }

    @Test fun aSentenceTheNormaliserWouldRejectIsNotSaved() {
        // The AI may return 「」 in token kana; the backup reader refuses it, so nothing is saved.
        val bad = AiResults.island(AiFixtures.island(AiFixtures.islandJson(firstTokenKana = "「わたし」")))
        val e = assertThrows(AiFailure::class.java) { AiIslands.addGenerated(UserState(), bad, "c") }
        assertEquals("The generated content could not be used. Please try again.", e.message)
    }

    @Test fun idsNeverCollideAndLimitsAreKept() {
        val island = AiResults.island(AiFixtures.island())
        val first = AiIslands.addGenerated(UserState(), island, "same").state
        val second = AiIslands.addGenerated(first, island, "same")
        // custom-same-1 is already the first island's second line, so the next free base is -2.
        assertEquals("custom-same-2", second.islandId)
        val all = (second.state.customIslands + second.state.customSentences).map { it.s("id") }
        assertEquals(all.size, all.toSet().size)
        assertEquals(roundTrip(second.state).customSentences, second.state.customSentences)
        val full = UserState(customIslands = List(300) { buildJsonObject { put("id", "custom-$it") } })
        assertEquals("You have reached the limit of 300 personal islands.", assertThrows(AiFailure::class.java) { AiIslands.addGenerated(full, island, "x") }.message)
    }

    @Test fun idSeedIsWebShaped() {
        val seed = AiIslands.idSeed(1_765_188_000_000, kotlin.random.Random(1))
        assertTrue(Regex("^[0-9a-z]+-[0-9a-z]{4}$").matches(seed))
        assertTrue(seed.startsWith(java.lang.Long.toString(1_765_188_000_000, 36)))
    }

    @Test fun coachAddPortsAddManual() {
        val s = UserState(activeIslandId = "routine")
        val r = AiIslands.addManual(s, "I work from home.", "いえ で はたらいて います。", note = "で marks where.", tts = "家で働いています。", activeIslandLevel = "N4", idSeed = "k1-ab")
        val line = r.state.customSentences.single()
        assertEquals("sentence-k1-ab", line.s("id"))
        assertEquals("routine", line.s("islandId"))
        assertEquals("N4", line.s("level"))
        assertEquals("家で働いています。", line.s("ttsText"))
        assertEquals(1, (line["blankIndex"] as JsonPrimitive).content.toInt()) // first particle で
        assertEquals(listOf("は", "を", "に"), line["distractors"]!!.jsonArray.map { it.jsonPrimitive.content })
        assertEquals("で marks where.", line.s("patternNote"))
        val tokens = line["tokens"]!!.jsonArray.map { it as JsonObject }
        assertEquals(listOf("いえ", "で", "はたらいて", "います"), tokens.map { it.s("kana") })
        assertEquals("Your phrase", tokens[0].s("meaning"))
        val back = roundTrip(r.state)
        assertEquals(r.state.customSentences, back.customSentences)
    }

    @Test fun coachAddWithoutParticleBlanksTheLastWordAndSpeaksWaAndO() {
        val r = AiIslands.addManual(UserState(), "Thanks.", "ありがとう", activeIslandLevel = "Mixed", idSeed = "x")
        val line = r.state.customSentences.single()
        assertEquals(0, (line["blankIndex"] as JsonPrimitive).content.toInt())
        assertEquals("N5", line.s("level"))
        assertEquals("ありがとう。", line.s("ttsText"))
        assertEquals("Thanks.", (line["tokens"]!!.jsonArray[0] as JsonObject).s("meaning"))
        assertEquals(listOf("わかります", "ちがいます", "おねがいします"), line["distractors"]!!.jsonArray.map { it.jsonPrimitive.content })
        val wa = AiIslands.addManual(UserState(), "This is it.", "これ は それ\u3000です", roman = "kore wa sore desu", activeIslandLevel = "N5", idSeed = "y")
        val tk = wa.state.customSentences.single()["tokens"]!!.jsonArray.map { it as JsonObject }
        assertEquals("わ", tk[1].s("tts"))
        assertEquals(listOf("kore", "wa", "sore", "desu"), tk.map { it.s("romaji") })
        assertEquals(wa.state.customSentences, roundTrip(wa.state).customSentences)
    }

    @Test fun coachAddToSavedCreatesMyWordsAndFavourites() {
        val r = AiIslands.addManual(UserState(activeIslandId = "saved"), "Good morning.", "おはよう", activeIslandLevel = null, idSeed = "z")
        assertEquals("my-words", r.islandId)
        assertEquals("My own words", r.state.customIslands.single().s("name"))
        assertEquals(listOf("sentence-z"), r.state.favorites)
        val back = roundTrip(r.state)
        assertEquals(r.state.customIslands, back.customIslands)
        assertEquals(r.state.favorites, back.favorites)
        // A second add reuses the island.
        val again = AiIslands.addManual(r.state, "Good night.", "おやすみ", activeIslandLevel = null, idSeed = "z2")
        assertEquals(1, again.state.customIslands.size)
    }

    @Test fun coachAddRefusesKanjiAndNonKana() {
        assertEquals("Enter an English meaning and Japanese written only in kana.",
            assertThrows(AiFailure::class.java) { AiIslands.addManual(UserState(), "Tokyo", "東京", activeIslandLevel = "N5", idSeed = "a") }.message)
        assertEquals("Enter an English meaning and Japanese written only in kana.",
            assertThrows(AiFailure::class.java) { AiIslands.addManual(UserState(), " ", "はい", activeIslandLevel = "N5", idSeed = "a") }.message)
        assertEquals("Visible Japanese must use kana only.",
            assertThrows(AiFailure::class.java) { AiIslands.addManual(UserState(), "Yes", "はい", note = "日本", activeIslandLevel = "N5", idSeed = "a") }.message)
    }

    /** app.test.mjs 193-220: an existing mnemonic survives; native saves survive too. */
    @Test fun mnemonicsSurviveTheNormaliser() {
        var s = UserState(mnemonics = mapOf("まいあさ" to "Morning sound hook"))
        s = AiIslands.saveMnemonic(s, "ねこ", "Neko: a cat in a necklace.")
        s = AiIslands.saveMnemonic(s, "いぬ", "x".repeat(5000))
        val back = roundTrip(s)
        assertEquals("Morning sound hook", back.mnemonics["まいあさ"])
        assertEquals("Neko: a cat in a necklace.", back.mnemonics["ねこ"])
        assertEquals(2999, back.mnemonics["いぬ"]!!.length)
        assertEquals(s.mnemonics, back.mnemonics)
    }

    @Test fun mnemonicWithKanjiIsRefusedInsteadOfSilentlyDropped() {
        val e = assertThrows(AiFailure::class.java) { AiIslands.saveMnemonic(UserState(), "ねこ", "猫 cat") }
        assertEquals(AiFailure.Kind.INPUT, e.kind)
        assertThrows(AiFailure::class.java) { AiIslands.saveMnemonic(UserState(), "猫", "cat") }
    }

    @Test fun vocabListsWordsOnceWithDueWordsFirst() {
        fun t(k: String, pos: String) = Token(k, "m-$k", k, k, pos)
        val lines = listOf(
            Sentence("a", "i", "N5", "", "", listOf(t("ねこ", "noun"), t("が", "particle"), t("すき", "adj")), null, emptyList(), null, null),
            Sentence("b", "i", "N5", "", "", listOf(t("いぬ", "noun"), t("ねこ", "noun"), t("。", "punct")), null, emptyList(), null, null),
        )
        val words = AiIslands.vocab(lines, mapOf("いぬ" to "2026-12-01", "すき" to "2027-01-01"), "2026-12-20")
        assertEquals(listOf("いぬ", "ねこ", "すき"), words.map { it.kana })
        assertFalse(words.any { it.pos == "particle" || it.pos == "punct" })
    }
}
