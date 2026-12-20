package com.elgansayer.renshuuislands.core.providers

import com.elgansayer.renshuuislands.core.playback.SpeechFailure
import com.elgansayer.renshuuislands.core.walk.Lang
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** VOICEVOX and AivisSpeech against the loopback mock. */
class LocalVoiceServerTest {
    private val server = MockProviderServer()
    private val query = """{"accent_phrases":[],"speedScale":1.0,"pitchScale":0.0,"outputSamplingRate":24000}"""

    @After fun close() = server.close()

    private fun engineHandler(wav: ByteArray = TestAudio.wav(2400)): (MockProviderServer.Recorded) -> MockProviderServer.Reply = { r ->
        when (r.rawPath) {
            "/audio_query" -> MockProviderServer.Reply(body = query.toByteArray(), contentType = "application/json")
            "/synthesis" -> MockProviderServer.Reply(body = wav, contentType = "audio/wav")
            "/speakers" -> MockProviderServer.Reply(
                body = """[{"name":"A","styles":[{"id":888753760,"name":"normal"},{"id":888753761,"name":"happy"}]},{"name":"B","styles":[{"id":5,"name":"x"}]}]""".toByteArray(),
                contentType = "application/json",
            )
            else -> MockProviderServer.Reply(404)
        }
    }

    @Test fun voicevoxQueriesThenSynthesisesWithLearnerSpeed() = runBlocking {
        server.handler = engineHandler()
        val p = server.providers()
        val c = p.resolve(ProviderId.VOICEVOX, ProviderSettings(voicevoxUrl = server.base + "/", voicevoxSpeaker = "1"), Lang.JA)
        assertEquals(server.base, c.endpoint) // trailing slash removed, as safeEndpoint does
        TestAudio.assertWav(p.synthesize(c, "こんにちは 世界", 0.9f, null), 24000, 2400)

        assertEquals(2, server.requests.size)
        val q = server.requests[0]
        assertEquals("POST", q.method)
        assertEquals("/audio_query", q.rawPath)
        assertEquals("speaker=1&text=%E3%81%93%E3%82%93%E3%81%AB%E3%81%A1%E3%81%AF%20%E4%B8%96%E7%95%8C", q.rawQuery)
        assertEquals(0, q.body.size)
        assertNull("no key is sent to a local server", q.header("authorization"))

        val s = server.requests[1]
        assertEquals("POST", s.method)
        assertEquals("/synthesis", s.rawPath)
        assertEquals("speaker=1", s.rawQuery)
        assertTrue(s.header("content-type")!!.startsWith("application/json"))
        val body = s.json()
        assertEquals("0.9", body["speedScale"]!!.jsonPrimitive.content)
        assertEquals("24000", body["outputSamplingRate"]!!.jsonPrimitive.content) // the rest of the query is sent back unchanged
    }

    @Test fun aivisWithoutSpeakerUsesTheFirstStyleAndRemembersIt() = runBlocking {
        server.handler = engineHandler(TestAudio.wav(4410, 44100))
        val p = server.providers()
        val settings = ProviderSettings(aivisUrl = server.base, aivisSpeaker = "")
        val c = p.resolve(ProviderId.AIVIS, settings, Lang.JA)
        assertEquals("888753760", c.voice)
        assertEquals("/speakers", server.requests.single().rawPath)
        assertEquals("GET", server.requests.single().method)
        TestAudio.assertWav(p.synthesize(c, "テスト", 1f, null), 44100, 4410)
        assertEquals("speaker=888753760", server.requests.last().rawQuery)
        server.requests.clear()
        p.resolve(ProviderId.AIVIS, settings, Lang.JA)
        assertTrue("speakers are not fetched again for the same address", server.requests.isEmpty())
    }

    @Test fun speakersAreListedPerStyle() = runBlocking {
        server.handler = engineHandler()
        val list = server.providers().localSpeakers(ProviderId.VOICEVOX, server.base)
        assertEquals(listOf("888753760", "888753761", "5"), list.map { it.id })
        assertEquals("happy", list[1].style)
    }

    @Test fun emptySpeakerListMeansNoVoiceInstalled() {
        server.handler = { MockProviderServer.Reply(body = "[]".toByteArray(), contentType = "application/json") }
        val p = server.providers()
        val e = expectFailure<SpeechFailure.VoiceMissing> { p.resolve(ProviderId.AIVIS, ProviderSettings(aivisUrl = server.base), Lang.JA) }
        assertEquals("Install a voice in AivisSpeech first.", e.message)
    }

    @Test fun englishIsRefusedWithoutAnyRequest() {
        val p = server.providers()
        val e = expectFailure<SpeechFailure.VoiceMissing> { p.resolve(ProviderId.VOICEVOX, ProviderSettings(voicevoxUrl = server.base), Lang.EN) }
        assertEquals(Lang.EN, e.lang)
        assertTrue(server.requests.isEmpty())
        assertTrue(!p.supports(ProviderId.VOICEVOX, Lang.EN) && p.supports(ProviderId.VOICEVOX, Lang.JA))
    }

    @Test fun onlyLoopbackAddressesAreAccepted() {
        val p = server.providers()
        for (bad in listOf("http://192.168.1.5:50021", "http://user:pw@127.0.0.1:50021", "ftp://127.0.0.1", "not a url", "https://example.com")) {
            expectFailure<SpeechFailure.Provider> { p.resolve(ProviderId.VOICEVOX, ProviderSettings(voicevoxUrl = bad, voicevoxSpeaker = "1"), Lang.JA) }
        }
        assertTrue(server.requests.isEmpty())
        assertEquals("http://localhost:50021/engine", LocalEndpoint.normalise("http://localhost:50021/engine//?x=1#y"))
        assertEquals("http://[::1]:10101", LocalEndpoint.normalise("http://[::1]:10101/"))
    }

    @Test fun nonNumericSpeakerIsRefused() {
        val p = server.providers()
        val e = expectFailure<SpeechFailure.Provider> { p.resolve(ProviderId.VOICEVOX, ProviderSettings(voicevoxUrl = server.base, voicevoxSpeaker = "abc"), Lang.JA) }
        assertEquals("Choose a valid VOICEVOX speaker in Voice providers.", e.message)
    }

    @Test fun corruptSynthesisIsCorruptAudio() {
        server.handler = engineHandler("not audio at all".toByteArray())
        val p = server.providers()
        expectFailure<SpeechFailure.CorruptAudio> {
            p.synthesize(p.resolve(ProviderId.VOICEVOX, ProviderSettings(voicevoxUrl = server.base, voicevoxSpeaker = "1"), Lang.JA), "テスト", 1f, null)
        }
    }

    @Test fun stoppedServerSaysWhereItLooked() {
        val closed = MockProviderServer().let { val b = it.base; it.close(); b }
        val p = server.providers()
        val e = expectFailure<SpeechFailure.Provider> {
            p.synthesize(VoiceConfig(ProviderId.VOICEVOX, closed, "native", "1", Lang.JA), "テスト", 1f, null)
        }
        assertTrue(e.retryable)
        assertEquals("Could not connect to VOICEVOX at $closed. Check that the server is running on this phone.", e.message)
    }
}
