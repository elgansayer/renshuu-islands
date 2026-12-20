package com.elgansayer.renshuuislands.core.ai

import com.elgansayer.renshuuislands.core.providers.MockProviderServer
import com.elgansayer.renshuuislands.core.providers.UrlConnectionTransport
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * The Gemini text client (engine.js 495-544) against a loopback mock server: request shape,
 * consent and key gating, error wording and response validation. Nothing reaches the internet.
 */
class GeminiTextTest {
    private val server = MockProviderServer()
    private val key = "test-key-123"
    private val consent = ConsentRecord(true, AiTerms.gemini.version, 1L)
    private val access = AiAccess(consent, key)

    @After fun close() = server.close()

    private fun client(timeoutMs: Int = 5_000) =
        GeminiText(UrlConnectionTransport(), base = server.base, retryDelaysMs = listOf(1, 1), timeoutMs = timeoutMs)

    /** An Interactions reply whose text output is [json]. */
    private fun reply(json: String, status: String = "completed") = MockProviderServer.Reply(
        200,
        buildJsonObject {
            put("status", status)
            putJsonArray("steps") {
                addJsonObject { put("type", "thought") }
                addJsonObject {
                    put("type", "model_output")
                    putJsonArray("content") { addJsonObject { put("type", "text"); put("text", json) } }
                }
            }
        }.toString().toByteArray(),
        "application/json",
    )

    private val line = """{"kana":"いい てんき です ね。","ttsText":"いい天気ですね。","english":"Nice weather, isn't it?","note":"A friendly opener."}"""

    private inline fun expect(kind: AiFailure.Kind? = null, crossinline block: suspend () -> Unit): AiFailure {
        try { runBlocking { block() } } catch (e: AiFailure) {
            if (kind != null) assertEquals(kind, e.kind)
            return e
        }
        fail("expected AiFailure")
        throw AssertionError()
    }

    private fun assertClean(e: AiFailure) {
        val m = e.message!!
        assertFalse(m.contains(key)); assertFalse(m.contains("127.0.0.1")); assertFalse(m.contains("http")); assertFalse(m.contains("secret-body"))
    }

    // ---- No consent or no key: no request is ever made ----

    @Test fun noConsentSendsNothing() {
        server.handler = { reply(line) }
        val e = expect(AiFailure.Kind.NOT_ALLOWED) { client().chat(emptyList(), "N5", AiAccess(null, key)) }
        assertEquals(0, server.requests.size)
        assertClean(e)
    }

    @Test fun withdrawnOrOutdatedConsentSendsNothing() {
        server.handler = { reply(line) }
        expect(AiFailure.Kind.NOT_ALLOWED) { client().coach("わたし は がくせい です", AiAccess(ConsentRecord(false, AiTerms.gemini.version, 1), key)) }
        expect(AiFailure.Kind.NOT_ALLOWED) { client().coach("わたし は がくせい です", AiAccess(ConsentRecord(true, "gemini-ai-old", 1), key)) }
        expect(AiFailure.Kind.NOT_ALLOWED) { client().mnemonic("ねこ", "cat", AiAccess(ConsentRecord(true, AiTerms.onlineSpeech.version, 1), key)) }
        assertEquals(0, server.requests.size)
    }

    @Test fun missingKeySendsNothing() {
        server.handler = { reply(line) }
        expect(AiFailure.Kind.NOT_ALLOWED) { client().chat(emptyList(), "N5", AiAccess(consent, null)) }
        expect(AiFailure.Kind.NOT_ALLOWED) { client().chat(emptyList(), "N5", AiAccess(consent, "   ")) }
        expect(AiFailure.Kind.NOT_ALLOWED) { client().generateIsland("A weekend in Tokyo", AiAccess(consent, "")) }
        assertEquals(0, server.requests.size)
        assertFalse(AiAccess(consent, "").allowed)
        assertTrue(access.allowed)
    }

