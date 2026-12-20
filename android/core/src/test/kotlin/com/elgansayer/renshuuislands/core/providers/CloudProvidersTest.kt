package com.elgansayer.renshuuislands.core.providers

import com.elgansayer.renshuuislands.core.playback.SpeechFailure
import com.elgansayer.renshuuislands.core.walk.Lang
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** OpenAI, ElevenLabs and Azure against the loopback mock. */
class CloudProvidersTest {
    private val server = MockProviderServer()

    @After fun close() = server.close()

    // ---- OpenAI ----

    @Test fun openAiSendsBearerKeyAndAsksForRawPcm() = runBlocking {
        server.handler = { MockProviderServer.Reply(body = TestAudio.pcm(4800), contentType = "audio/pcm") }
        val p = server.providers()
        val c = p.resolve(ProviderId.OPENAI, ProviderSettings(openaiModel = "gpt-4o-mini-tts", openaiVoice = "coral"), Lang.JA)
        val audio = p.synthesize(c, "おはよう ございます。", 1.0f, "test-key")
        TestAudio.assertWav(audio, 24000, 4800)

        val r = server.requests.single()
        assertEquals("POST", r.method)
        assertEquals("/v1/audio/speech", r.rawPath)
        assertNull(r.rawQuery)
        assertEquals("Bearer test-key", r.header("authorization"))
        assertTrue(r.header("content-type")!!.startsWith("application/json"))
        val body = r.json()
        assertEquals("gpt-4o-mini-tts", body["model"]!!.jsonPrimitive.content)
        assertEquals("coral", body["voice"]!!.jsonPrimitive.content)
        assertEquals("おはよう ございます。", body["input"]!!.jsonPrimitive.content)
        assertEquals("pcm", body["response_format"]!!.jsonPrimitive.content)
        assertEquals(
            "Speak in clear natural standard Japanese with Tokyo pronunciation. Read the text exactly; do not translate it.",
            body["instructions"]!!.jsonPrimitive.content,
        )
        assertFalse("speed 1 is not sent", body.containsKey("speed"))
        assertFalse(r.text().contains("test-key"))
    }

    @Test fun openAiOlderModelsGetNoInstructionsAndSpeedIsSent() = runBlocking {
        server.handler = { MockProviderServer.Reply(body = TestAudio.pcm(), contentType = "audio/pcm") }
        val p = server.providers()
        val c = p.resolve(ProviderId.OPENAI, ProviderSettings(openaiModel = "tts-1"), Lang.EN)
        assertEquals("nova", c.voice) // engine.js default when no voice is set
        p.synthesize(c, "Good morning.", 0.9f, "test-key")
        val body = server.requests.single().json()
        assertFalse(body.containsKey("instructions"))
        assertEquals("0.9", body["speed"]!!.jsonPrimitive.content)
    }

    @Test fun openAiJsonInsteadOfAudioIsCorruptAudio() {
        server.handler = { MockProviderServer.Reply(body = """{"error":"x"}""".toByteArray(), contentType = "application/json") }
        val p = server.providers()
        expectFailure<SpeechFailure.CorruptAudio> { p.synthesize(p.resolve(ProviderId.OPENAI, ProviderSettings(), Lang.JA), "テスト", 1f, "test-key") }
    }

    @Test fun openAiEmptyBodyIsCorruptAudio() {
        server.handler = { MockProviderServer.Reply(body = ByteArray(0), contentType = "audio/pcm") }
        val p = server.providers()
        val e = expectFailure<SpeechFailure.CorruptAudio> { p.synthesize(p.resolve(ProviderId.OPENAI, ProviderSettings(), Lang.JA), "テスト", 1f, "test-key") }
        assertTrue(e.message!!.startsWith("OpenAI returned no audio"))
    }

    // ---- ElevenLabs ----

    @Test fun elevenJapaneseUsesMultilingualV2AndPcmOutput() = runBlocking {
        server.handler = { MockProviderServer.Reply(body = TestAudio.pcm(2400), contentType = "audio/pcm") }
        val p = server.providers()
        val c = p.resolve(ProviderId.ELEVEN, ProviderSettings(elevenVoiceId = "voice id/1"), Lang.JA)
        TestAudio.assertWav(p.synthesize(c, "ありがとう", 1f, "test-key"), 24000, 2400)

        val r = server.requests.single()
        assertEquals("/v1/text-to-speech/voice%20id%2F1", r.rawPath)
        assertEquals("output_format=pcm_24000", r.rawQuery)
        assertEquals("test-key", r.header("xi-api-key"))
        assertNull(r.header("authorization"))
        val body = r.json()
        assertEquals("ありがとう", body["text"]!!.jsonPrimitive.content)
        assertEquals("eleven_multilingual_v2", body["model_id"]!!.jsonPrimitive.content)
        assertFalse(body.containsKey("language_code"))
        assertFalse(body.containsKey("voice_settings"))
    }

