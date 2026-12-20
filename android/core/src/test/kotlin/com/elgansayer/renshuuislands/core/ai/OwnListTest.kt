package com.elgansayer.renshuuislands.core.ai

import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.backup.WebNormaliser
import com.elgansayer.renshuuislands.core.providers.MockProviderServer
import com.elgansayer.renshuuislands.core.providers.UrlConnectionTransport
import com.elgansayer.renshuuislands.core.support.Ids
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Native AI additions: translating the learner's own list in batches, questions to answer, and
 * adding all conversation corrections to an island. Requests go only to a loopback mock server.
 */
class OwnListTest {
    private val server = MockProviderServer()
    private val access = AiAccess(ConsentRecord(true, AiTerms.gemini.version, 1L), "test-key-123")

    @After fun close() = server.close()

    private fun client() = GeminiText(UrlConnectionTransport(), base = server.base, retryDelaysMs = listOf(1, 1), timeoutMs = 5_000)

    private fun reply(json: String) = MockProviderServer.Reply(
        200,
        buildJsonObject {
            put("status", "completed")
            putJsonArray("steps") {
                addJsonObject {
                    put("type", "model_output")
                    putJsonArray("content") { addJsonObject { put("type", "text"); put("text", json) } }
                }
            }
        }.toString().toByteArray(),
        "application/json",
    )

    private fun sentence(english: String) =
        """{"english":"$english","level":"N5","ttsText":"一緒に食べましょう。","blankIndex":1,"distractors":["のみましょう","みましょう","ねましょう"],
           "patternNote":"ましょう makes an invitation.","tokens":[
             {"kana":"いっしょに","romaji":"issho ni","pos":"adverb","meaning":"together","tts":"一緒に"},
             {"kana":"たべましょう","romaji":"tabemashou","pos":"verb","meaning":"let's eat","tts":"食べましょう"}]}"""

    private fun island(name: String, english: List<String>) =
        """{"name":"$name","kana":"わたし の しま","description":"Your own sentences.","sentences":[${english.joinToString(",") { sentence(it) }}]}"""

    @Test fun `pasted list loses bullets, numbers and blank lines`() {
        val lines = AiPrompts.listLines("- I like tea.\n\n2. I work at a bank.\n・ 猫\n  3) Where do you live?\n10、Hi\n* \n")
        assertEquals(listOf("I like tea.", "I work at a bank.", "猫", "Where do you live?", "Hi"), lines.map { it.text })
        assertTrue(lines.none { it.question })
    }

    @Test fun `list limits are checked before anything is sent`() {
        val c = client()
        server.handler = { reply(island("x", listOf("a"))) }
        fun fails(lines: List<AiPrompts.ListLine>): AiFailure =
            assertThrows(AiFailure::class.java) { runBlocking { c.translateList(lines, "N5", access) } }
        assertEquals(AiFailure.Kind.INPUT, fails(emptyList()).kind)
        assertEquals("Use up to 60 lines at a time.", fails(List(61) { AiPrompts.ListLine("Line $it") }).message)
        assertEquals("Keep each line under 300 characters.", fails(listOf(AiPrompts.ListLine("a".repeat(301)))).message)
        assertEquals(0, server.requests.size)
    }

    @Test fun `a long list is translated in batches of twenty and joined in order`() {
        server.handler = { r ->
            val prompt = r.json()["input"]!!.jsonPrimitive.content
            val n = Regex("Return exactly (\\d+) sentences").find(prompt)!!.groupValues[1].toInt()
            val part = server.requests.size
            reply(island("Batch $part", List(n) { "Part $part line ${it + 1}." }))
        }
        val lines = List(45) { AiPrompts.ListLine("Sentence ${it + 1}.") }
        val result = runBlocking { client().translateList(lines, "N4", access) }
        assertEquals(3, server.requests.size)
        assertEquals(45, result.sentences.size)
        assertEquals("Batch 1", result.name)
        assertEquals("Part 1 line 1.", result.sentences.first().english)
        assertEquals("Part 3 line 5.", result.sentences.last().english)
        // Each request carries only its own batch.
        val second = server.requests[1].json()["input"]!!.jsonPrimitive.content
        assertTrue(second.contains("Sentence 21.") && !second.contains("Sentence 20.") && !second.contains("Sentence 41."))
    }