    @Test fun emptyOrOversizedInputIsRefusedBeforeSending() {
        server.handler = { reply(line) }
        assertEquals("Enter some text first.", expect(AiFailure.Kind.INPUT) { client().coach("   ", access) }.message)
        assertEquals("Please use a shorter excerpt (up to 16000 characters).", expect(AiFailure.Kind.INPUT) { client().primeTranscript("あ".repeat(16001), "N5", access) }.message)
        assertEquals("Please use a shorter excerpt (up to 5000 characters).", expect(AiFailure.Kind.INPUT) { client().generateIsland("a".repeat(5001), access) }.message)
        assertEquals(0, server.requests.size)
    }

    @Test fun accessNeverPrintsTheKey() {
        assertFalse(access.toString().contains(key))
    }

    @Test fun cloudEndpointMustBeHttps() {
        assertThrows(IllegalArgumentException::class.java) { GeminiText(base = "http://generativelanguage.googleapis.com") }
        GeminiText(base = "https://generativelanguage.googleapis.com")
    }

    // ---- Request shape (engine.js 498-501) ----

    @Test fun requestCarriesKeyOnlyInHeaderAndMatchesTheWebBody() {
        server.handler = { reply(line) }
        runBlocking { client().chat(listOf(ChatTurn("user", "こんにちは")), "N3", access) }
        val r = server.requests.single()
        assertEquals("POST", r.method)
        assertEquals("/v1beta/interactions", r.rawPath)
        assertNull(r.rawQuery)
        assertEquals(key, r.header("x-goog-api-key"))
        assertEquals("2026-05-20", r.header("api-revision"))
        assertTrue(r.header("content-type")!!.startsWith("application/json"))
        assertFalse(r.text().contains(key))
        val b = r.json()
        assertEquals("gemini-3.8-flash", b["model"]!!.jsonPrimitive.content)
        assertEquals(false, b["store"]!!.jsonPrimitive.content.toBoolean())
        assertEquals(AiPrompts.INSTRUCTIONS, b["system_instruction"]!!.jsonPrimitive.content)
        assertEquals(AiPrompts.chat(listOf(ChatTurn("user", "こんにちは")), "N3"), b["input"]!!.jsonPrimitive.content)
        val format = b["response_format"]!!.jsonObject
        assertEquals("text", format["type"]!!.jsonPrimitive.content)
        assertEquals("application/json", format["mime_type"]!!.jsonPrimitive.content)
        assertEquals(AiPrompts.LINE_SCHEMA, format["schema"])
        val gen = b["generation_config"]!!.jsonObject
        assertEquals(0.5, gen["temperature"]!!.jsonPrimitive.double, 0.0)
        assertEquals(14000, gen["max_output_tokens"]!!.jsonPrimitive.int)
        assertEquals("low", gen["thinking_level"]!!.jsonPrimitive.content)
    }

    @Test fun promptsMatchTheWebWording() {
        assertEquals(
            "Make one memorable English sound-chunk mnemonic for this Japanese word: \"ねこ (cat)\". Use romanized syllables in the hook. Keep it under 65 words. Make clear that the sound association is a memory aid, not etymology. Do not use any kanji.",
            AiPrompts.mnemonic(AiPrompts.mnemonicSubject("ねこ", "cat")),
        )
        val chat = AiPrompts.chat(emptyList(), "N9")
        assertTrue(chat.startsWith("Continue this relaxed Japanese conversation with a learner at N4 level."))
        assertTrue(chat.endsWith("History: []"))
        // Learner text is a JSON string literal, so quotes and newlines cannot break out of it.
        assertTrue(AiPrompts.coach("a \"b\"\nc").contains("monologue after they have finished: \"a \\\"b\\\"\\nc\". Return"))
        assertTrue(AiPrompts.primeTranscript("テスト", "N2").startsWith("Create exactly 8 primer sentences for N2 adapted faithfully"))
    }