    @Test fun elevenEnglishUsesFlashWithLanguageCodeAndSpeed() = runBlocking {
        server.handler = { MockProviderServer.Reply(body = TestAudio.pcm(), contentType = "audio/pcm") }
        val p = server.providers()
        val c = p.resolve(ProviderId.ELEVEN, ProviderSettings(elevenVoiceId = "abc"), Lang.EN)
        p.synthesize(c, "Thank you.", 0.8f, "test-key")
        val body = server.requests.single().json()
        assertEquals("eleven_flash_v2_5", body["model_id"]!!.jsonPrimitive.content)
        assertEquals("en", body["language_code"]!!.jsonPrimitive.content)
        assertEquals("on", body["apply_text_normalization"]!!.jsonPrimitive.content)
        assertEquals("0.8", body["voice_settings"]!!.jsonObject["speed"]!!.jsonPrimitive.content)
    }

    @Test fun elevenWithoutVoiceIdFailsBeforeSending() {
        val p = server.providers()
        val e = expectFailure<SpeechFailure.Provider> { p.resolve(ProviderId.ELEVEN, ProviderSettings(), Lang.JA) }
        assertEquals("Add an ElevenLabs voice ID in Voice providers.", e.message)
        assertTrue(server.requests.isEmpty())
    }

    // ---- Azure ----

    @Test fun azureSendsSsmlWithKeyHeaderAndPcmFormat() = runBlocking {
        server.handler = { MockProviderServer.Reply(body = TestAudio.wav(2400), contentType = "audio/x-wav") }
        val p = server.providers()
        val c = p.resolve(ProviderId.AZURE, ProviderSettings(azureRegion = "japaneast", azureVoice = "ja-JP-NanamiNeural"), Lang.JA)
        TestAudio.assertWav(p.synthesize(c, "a <b> & \"c\" 'd'", 1f, "test-key"), 24000, 2400)

        val r = server.requests.single()
        assertEquals("POST", r.method)
        assertEquals("/japaneast/cognitiveservices/v1", r.rawPath)
        assertNull(r.rawQuery)
        assertEquals("test-key", r.header("ocp-apim-subscription-key"))
        assertEquals("application/ssml+xml", r.header("content-type"))
        assertEquals("riff-24khz-16bit-mono-pcm", r.header("x-microsoft-outputformat"))
        assertEquals(
            "<speak version=\"1.0\" xml:lang=\"ja-JP\"><voice name=\"ja-JP-NanamiNeural\">a &lt;b&gt; &amp; &quot;c&quot; &apos;d&apos;</voice></speak>",
            r.text(),
        )
    }

    @Test fun azureEnglishUsesSoniaAndProsodyRate() = runBlocking {
        server.handler = { MockProviderServer.Reply(body = TestAudio.wav(), contentType = "audio/x-wav") }
        val p = server.providers()
        val c = p.resolve(ProviderId.AZURE, ProviderSettings(), Lang.EN)
        assertEquals("en-GB-SoniaNeural", c.voice)
        p.synthesize(c, "Hello.", 0.9f, "test-key")
        assertEquals(
            "<speak version=\"1.0\" xml:lang=\"en-GB\"><voice name=\"en-GB-SoniaNeural\"><prosody rate=\"-10%\">Hello.</prosody></voice></speak>",
            server.requests.single().text(),
        )
    }

    @Test fun azureRejectsBadRegionAndWrongLanguageVoicesWithoutSending() {
        val p = server.providers()
        val region = expectFailure<SpeechFailure.Provider> { p.resolve(ProviderId.AZURE, ProviderSettings(azureRegion = "Japan East"), Lang.JA) }
        assertEquals("Enter a valid Azure region, such as japaneast.", region.message)
        val ja = expectFailure<SpeechFailure.VoiceMissing> { p.resolve(ProviderId.AZURE, ProviderSettings(azureVoice = "en-GB-SoniaNeural"), Lang.JA) }
        assertEquals(Lang.JA, ja.lang)
        val en = expectFailure<SpeechFailure.VoiceMissing> { p.resolve(ProviderId.AZURE, ProviderSettings(azureEnglishVoice = "ja-JP-KeitaNeural"), Lang.EN) }
        assertEquals(Lang.EN, en.lang)
        assertTrue(server.requests.isEmpty())
    }

    @Test fun azureCompressedReplyIsCorruptAudio() {
        server.handler = { MockProviderServer.Reply(body = ByteArray(2000) { 0x7f }, contentType = "audio/mpeg") }
        val p = server.providers()
        expectFailure<SpeechFailure.CorruptAudio> { p.synthesize(p.resolve(ProviderId.AZURE, ProviderSettings(), Lang.JA), "テスト", 1f, "test-key") }
    }

    @Test fun azureNonPcmWavIsCorruptAudio() {
        // 8-bit WAV: a valid RIFF file in a layout this app does not play.
        val wav = TestAudio.wav(2400).copyOf().also { it[34] = 8 }
        server.handler = { MockProviderServer.Reply(body = wav, contentType = "audio/x-wav") }
        val p = server.providers()
        val e = expectFailure<SpeechFailure.CorruptAudio> { p.synthesize(p.resolve(ProviderId.AZURE, ProviderSettings(), Lang.JA), "テスト", 1f, "test-key") }
        assertTrue(e.message!!.contains("cannot play"))
    }
}