    @Test fun `a batch with the wrong number of sentences is refused`() {
        val lines = listOf(AiPrompts.ListLine("One."), AiPrompts.ListLine("Two."))
        val e = assertThrows(AiFailure::class.java) { AiResults.translatedBatch(Json.parseToJsonElement(island("x", listOf("One."))), lines) }
        assertEquals("The AI returned a different number of sentences. Please try again.", e.message)
    }

    @Test fun `answers become question and answer lines, and questions keep their question mark`() {
        val qa = AiPrompts.qaLines(listOf("Where do you live?" to " In Osaka. ", "Why?" to "  ", "" to "Orphan"))
        assertEquals(listOf(AiPrompts.ListLine("Where do you live?", question = true), AiPrompts.ListLine("In Osaka.")), qa)
        assertTrue(AiPrompts.translateList(qa, "N5", 1, 1).contains("[question] Where do you live?"))
        val batch = AiResults.translatedBatch(Json.parseToJsonElement(island("Q", listOf("[question] Where do you live", "I live in Osaka."))), qa)
        assertEquals(listOf("Where do you live?", "I live in Osaka."), batch.sentences.map { it.english })
    }

    @Test fun `questions reply is validated`() {
        val q = """{"kana":"どこ に すんで います か？","ttsText":"どこに住んでいますか？","english":"Where do you live?"}"""
        val list = AiResults.questions(Json.parseToJsonElement("""{"questions":[$q,$q]}"""))
        assertEquals(2, list.size)
        assertEquals("Where do you live?", list[0].english)
        assertEquals("", list[0].note)
        for (bad in listOf("""{"questions":[]}""", """{"questions":[${List(21) { q }.joinToString(",")}]}""", "{}")) {
            assertThrows(AiFailure::class.java) { AiResults.questions(Json.parseToJsonElement(bad)) }
        }
        server.handler = { reply("""{"questions":[$q]}""") }
        val asked = runBlocking { client().questions("My job", "N5", access) }
        assertEquals(1, asked.size)
        val prompt = server.requests.single().json()["input"]!!.jsonPrimitive.content
        assertTrue(prompt.contains("My job") && prompt.contains("${AiPrompts.QUESTION_COUNT} questions"))
    }

    @Test fun `all corrections go to one new island, skipping unusable lines`() {
        val lines = listOf(
            CoachLine("わたし は がくせい です。", "私は学生です。", "I am a student.", "は marks the topic."),
            CoachLine("東京", "東京", "Tokyo", ""),
            CoachLine("ねこ が すき です。", "猫が好きです。", "I like cats.", ""),
        )
        val r = AiIslands.addLines(UserState(), "Conversation corrections", lines, "N4", "chat1")
        assertEquals("custom-chat1", r.islandId)
        assertEquals(2, r.count)
        assertEquals(r.islandId, r.state.activeIslandId)
        assertEquals(listOf("I am a student.", "I like cats."), r.state.sentences.map { it.english })
        assertTrue(r.state.sentences.all { it.islandId == r.islandId })
        val back = WebNormaliser.normalise(WebNormaliser.toWebJson(r.state, null), Ids.ids).state
        assertEquals(r.state.customSentences, back.customSentences)
        assertEquals(JsonPrimitive("Conversation corrections"), back.customIslands.single()["name"])
        // A second island with the same seed gets a fresh ID.
        assertEquals("custom-chat1-1", AiIslands.addLines(r.state, "Again", lines.take(1), "N4", "chat1").islandId)
        assertEquals(
            "The generated content could not be used. Please try again.",
            assertThrows(AiFailure::class.java) { AiIslands.addLines(UserState(), "x", lines.subList(1, 2), "N5", "s") }.message,
        )
    }
}