    /** app.js 864: the topic form adds the level and guidance; an empty topic sends nothing. */
    @Test fun topicRequestAddsTheChosenLevel() {
        assertEquals(
            "Ordering breakfast\nTarget level: N3. Use meaningful, related sentences about this topic. Include connected thoughts and useful details rather than only basic introductions.",
            AiPrompts.topicRequest("  Ordering breakfast ", "N3"),
        )
        assertTrue(AiPrompts.topicRequest("x", null)!!.contains("Target level: N4."))
        assertNull(AiPrompts.topicRequest(" \n ", "N5"))
    }

    @Test fun chatHistoryKeepsTheLastTwentyTurnsWithSafeRoles() {
        val turns = (1..25).map { ChatTurn(if (it % 2 == 0) "assistant" else "system", "t$it" + if (it == 25) "x".repeat(4000) else "") }
        val history = AiPrompts.chat(turns, "N5").substringAfter("History: ")
        val arr = kotlinx.serialization.json.Json.parseToJsonElement(history).jsonArray
        assertEquals(20, arr.size)
        assertEquals("t6", arr[0].jsonObject["text"]!!.jsonPrimitive.content)
        assertEquals("assistant", arr[0].jsonObject["role"]!!.jsonPrimitive.content)
        assertEquals("user", arr[1].jsonObject["role"]!!.jsonPrimitive.content)
        assertEquals(3000, arr[19].jsonObject["text"]!!.jsonPrimitive.content.length)
    }

    // ---- Responses ----

    @Test fun chatReplyIsValidated() = runBlocking {
        server.handler = { reply(line) }
        val r = client().chat(emptyList(), "N5", access)
        assertEquals(CoachLine("いい てんき です ね。", "いい天気ですね。", "Nice weather, isn't it?", "A friendly opener."), r)
    }

    @Test fun coachCorrectionsAreValidated() = runBlocking {
        server.handler = { reply("""{"corrections":[$line,{"kana":"はい。","ttsText":"はい。","english":"Yes.","note":""}]}""") }
        val r = client().coach("いい てんき", access)
        assertEquals(2, r.size)
        assertEquals("", r[1].note)
        server.handler = { reply("""{"corrections":[${List(11) { line }.joinToString(",")}]}""") }
        assertEquals("The AI returned invalid coaching feedback. Please try again.", expect { client().coach("いい てんき", access) }.message)
    }

    @Test fun mnemonicMustBeVisibleText() {
        server.handler = { reply("""{"mnemonic":"Neko sounds like 'necklace': a cat wearing one."}""") }
        assertEquals("Neko sounds like 'necklace': a cat wearing one.", runBlocking { client().mnemonic("ねこ", "cat", access) })
        server.handler = { reply("""{"mnemonic":"猫 is a cat"}""") }
        assertEquals(AiText.FORMAT, expect(AiFailure.Kind.RESPONSE) { client().mnemonic("ねこ", "cat", access) }.message)
    }

    @Test fun kanjiInVisibleKanaIsRejected() {
        server.handler = { reply("""{"kana":"天気","ttsText":"天気","english":"Weather","note":""}""") }
        assertEquals(AiText.FORMAT, expect { client().chat(emptyList(), "N5", access) }.message)
        server.handler = { reply("""{"kana":"tenki","ttsText":"天気","english":"Weather","note":""}""") }
        assertEquals(AiText.OUTSIDE_KANA, expect { client().chat(emptyList(), "N5", access) }.message)
        server.handler = { reply("""{"kana":"てんき","ttsText":"<b>天気</b>","english":"Weather","note":""}""") }
        assertEquals(AiText.BAD_AUDIO_TEXT, expect { client().chat(emptyList(), "N5", access) }.message)
    }

    @Test fun incompleteUnreadableAndEmptyRepliesUseFixedWording() {
        server.handler = { reply(line, status = "incomplete") }
        assertEquals("The AI response was incomplete. Try a shorter topic or excerpt.", expect { client().chat(emptyList(), "N5", access) }.message)
        server.handler = { reply("not json secret-body") }
        val e = expect { client().chat(emptyList(), "N5", access) }
        assertEquals("The AI response was not valid study data. Please try again.", e.message)
        assertClean(e)
        server.handler = { MockProviderServer.Reply(200, """{"steps":[]}""".toByteArray(), "application/json") }
        assertEquals("The AI returned no usable response. Please try again.", expect { client().chat(emptyList(), "N5", access) }.message)
        server.handler = { MockProviderServer.Reply(200, "<html>secret-body</html>".toByteArray(), "text/html") }
        assertClean(expect { client().chat(emptyList(), "N5", access) })
    }

