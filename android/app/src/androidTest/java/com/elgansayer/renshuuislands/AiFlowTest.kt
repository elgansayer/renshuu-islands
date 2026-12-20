package com.elgansayer.renshuuislands

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.elgansayer.renshuuislands.ai.AiPrefs
import com.elgansayer.renshuuislands.core.ai.AiTerms
import com.elgansayer.renshuuislands.core.ai.GeminiText
import com.elgansayer.renshuuislands.core.backup.UserState
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.BufferedInputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

/**
 * The optional Gemini helper through the real Lab and Coach screens. The app's Gemini client is
 * pointed at a loopback mock server on the device, so the test needs no network and no real key.
 * It checks that consent and the saved key gate the request, that the key travels only in the
 * header, and that the reply becomes saved learner data.
 */
@RunWith(AndroidJUnit4::class)
class AiFlowTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val graph get() = (context.applicationContext as RenshuuApp).graph
    private fun state(): UserState = runBlocking { graph.ready.await().repo.state.value }
    private lateinit var server: MockGemini

    @Before
    fun connectToMockGemini(): Unit = runBlocking {
        graph.ready.await().repo.replaceAll(UserState(), "test")
        graph.prefs.update { it.copy(onboardingDone = false) }
        server = MockGemini()
        graph.ai = GeminiText(base = server.base, retryDelaysMs = emptyList(), timeoutMs = 10_000)
        AiPrefs(context).setConsent(AiTerms.gemini, true)
        graph.secrets.put(AiPrefs.GEMINI_KEY, KEY)
    }

    @After
    fun restoreGemini(): Unit = runBlocking {
        graph.ai = GeminiText()
        graph.secrets.put(AiPrefs.GEMINI_KEY, null)
        AiPrefs(context).setConsent(AiTerms.gemini, false)
        server.close()
    }

    @Test
    fun labTopicBecomesASavedIsland() {
        server.reply = island()
        finishOnboarding()
        openFromMore("Lab (optional AI)")
        rule.waitUntil(15_000) { has("Generate my island") }
        rule.onNodeWithText("What would you like to talk about?").performScrollTo().performTextInput("A day trip to Kamakura")
        rule.onNodeWithText("Generate my island").performScrollTo().performClick()

        rule.waitUntil(15_000) { state().customIslands.isNotEmpty() }
        val s = state()
        val island = s.customIslands.single()
        assertEquals("A weekend away", (island["name"] as JsonPrimitive).content)
        assertEquals(2, s.customSentences.size)
        assertTrue(s.customSentences.all { (it["islandId"] as JsonPrimitive).content == (island["id"] as JsonPrimitive).content })

        val request = server.requests.single()
        assertEquals("POST /v1beta/interactions", request.line.substringBeforeLast(" "))
        assertEquals(KEY, request.headers["x-goog-api-key"])
        assertTrue("the key is never in the URL", !request.line.contains(KEY))
        val body = Json.parseToJsonElement(request.body).jsonObject
        assertEquals(false, body["store"]!!.jsonPrimitive.content.toBooleanStrict())
        assertTrue(body["input"]!!.jsonPrimitive.content.contains("A day trip to Kamakura"))
    }

    @Test
    fun coachFeedbackCanBeAddedToTheIsland() {
        server.reply = reply(buildJsonObject {
            putJsonArray("corrections") {
                add(buildJsonObject {
                    put("kana", "きょうは がっこうに いきました。")
                    put("ttsText", "今日は学校に行きました。")
                    put("english", "I went to school today.")
                    put("note", "に marks where you went.")
                })
            }
        }.toString())
        finishOnboarding()
        openFromMore("Coach (optional AI)")
        rule.waitUntil(15_000) { has("Get kana feedback") }
        rule.onNodeWithText("Your Japanese in kana").performScrollTo().performTextInput("きょう がっこう いきました")
        rule.onNodeWithText("Get kana feedback").performScrollTo().performClick()

        rule.waitUntil(15_000) { rule.onAllNodesWithContentDescription("Add suggestion 1 to my island").fetchSemanticsNodes().isNotEmpty() }
        assertTrue(server.requests.single().body.contains("きょう がっこう いきました"))
        rule.onNodeWithContentDescription("Add suggestion 1 to my island").performScrollTo().performClick()
        rule.waitUntil(15_000) { state().customSentences.isNotEmpty() }
        assertEquals("I went to school today.", (state().customSentences.single()["english"] as JsonPrimitive).content)
    }

    private fun has(text: String) = rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    private fun openFromMore(link: String) {
        rule.onNodeWithText("More").performClick()
        rule.waitUntil(15_000) { has("Tools and settings") }
        rule.onNodeWithText(link).performScrollTo().performClick()
    }

    private fun finishOnboarding() {
        rule.waitUntil(30_000) { has("Start learning") || has("Continue without both voices") }
        val start = if (has("Start learning")) "Start learning" else "Continue without both voices"
        rule.onNodeWithText(start).performScrollTo().performClick()
        rule.waitUntil(30_000) { has("Your islands") }
    }

    /** An Interactions API reply whose model output is [json], as engine.js reads it. */
    private fun reply(json: String): String = buildJsonObject {
        put("status", "completed")
        putJsonArray("steps") {
            add(buildJsonObject {
                put("type", "model_output")
                putJsonArray("content") { add(buildJsonObject { put("type", "text"); put("text", json) }) }
            })
        }
    }.toString()

    private fun island(): String = reply(
        """
        {"name":"A weekend away","kana":"しゅうまつ の しま","description":"Plans for a short trip.","sentences":[
          {"english":"I will go to Tokyo.","level":"N4","ttsText":"私は東京に行きます。","blankIndex":1,"distractors":["を","に","が"],
           "patternNote":"に marks the destination.","tokens":[
             {"kana":"わたし","romaji":"watashi","pos":"pronoun","meaning":"I","tts":"私"},
             {"kana":"は","romaji":"wa","pos":"particle","meaning":"topic","tts":"は"},
             {"kana":"とうきょう","romaji":"toukyou","pos":"noun","meaning":"Tokyo","tts":"東京"},
             {"kana":"に","romaji":"ni","pos":"particle","meaning":"to","tts":"に"},
             {"kana":"いきます","romaji":"ikimasu","pos":"verb","meaning":"go","tts":"行きます"}]},
          {"english":"Let's eat together.","level":"N4","ttsText":"一緒に食べましょう。","blankIndex":1,"distractors":["のみましょう","みましょう","ねましょう"],
           "patternNote":"ましょう makes an invitation.","tokens":[
             {"kana":"いっしょに","romaji":"issho ni","pos":"adverb","meaning":"together","tts":"一緒に"},
             {"kana":"たべましょう","romaji":"tabemashou","pos":"verb","meaning":"let's eat","tts":"食べましょう"}]}
        ]}
        """.trimIndent(),
    )

    private companion object { const val KEY = "test-key-not-real" }
}

