package com.elgansayer.renshuuislands.core.providers

import com.elgansayer.renshuuislands.core.audio.Wav
import com.elgansayer.renshuuislands.core.playback.SpeechFailure
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import java.net.InetAddress
import java.net.InetSocketAddress
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.sin

/**
 * A loopback-only stand-in for every provider (JDK HttpServer on 127.0.0.1, random port). It
 * records each request and answers with [handler]. Nothing here can reach the internet.
 */
class MockProviderServer : AutoCloseable {
    class Recorded(val method: String, val rawPath: String, val rawQuery: String?, val headers: Map<String, String>, val body: ByteArray) {
        fun header(name: String): String? = headers[name.lowercase()]
        fun text(): String = body.toString(Charsets.UTF_8)
        fun json(): JsonObject = Json.parseToJsonElement(text()).jsonObject
    }

    class Reply(val status: Int = 200, val body: ByteArray = ByteArray(0), val contentType: String = "application/octet-stream", val delayMs: Long = 0)

    private val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)
    private val pool = Executors.newCachedThreadPool { r -> Thread(r, "mock-provider").apply { isDaemon = true } }
    val requests = CopyOnWriteArrayList<Recorded>()
    @Volatile var handler: (Recorded) -> Reply = { Reply(404) }

    val base: String get() = "http://127.0.0.1:${server.address.port}"

    init {
        server.createContext("/") { ex ->
            try {
                val rec = Recorded(
                    ex.requestMethod, ex.requestURI.rawPath, ex.requestURI.rawQuery,
                    ex.requestHeaders.entries.associate { (k, v) -> k.lowercase() to v.joinToString(",") },
                    ex.requestBody.readBytes(),
                )
                requests += rec
                val reply = handler(rec)
                if (reply.delayMs > 0) Thread.sleep(reply.delayMs)
                ex.responseHeaders.add("Content-Type", reply.contentType)
                ex.sendResponseHeaders(reply.status, if (reply.body.isEmpty()) -1 else reply.body.size.toLong())
                if (reply.body.isNotEmpty()) ex.responseBody.use { it.write(reply.body) }
            } catch (_: Exception) {
                // client went away (cancellation or timeout tests)
            } finally {
                ex.close()
            }
        }
        server.executor = pool
        server.start()
    }

    /** Endpoints that send every provider, including Azure's `{region}` host, to this server. */
    fun endpoints() = ProviderEndpoints(gemini = base, openai = base, eleven = base, azure = "$base/{region}")

    fun providers(timeouts: ProviderTimeouts = ProviderTimeouts(), retry: List<Long> = listOf(1, 1), maxBytes: Int = 32 shl 20) =
        SpeechProviders(UrlConnectionTransport(maxBytes), endpoints(), timeouts, retry)

    override fun close() {
        server.stop(0)
        pool.shutdownNow()
    }
}

object TestAudio {
    /** [frames] of a 440 Hz tone, 16-bit little-endian mono. */
    fun pcm(frames: Int = 2400, rate: Int = 24000): ByteArray {
        val b = ByteBuffer.allocate(frames * 2).order(ByteOrder.LITTLE_ENDIAN)
        repeat(frames) { i -> b.putShort((sin(2 * PI * 440 * i / rate) * 8000).toInt().toShort()) }
        return b.array()
    }

    fun wav(frames: Int = 2400, rate: Int = 24000): ByteArray = Wav.header(rate, 1, frames * 2L) + pcm(frames, rate)

    /** Checks a canonical WAV: RIFF header, PCM16 mono at [rate], exact data size. */
    fun assertWav(audio: ProviderAudio, rate: Int, frames: Int) {
        val b = ByteBuffer.wrap(audio.wav).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals("RIFF", String(audio.wav, 0, 4, Charsets.US_ASCII))
        assertEquals("WAVE", String(audio.wav, 8, 4, Charsets.US_ASCII))
        assertEquals(1, b.getShort(20).toInt())
        assertEquals(1, b.getShort(22).toInt())
        assertEquals(rate, b.getInt(24))
        assertEquals(16, b.getShort(34).toInt())
        assertEquals(frames * 2, b.getInt(40))
        assertEquals(44 + frames * 2, audio.wav.size)
        assertEquals(rate, audio.sampleRate)
        assertEquals(frames.toLong(), audio.frames)
    }
}

/** Runs [block] and returns the [SpeechFailure] it must throw. */
inline fun <reified T : SpeechFailure> expectFailure(noinline block: suspend () -> Unit): T {
    try {
        runBlocking { block() }
    } catch (e: SpeechFailure) {
        if (e is T) return e
        fail("expected ${T::class.simpleName} but got ${e::class.simpleName}: ${e.message}")
    }
    fail("expected ${T::class.simpleName} but nothing was thrown")
    throw AssertionError()
}