    @Test fun rejectedKeyIsNotRetriedAndNeverEchoesKeyUrlOrBody() {
        server.handler = { MockProviderServer.Reply(401, """{"error":"bad key $key secret-body"}""".toByteArray(), "application/json") }
        val e = expect(AiFailure.Kind.PROVIDER) { client().chat(emptyList(), "N5", access) }
        assertEquals("Gemini rejected the API key or its permissions. Check the key in the AI helper settings.", e.message)
        assertEquals(1, server.requests.size)
        assertClean(e)
    }

    @Test fun rateLimitIsRetriedThreeTimesThenReported() {
        server.handler = { MockProviderServer.Reply(429) }
        val e = expect(AiFailure.Kind.PROVIDER) { client().chat(emptyList(), "N5", access) }
        assertEquals(3, server.requests.size)
        assertTrue(e.retryable)
        assertEquals("Gemini is limiting requests. Please wait a little, then try again.", e.message)
    }

    @Test fun serverErrorThenSuccessRecovers() = runBlocking {
        var n = 0
        server.handler = { if (n++ == 0) MockProviderServer.Reply(503) else reply(line) }
        assertEquals("いい てんき です ね。", client().chat(emptyList(), "N5", access).kana)
        assertEquals(2, server.requests.size)
    }

    @Test fun slowReplyTimesOut() {
        server.handler = { reply(line).let { MockProviderServer.Reply(it.status, it.body, it.contentType, delayMs = 1500) } }
        val e = expect(AiFailure.Kind.PROVIDER) { client(timeoutMs = 300).chat(emptyList(), "N5", access) }
        assertEquals("Gemini took too long to respond. Please try again.", e.message)
    }

    @Test fun unreachableServerIsReportedPlainly() {
        val closed = MockProviderServer()
        val base = closed.base
        closed.close()
        val e = expect(AiFailure.Kind.PROVIDER) { GeminiText(UrlConnectionTransport(), base, listOf(1, 1), 2_000).chat(emptyList(), "N5", access) }
        assertEquals("Could not connect to Gemini. Check your internet connection, then try again.", e.message)
        assertClean(e)
    }

    @Test fun generatedIslandIsValidated() = runBlocking {
        server.handler = { reply(AiFixtures.islandJson()) }
        val island = client().generateIsland("A weekend in Tokyo", access)
        assertEquals("A weekend away", island.name)
        assertEquals(2, island.sentences.size)
        assertEquals(listOf("を", "に", "が"), island.sentences[0].distractors)
        val prompt = server.requests.single().json()["input"]!!.jsonPrimitive.content
        assertTrue(prompt.contains("\"A weekend in Tokyo\""))
        assertEquals(AiPrompts.ISLAND_SCHEMA, server.requests.single().json()["response_format"]!!.jsonObject["schema"])
    }

    @Test fun schemasListEveryPropertyAsRequired() {
        fun check(o: JsonObject) {
            val props = o["properties"]!!.jsonObject.keys.toList()
            assertEquals(props, (o["required"] as JsonArray).map { (it as JsonPrimitive).content })
        }
        listOf(AiPrompts.TOKEN_SCHEMA, AiPrompts.ISLAND_SCHEMA, AiPrompts.LINE_SCHEMA, AiPrompts.MNEMONIC_SCHEMA, AiPrompts.COACH_SCHEMA).forEach(::check)
        check(AiPrompts.ISLAND_SCHEMA["properties"]!!.jsonObject["sentences"]!!.jsonObject["items"]!!.jsonObject)
    }
}
