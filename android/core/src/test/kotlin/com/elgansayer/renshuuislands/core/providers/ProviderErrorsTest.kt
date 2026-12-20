package com.elgansayer.renshuuislands.core.providers

import com.elgansayer.renshuuislands.core.playback.SpeechFailure
import com.elgansayer.renshuuislands.core.walk.Lang
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.UnknownServiceException

/** Status mapping, retries, timeouts, cancellation and key handling, all on loopback. */
class ProviderErrorsTest {
    private val server = MockProviderServer()
    private val openai = VoiceConfig(ProviderId.OPENAI, "", "gpt-4o-mini-tts", "coral", Lang.JA)

    @After fun close() = server.close()

    private fun config(p: SpeechProviders) = runBlocking { p.resolve(ProviderId.OPENAI, ProviderSettings(), Lang.JA) }

    @Test fun rejectedKeyIsNotRetriedAndNeverEchoesKeyOrBody() {
        server.handler = { MockProviderServer.Reply(401, """{"error":"bad key test-key secret-body"}""".toByteArray(), "application/json") }
        val p = server.providers()
        val e = expectFailure<SpeechFailure.Provider> { p.synthesize(config(p), "テスト", 1f, "test-key") }
        assertEquals("OpenAI rejected the API key or its permissions. Check the key in Voice providers.", e.message)
        assertFalse(e.retryable)
        assertEquals(1, server.requests.size)
        assertFalse(e.message!!.contains("test-key"))
        assertFalse(e.message!!.contains("secret-body"))
    }

    @Test fun forbiddenIsTreatedLikeABadKey() {
        server.handler = { MockProviderServer.Reply(403) }
        val p = server.providers()
        val e = expectFailure<SpeechFailure.Provider> { p.synthesize(config(p), "テスト", 1f, "test-key") }
        assertTrue(e.message!!.contains("rejected the API key"))
    }

    @Test fun rateLimitIsRetriedThreeTimesThenReported() {
        server.handler = { MockProviderServer.Reply(429) }
        val p = server.providers()
        val e = expectFailure<SpeechFailure.Provider> { p.synthesize(config(p), "テスト", 1f, "test-key") }
        assertEquals(3, server.requests.size)
        assertTrue(e.retryable)
        assertEquals("OpenAI is limiting requests. Please wait a little, then try again.", e.message)
    }

    @Test fun serverErrorThenSuccessRecovers() = runBlocking {
        var n = 0
        server.handler = { if (n++ == 0) MockProviderServer.Reply(503) else MockProviderServer.Reply(body = TestAudio.pcm(), contentType = "audio/pcm") }
        val p = server.providers()
        TestAudio.assertWav(p.synthesize(config(p), "テスト", 1f, "test-key"), 24000, 2400)
        assertEquals(2, server.requests.size)
    }

    @Test fun persistentServerErrorIsRetryableProviderFailure() {
        server.handler = { MockProviderServer.Reply(500, "trace secret-body".toByteArray(), "text/plain") }
        val p = server.providers()
        val e = expectFailure<SpeechFailure.Provider> { p.synthesize(config(p), "テスト", 1f, "test-key") }
        assertEquals("OpenAI is having problems (error 500). Please try again later.", e.message)
        assertTrue(e.retryable)
        assertEquals(3, server.requests.size)
    }

    @Test fun notFoundAndBadRequestPointAtSettings() {
        val p = server.providers()
        server.handler = { MockProviderServer.Reply(404) }
        val nf = expectFailure<SpeechFailure.Provider> { p.synthesize(config(p), "テスト", 1f, "test-key") }
        assertEquals("OpenAI could not find that model, voice or address. Check your settings in Voice providers.", nf.message)
        server.handler = { MockProviderServer.Reply(400) }
        val br = expectFailure<SpeechFailure.Provider> { p.synthesize(config(p), "テスト", 1f, "test-key") }
        assertEquals("OpenAI could not use this request (error 400). Check the voice and model in Voice providers.", br.message)
        assertFalse(br.retryable)
    }

    @Test fun slowProviderTimesOut() {
        server.handler = { MockProviderServer.Reply(body = TestAudio.pcm(), contentType = "audio/pcm", delayMs = 3000) }
        val p = server.providers(timeouts = ProviderTimeouts(synthesisMs = 300, queryMs = 300, speakersMs = 300))
        val started = System.nanoTime()
        val e = expectFailure<SpeechFailure.Timeout> { p.synthesize(config(p), "テスト", 1f, "test-key") }
        assertEquals("OpenAI took too long to respond. Please try again.", e.message)
        assertTrue("timed out promptly", (System.nanoTime() - started) / 1_000_000 < 2500)
    }

    @Test fun unreachableCloudProviderIsRetryable() {
        val closed = MockProviderServer().let { val b = it.base; it.close(); b }
        val p = SpeechProviders(UrlConnectionTransport(), ProviderEndpoints(openai = closed), retryDelaysMs = listOf(1, 1))
        val e = expectFailure<SpeechFailure.Provider> { p.synthesize(config(p), "テスト", 1f, "test-key") }
        assertEquals("Could not connect to OpenAI. Check your internet connection, then try again.", e.message)
        assertTrue(e.retryable)
    }

