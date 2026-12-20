package com.elgansayer.shimasanpo.core.interop

import com.elgansayer.shimasanpo.core.backup.BackupException
import com.elgansayer.shimasanpo.core.backup.WebNormaliser
import com.elgansayer.shimasanpo.core.builder.IslandBuilder
import com.elgansayer.shimasanpo.core.content.Island
import com.elgansayer.shimasanpo.core.content.Sentence
import com.elgansayer.shimasanpo.core.support.Ids
import com.elgansayer.shimasanpo.core.support.TestData
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

class IslandPackTest {
    private val examples = File(System.getProperty("ri.specDir") ?: "../../spec", "island-pack/examples")
    private fun example(name: String) = File(examples, name).readText()
    private val ids = Ids.ids
    private fun JsonObject.s(key: String) = this[key]!!.jsonPrimitive.content
    private fun rejects(text: String, message: String) {
        try { IslandPack.parse(text); fail("accepted: $text") } catch (e: BackupException) { assertTrue(e.message, e.message!!.contains(message)) }
    }

    @Test fun `each example pack gives exactly its Anki conformance file`() {
        for (name in listOf("kanapanel", "renshuu-islands")) {
            assertEquals(name, example("$name.anki.txt"), IslandPack.anki(IslandPack.parse(example("$name.json"))))
        }
    }

    @Test fun `files that are not usable version 1 Japanese packs are refused whole`() {
        val ok = example("kanapanel.json")
        IslandPack.parse("\uFEFF" + ok)
        rejects("{}", IslandPack.NOT_PACK)
        rejects("not json", IslandPack.NOT_PACK)
        rejects(ok.replace("\"version\": 1", "\"version\": 2"), IslandPack.NEWER)
        rejects(ok.replace("\"language\": \"ja\"", "\"language\": \"ko\""), IslandPack.NOT_JAPANESE)
        rejects(ok.replace("\"id\": \"kaze-to-ki\"", "\"id\": \"hoshi-no-machi\""), "island 2 id")
        rejects(ok.replace("\"translation\": { \"en\": \"star\" }", "\"translation\": {}"), "island 1 item 2 translation")
        rejects(ok.replace("\"kind\": \"word\"", "\"kind\": \"phrase\""), "island 1 item 2 kind")
        rejects(ok.replace("\"id\": \"kanapanel\"", "\"id\": \"Kana Panel\""), "(app)")
    }

    @Test fun `KanaPanel lines become personal islands that keep their origin, and re-import updates in place`() {
        val pack = IslandPack.parse(example("kanapanel.json"))
        val r = IslandPack.merge(pack, emptyList(), emptyList(), ids)
        assertEquals(listOf("kanapanel-hoshi-no-machi", "kanapanel-kaze-to-ki"), r.customIslands.map { it.s("id") })
        assertEquals(listOf("ほしの まち", "Wind & Trees"), r.customIslands.map { it.s("name") })
        assertEquals(2 to 0, r.added to r.updated)
        assertEquals(3, r.lines)
        // 「」 brackets are not plain kana for this app's tiles; the line is skipped and reported, not fatal.
        assertEquals(1, r.skipped.size)
        assertTrue(r.skipped[0], r.skipped[0].contains("is not written in plain kana"))
        val wait = r.customSentences.first()
        assertEquals("kanapanel-hoshi-no-machi-sentence_1a2b3c4d5e6f7a8b", wait.s("id"))
        assertEquals("Please wait!", wait.s("english"))
        assertEquals("待ってください！", wait.s("ttsText"))
        assertEquals(listOf("まって", "ください"), wait["tokens"]!!.jsonArray.map { it.jsonObject.s("kana") })
        assertEquals(buildJsonObject { put("app", "kanapanel"); put("id", "sentence_1a2b3c4d5e6f7a8b") }, wait["origin"])
        assertEquals("第1話", wait["context"]!!.jsonObject.s("section"))
        val word = r.customSentences[1]
        assertEquals("star", word["tokens"]!!.jsonArray.single().jsonObject.s("meaning"))
        // The note with angle brackets is not shown; the island gets the builder's default note instead.
        assertEquals(IslandBuilder.NOTE, r.customSentences[2].s("patternNote"))
        assertEquals("N4", r.customSentences[2].s("level"))

        val again = IslandPack.merge(pack, r.customIslands, r.customSentences, ids)
        assertEquals(0 to 2, again.added to again.updated)
        assertEquals(r.customIslands, again.customIslands)
        assertEquals(r.customSentences, again.customSentences)
    }

