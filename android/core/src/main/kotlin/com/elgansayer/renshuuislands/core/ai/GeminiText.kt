package com.elgansayer.renshuuislands.core.ai

import com.elgansayer.renshuuislands.core.providers.HttpRequest
import com.elgansayer.renshuuislands.core.providers.HttpResponse
import com.elgansayer.renshuuislands.core.providers.HttpTransport
import com.elgansayer.renshuuislands.core.providers.LocalEndpoint
import com.elgansayer.renshuuislands.core.providers.ResponseTooLarge
import com.elgansayer.renshuuislands.core.providers.UrlConnectionTransport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import java.io.IOException
import java.net.SocketTimeoutException

/**
 * Permission to send one request: the learner's consent record for [AiTerms.gemini] and their own
 * key. The key is checked here, before any request is built, and is never printed.
 */
class AiAccess(private val consent: ConsentRecord?, private val key: String?) {
    /** The key to send, or [AiFailure.Kind.NOT_ALLOWED] when consent or the key is missing. */
    internal fun authorise(): String {
        if (!AiTerms.gemini.accepts(consent)) {
            throw AiFailure("Turn on the Gemini AI helper and agree to its terms first. Nothing was sent.", AiFailure.Kind.NOT_ALLOWED)
        }
        val k = key?.trim().orEmpty()
        if (k.isEmpty()) throw AiFailure("Add your Gemini API key first. Nothing was sent.", AiFailure.Kind.NOT_ALLOWED)
        return k
    }

    val allowed: Boolean get() = AiTerms.gemini.accepts(consent) && !key.isNullOrBlank()

    override fun toString(): String = "AiAccess(consented=${AiTerms.gemini.accepts(consent)}, key=${if (key.isNullOrBlank()) "none" else "set"})"
}

/**
 * Gemini text generation for the Coach and Lab (engine.js 495-544): the Interactions API with a
 * JSON schema, `store: false`, temperature 0.5 and a 60 second limit. The key travels only in the
 * `x-goog-api-key` header. Nothing is sent unless [AiAccess] allows it.
 */
class GeminiText(
    transport: HttpTransport = UrlConnectionTransport(maxResponseBytes = 2 * 1024 * 1024),
    /** Production is HTTPS; tests use a loopback mock server. */
    private val base: String = "https://generativelanguage.googleapis.com",
    retryDelaysMs: List<Long> = listOf(600, 1200),
    private val timeoutMs: Int = 60_000,
    private val model: String = DEFAULT_MODEL,
) {
    init {
        require(base.startsWith("https://") || LocalEndpoint.isLoopback(base)) { "cloud AI endpoints must use HTTPS" }
    }

    private val http = AiHttp(transport, retryDelaysMs)
    val endpoint: String get() = "$base/v1beta/interactions"

    /** engine.js 498-501: the request body and headers. */
    fun request(prompt: String, schema: JsonObject, key: String): HttpRequest {
        val body = buildJsonObject {
            put("model", model)
            put("store", false)
            put("system_instruction", AiPrompts.INSTRUCTIONS)
            put("input", prompt)
            putJsonObject("response_format") {
                put("type", "text")
                put("mime_type", "application/json")
                put("schema", schema)
            }
            putJsonObject("generation_config") {
                put("temperature", 0.5)
                put("max_output_tokens", 14000)
                put("thinking_level", "low")
            }
        }
        val headers = mapOf("Content-Type" to "application/json", "x-goog-api-key" to key, "Api-Revision" to API_REVISION)
        return HttpRequest("POST", endpoint, headers, body.toString().toByteArray(Charsets.UTF_8), timeoutMs)
    }

    /** engine.js 502-507: the model's text output, parsed as JSON. */
    fun parse(response: HttpResponse): JsonElement {
        val data = try {
            Json.parseToJsonElement(response.body.toString(Charsets.UTF_8)) as? JsonObject
        } catch (_: Exception) { null } ?: throw AiFailure("Gemini returned a reply this app could not read. Please try again.")
        val status = AiText.string(data["status"])
        if (status == "incomplete" || status == "failed") throw AiFailure("The AI response was incomplete. Try a shorter topic or excerpt.")
        val raw = (data["steps"] as? JsonArray).orEmpty()
            .mapNotNull { it as? JsonObject }
            .filter { AiText.string(it["type"]) == "model_output" }
            .flatMap { (it["content"] as? JsonArray).orEmpty() }
            .mapNotNull { it as? JsonObject }
            .filter { AiText.string(it["type"]) == "text" }
            .joinToString("") { AiText.string(it["text"]).orEmpty() }
        if (raw.isEmpty()) throw AiFailure("The AI returned no usable response. Please try again.")
        return try { Json.parseToJsonElement(raw) } catch (_: Exception) {
            throw AiFailure("The AI response was not valid study data. Please try again.")
        }
    }

    /** Sends [prompt] when [access] allows it. The prompt is built (and the learner's text checked) first. */
    suspend fun ask(prompt: String, schema: JsonObject, access: AiAccess): JsonElement {
        val key = access.authorise()
        return parse(http.call(request(prompt, schema, key)))
    }

    /** `RI_AI.generateIsland` (the Lab's "Make an island" form). */
    suspend fun generateIsland(topic: String, access: AiAccess): GeneratedIsland =
        AiResults.island(ask(AiPrompts.generateIsland(topic), AiPrompts.ISLAND_SCHEMA, access))

    /** `RI_AI.primeTranscript` (`prime-transcript`). */
    suspend fun primeTranscript(transcript: String, studyLevel: String?, access: AiAccess): GeneratedIsland =
        AiResults.island(ask(AiPrompts.primeTranscript(transcript, studyLevel), AiPrompts.ISLAND_SCHEMA, access))

    /** `RI_AI.mnemonic` (`ai-mnemonic`). */
    suspend fun mnemonic(kana: String, meaning: String, access: AiAccess): String =
        AiResults.mnemonic(ask(AiPrompts.mnemonic(AiPrompts.mnemonicSubject(kana, meaning)), AiPrompts.MNEMONIC_SCHEMA, access))

    /** `RI_AI.coach` (`coach-review`, `end-chat`); [most] corrections at most. */
    suspend fun coach(transcript: String, access: AiAccess, most: Int = 6): List<CoachLine> =
        AiResults.coach(ask(AiPrompts.coach(transcript, most), AiPrompts.COACH_SCHEMA, access))

    /**
     * Native: the learner's own list translated line for line, in batches of
     * [AiPrompts.LIST_BATCH], merged into one island named by the first reply.
     */
    suspend fun translateList(lines: List<AiPrompts.ListLine>, studyLevel: String?, access: AiAccess): GeneratedIsland {
        AiPrompts.checkList(lines)
        val batches = lines.chunked(AiPrompts.LIST_BATCH)
        var first: GeneratedIsland? = null
        val all = ArrayList<GeneratedSentence>()
        batches.forEachIndexed { i, batch ->
            val reply = AiResults.translatedBatch(ask(AiPrompts.translateList(batch, studyLevel, i + 1, batches.size), AiPrompts.ISLAND_SCHEMA, access), batch)
            if (first == null) first = reply
            all += reply.sentences
        }
        return first!!.copy(sentences = all)
    }

    /** Native: questions a Japanese speaker might ask about [topic]. */
    suspend fun questions(topic: String, studyLevel: String?, access: AiAccess): List<CoachLine> =
        AiResults.questions(ask(AiPrompts.questions(topic, studyLevel), AiPrompts.QUESTIONS_SCHEMA, access))

    /** `RI_AI.chat` (`send-chat`). */
    suspend fun chat(history: List<ChatTurn>, studyLevel: String?, access: AiAccess): CoachLine =
        AiResults.chat(ask(AiPrompts.chat(history, studyLevel), AiPrompts.LINE_SCHEMA, access))

    companion object {
        /** engine.js 517 `defaults.textModel`. */
        const val DEFAULT_MODEL = "gemini-3.8-flash"
        const val API_REVISION = "2026-05-20"
    }
}