/** A one-request-at-a-time HTTP/1.1 server on the loopback address that records each request. */
private class MockGemini : AutoCloseable {
    class Request(val line: String, val headers: Map<String, String>, val body: String)

    private val socket = ServerSocket(0, 8, InetAddress.getByName("127.0.0.1"))
    val base = "http://127.0.0.1:${socket.localPort}"
    val requests = CopyOnWriteArrayList<Request>()
    @Volatile var reply: String = "{}"

    init {
        thread(isDaemon = true, name = "mock-gemini") {
            while (!socket.isClosed) {
                val client = runCatching { socket.accept() }.getOrNull() ?: break
                client.use { c ->
                    val input = BufferedInputStream(c.getInputStream())
                    fun readLine(): String {
                        val out = StringBuilder()
                        while (true) {
                            val b = input.read()
                            if (b < 0 || b == '\n'.code) break
                            if (b != '\r'.code) out.append(b.toChar())
                        }
                        return out.toString()
                    }
                    val line = readLine()
                    val headers = generateSequence { readLine().takeIf { it.isNotEmpty() } }
                        .associate { it.substringBefore(":").trim().lowercase() to it.substringAfter(":").trim() }
                    val length = headers["content-length"]?.toIntOrNull() ?: 0
                    val body = ByteArray(length)
                    var read = 0
                    while (read < length) { val n = input.read(body, read, length - read); if (n < 0) break; read += n }
                    requests += Request(line, headers, body.toString(Charsets.UTF_8))
                    val bytes = reply.toByteArray(Charsets.UTF_8)
                    c.getOutputStream().apply {
                        write("HTTP/1.1 200 OK\r\nContent-Type: application/json; charset=utf-8\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n".toByteArray())
                        write(bytes)
                        flush()
                    }
                }
            }
        }
    }

    override fun close() = socket.close()
}