    @Test fun `an import never removes the learner's own lines from a matching island`() {
        val pack = IslandPack.parse(example("kanapanel.json"))
        val first = IslandPack.merge(pack, emptyList(), emptyList(), ids)
        val mine = buildJsonObject {
            put("id", "sentence-mine"); put("islandId", "kanapanel-kaze-to-ki"); put("english", "I walk."); put("ttsText", "あるきます。")
            put("tokens", JsonArray(listOf(buildJsonObject { put("kana", "あるきます"); put("romaji", "arukimasu"); put("pos", "word"); put("meaning", "walk"); put("tts", "あるきます") })))
            put("blankIndex", 0); put("distractors", JsonArray(listOf(JsonPrimitive("わかります")))); put("patternNote", ""); put("level", "N5")
        }
        val again = IslandPack.merge(pack, first.customIslands, first.customSentences + mine, ids)
        assertTrue(again.customSentences.any { it.s("id") == "sentence-mine" })
        assertEquals(first.customSentences.size + 1, again.customSentences.size)
    }

    @Test fun `a personal island survives the trip out and back exactly`() {
        val built = IslandBuilder.create(
            "My commute", "N5", "I take the train. | でんしゃ に のります。\nI get off at Ueno. | うえの で おります。 | で marks the place.",
            emptyList(), emptyList(), "seed",
        )
        val island = Island.from(built.island, custom = true)
        val pack = IslandPack.fromIslands(listOf(island to built.sentences.map { Sentence.from(it, custom = true) }), "2026-12-20T12:00:00Z")
        val text = IslandPack.encode(pack)
        assertFalse(text.startsWith("\uFEFF"))
        val back = IslandPack.merge(IslandPack.parse(text), emptyList(), emptyList(), ids)
        assertEquals(listOf(built.island["id"]), back.customIslands.map { it["id"] })
        assertEquals(built.sentences, back.customSentences)
        val again = IslandPack.merge(IslandPack.parse(text), listOf(built.island), built.sentences, ids)
        assertEquals(0 to 1, again.added to again.updated)
        assertEquals(built.sentences, again.customSentences)
    }

    @Test fun `a course island exports with its glosses and comes back as a renamed personal copy`() {
        val unit = TestData.catalog.courseIslands.first()
        val lines = TestData.catalog.builtinLines(unit.id)
        val pack = IslandPack.fromIslands(listOf(unit to lines), null)
        val first = pack["islands"]!!.jsonArray.single().jsonObject["items"]!!.jsonArray.first().jsonObject
        assertEquals(lines.first().id, first.s("id"))
        assertTrue(first["tokens"]!!.jsonArray.all { it.jsonObject.containsKey("gloss") })
        assertTrue(IslandPack.anki(pack).contains("\nrenshuu-islands:${lines.first().id}\t${IslandPack.APP_NAME}::${unit.name}\trenshuu-islands::${unit.id} ${unit.level}\t"))
        val copy = IslandPack.merge(IslandPack.parse(IslandPack.encode(pack)), emptyList(), emptyList(), ids)
        assertEquals("my-${unit.id}", copy.customIslands.single().s("id"))
        assertTrue(copy.customSentences.none { it.s("id") in ids.builtinSentenceIds })
        // A copy remembers the course line it came from, so Anki keeps one note per line.
        assertEquals(lines.first().id, copy.customSentences.first()["origin"]!!.jsonObject.s("id"))
    }

    @Test fun `a KanaPanel line exported again from here keeps the same Anki note`() {
        val r = IslandPack.merge(IslandPack.parse(example("kanapanel.json")), emptyList(), emptyList(), ids)
        val islands = r.customIslands.map { Island.from(it, custom = true) }
        val sentences = r.customSentences.map { Sentence.from(it, custom = true) }
        val pack = IslandPack.fromIslands(islands.map { u -> u to sentences.filter { it.islandId == u.id } }, null)
        val kanaPanelGuids = example("kanapanel.anki.txt").lines().drop(7).filter(String::isNotEmpty).map { it.substringBefore('\t') }.toSet()
        val ourGuids = IslandPack.anki(pack).lines().drop(7).filter(String::isNotEmpty).map { it.substringBefore('\t') }
        assertEquals(3, ourGuids.size)
        assertTrue(ourGuids.toString(), kanaPanelGuids.containsAll(ourGuids))
    }

    @Test fun `backups keep a line's origin and context`() {
        val r = IslandPack.merge(IslandPack.parse(example("kanapanel.json")), emptyList(), emptyList(), ids)
        val raw = buildJsonObject {
            put("version", 1); put("customIslands", JsonArray(r.customIslands)); put("customSentences", JsonArray(r.customSentences))
        }
        val state = WebNormaliser.normalise(raw, ids).state
        assertEquals(r.customSentences.map { it["origin"] }, state.customSentences.map { it["origin"] })
        assertEquals(r.customSentences.map { it["context"] }, state.customSentences.map { it["context"] })
    }

    @Test fun `the same GUID is written once`() {
        val pack = IslandPack.parse(example("renshuu-islands.json"))
        val twice = JsonObject(pack + ("islands" to JsonArray(pack["islands"]!!.jsonArray + pack["islands"]!!.jsonArray.map {
            JsonObject(it.jsonObject + ("id" to JsonPrimitive("copy")))
        })))
        assertEquals(IslandPack.anki(pack), IslandPack.anki(twice))
    }
}