    @Test fun cleartextBlockedByAndroidIsExplained() {
        val blocked = object : HttpTransport {
            override suspend fun execute(request: HttpRequest): HttpResponse = throw UnknownServiceException("CLEARTEXT communication not permitted")
        }
        val p = SpeechProviders(blocked, retryDelaysMs = emptyList())
        val e = expectFailure<SpeechFailure.Provider> { p.synthesize(VoiceConfig(ProviderId.VOICEVOX, "http://127.0.0.1:50021", "native", "1", Lang.JA), "テスト", 1f, null) }
        assertTrue(e.message!!.startsWith("Android blocked the unencrypted connection to VOICEVOX."))
        assertFalse(e.retryable)
    }

    @Test fun missingKeyFailsWithoutAnyRequest() {
        val p = server.providers()
        for (provider in listOf(ProviderId.GEMINI, ProviderId.OPENAI, ProviderId.AZURE, ProviderId.ELEVEN)) {
            val c = runBlocking { p.resolve(provider, ProviderSettings(elevenVoiceId = "v"), Lang.JA) }
            for (key in listOf(null, "", "   ")) {
                val e = expectFailure<SpeechFailure.Provider> { p.synthesize(c, "テスト", 1f, key) }
                assertEquals("Add your ${provider.label} API key in Voice providers first.", e.message)
            }
        }
        assertTrue(server.requests.isEmpty())
    }

    @Test fun keysAreTrimmedBeforeSending() = runBlocking {
        server.handler = { MockProviderServer.Reply(body = TestAudio.pcm(), contentType = "audio/pcm") }
        val p = server.providers()
        p.synthesize(config(p), "テスト", 1f, "  test-key\n")
        assertEquals("Bearer test-key", server.requests.single().header("authorization"))
    }

    @Test fun oversizedReplyIsRefused() {
        server.handler = { MockProviderServer.Reply(body = TestAudio.pcm(24000), contentType = "audio/pcm") }
        val p = server.providers(maxBytes = 10_000)
        expectFailure<SpeechFailure.CorruptAudio> { p.synthesize(config(p), "テスト", 1f, "test-key") }
    }

    @Test fun emptyAndOverlongTextAreRefusedLocally() {
        val p = server.providers()
        expectFailure<SpeechFailure.CorruptAudio> { p.synthesize(config(p), "  ", 1f, "test-key") }
        expectFailure<SpeechFailure.Provider> { p.synthesize(config(p), "あ".repeat(2001), 1f, "test-key") }
        assertTrue(server.requests.isEmpty())
    }

    @Test fun cancellingARenderClosesTheConnectionPromptly() = runBlocking {
        server.handler = { MockProviderServer.Reply(body = TestAudio.pcm(), contentType = "audio/pcm", delayMs = 10_000) }
        val p = server.providers()
        val c = config(p)
        val job = launch(Dispatchers.Default) { p.synthesize(c, "テスト", 1f, "test-key") }
        while (server.requests.isEmpty()) delay(10)
        val started = System.nanoTime()
        job.cancel()
        withTimeout(3000) { job.join() }
        assertTrue((System.nanoTime() - started) / 1_000_000 < 3000)
    }

    @Test fun cloudEndpointsMustBeHttps() {
        val e = runCatching { ProviderEndpoints(openai = "http://api.example.com") }.exceptionOrNull()
        assertTrue(e is IllegalArgumentException)
        ProviderEndpoints() // production defaults are valid
    }

    @Test fun cacheKeyCoversEveryVoiceChoice() {
        val base = openai.cacheKey("テスト", 0.9f)
        assertTrue(base.contains("|openai|") && base.contains("|gpt-4o-mini-tts|") && base.contains("|coral|") && base.contains("|ja-JP|") && base.contains("|0.90|") && base.contains("|wav16|"))
        assertNotEquals(base, openai.copy(voice = "nova").cacheKey("テスト", 0.9f))
        assertNotEquals(base, openai.copy(model = "tts-1").cacheKey("テスト", 0.9f))
        assertNotEquals(base, openai.copy(lang = Lang.EN).cacheKey("テスト", 0.9f))
        assertNotEquals(base, openai.copy(endpoint = "x").cacheKey("テスト", 0.9f))
        assertNotEquals(base, openai.cacheKey("テスト", 1.0f))
        assertNotEquals(base, openai.copy(provider = ProviderId.GEMINI).cacheKey("テスト", 0.9f))
    }

    @Test fun uriEncodingMatchesJavaScript() {
        assertEquals("a%20b!'()*~%26%3D%2F%E6%97%A5%E6%9C%AC", encodeUriComponent("a b!'()*~&=/日本"))
    }

    @Test fun providerIdsMatchTheWebSetting() {
        assertEquals(listOf("gemini", "aivis", "voicevox", "azure", "openai", "eleven"), ProviderId.entries.map { it.web })
        assertEquals(null, ProviderId.fromWeb("browser"))
        assertEquals(ProviderId.ELEVEN, ProviderId.fromWeb("eleven"))
    }
}