/**
 * engine.js `request()` for AI calls: up to three attempts, retrying only 429 and 5xx after 600 ms
 * then 1200 ms, a whole-exchange timeout, and fixed wording that never includes the key, the URL
 * or the response body. (Same pattern as `ProviderHttp`, with AI wording.)
 */
internal class AiHttp(private val transport: HttpTransport, private val retryDelaysMs: List<Long>) {
    suspend fun call(request: HttpRequest): HttpResponse {
        var attempt = 0
        while (true) {
            val response = try {
                withTimeout(request.timeoutMs.toLong()) { transport.execute(request) }
            } catch (e: TimeoutCancellationException) {
                throw timeout()
            } catch (e: CancellationException) {
                throw e
            } catch (e: SocketTimeoutException) {
                throw timeout()
            } catch (e: ResponseTooLarge) {
                throw AiFailure("Gemini returned more text than this app can use. Please try again.")
            } catch (e: IOException) {
                throw AiFailure("Could not connect to Gemini. Check your internet connection, then try again.", AiFailure.Kind.PROVIDER, true)
            }
            if (response.status in 200..299) return response
            val failure = statusFailure(response.status)
            if (failure.retryable && attempt < retryDelaysMs.size) {
                delay(retryDelaysMs[attempt])
                attempt++
                continue
            }
            throw failure
        }
    }

    companion object {
        fun timeout() = AiFailure("Gemini took too long to respond. Please try again.", AiFailure.Kind.PROVIDER, true)

        fun statusFailure(status: Int): AiFailure = when {
            status == 401 || status == 403 -> AiFailure("Gemini rejected the API key or its permissions. Check the key in the AI helper settings.", AiFailure.Kind.PROVIDER)
            status == 404 -> AiFailure("Gemini could not find the AI model. Please try again later.", AiFailure.Kind.PROVIDER)
            status == 429 -> AiFailure("Gemini is limiting requests. Please wait a little, then try again.", AiFailure.Kind.PROVIDER, true)
            status >= 500 -> AiFailure("Gemini is having problems (error $status). Please try again later.", AiFailure.Kind.PROVIDER, true)
            status in 400..499 -> AiFailure("Gemini could not use this request (error $status). Try a shorter text.", AiFailure.Kind.PROVIDER)
            else -> AiFailure("Gemini returned an unexpected reply (status $status).", AiFailure.Kind.PROVIDER)
        }
    }
}
