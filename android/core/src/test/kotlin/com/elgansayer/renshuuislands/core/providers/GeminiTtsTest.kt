package com.elgansayer.renshuuislands.core.providers

import com.elgansayer.renshuuislands.core.audio.Wav
import com.elgansayer.renshuuislands.core.playback.SpeechFailure
import com.elgansayer.renshuuislands.core.walk.Lang
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Base64

class GeminiTtsTest {
    private val server = MockProviderServer()
    private val b64 = Base64.getEncoder()

    @After fun close() = server.close()

    private fun interactionsReply(data: ByteArray, mime: String, rate: Int? = null) = MockProviderServer.Reply(
        body = """{"id":"x","steps":[{"type":"thought","content":[]},{"type":"model_output","content":[
            {"type":"text","text":"ok"},
            {"type":"audio","data":"${b64.encodeToString(data)}","mime_type":"$mime"${rate?.let { ",\"sample_rate\":$it" } ?: ""}}]}]}""".toByteArray(),
        contentType = "application/json",
    )

    @Test fun defaultModelUsesInteractionsWithKeyHeaderAndDecodesPcm() = runBlocking {
        server.handler = { interactionsReply(TestAudio.pcm(2400), "audio/pcm", 24000) }
        val p = server.providers()
        val c = p.resolve(ProviderId.GEMINI, ProviderSettings(geminiVoice = "Kore"), Lang.JA)
        assertEquals("gemini-3.8-flash-tts", c.model)
        val audio = p.synthesize(c, "きょうは いい てんき です。", 1.0f, "test-key")
        TestAudio.assertWav(audio, 24000, 2400)

        val r = server.requests.single()
        assertEquals("POST", r.method)
        assertEquals("/v1beta/interactions", r.rawPath)
        assertNull("the key must never be in the URL", r.rawQuery)
        assertEquals("test-key", r.header("x-goog-api-key"))
        assertEquals("2026-05-20", r.header("api-revision"))
        assertTrue(r.header("content-type")!!.startsWith("application/json"))
        assertNull(r.header("authorization"))
        val body = r.json()
        assertEquals("gemini-3.8-flash-tts", body["model"]!!.jsonPrimitive.content)
        assertEquals("false", body["store"]!!.jsonPrimitive.content)
        val input = body["input"]!!.jsonArray[0].jsonObject
        assertEquals("user_input", input["type"]!!.jsonPrimitive.content)
        val part = input["content"]!!.jsonArray[0].jsonObject
        assertEquals("text", part["type"]!!.jsonPrimitive.content)
        assertEquals("きょうは いい てんき です。", part["text"]!!.jsonPrimitive.content)
        val note = part["annotations"]!!.jsonArray[0].jsonObject
        assertEquals("speech_metadata", note["type"]!!.jsonPrimitive.content)
        assertEquals("Use clear natural standard Japanese with Tokyo pronunciation. Read the text exactly; do not translate it.", note["style"]!!.jsonPrimitive.content)
        assertEquals("audio", body["response_format"]!!.jsonObject["type"]!!.jsonPrimitive.content)
        assertEquals("audio/wav", body["response_format"]!!.jsonObject["mime_type"]!!.jsonPrimitive.content)
        assertEquals("Kore", body["generation_config"]!!.jsonObject["speech_config"]!!.jsonArray[0].jsonObject["voice"]!!.jsonPrimitive.content)
        assertFalse(r.text().contains("test-key"))
    }

    @Test fun wavReplyWithPlaceholderSizesAndExtraChunksIsRewritten() = runBlocking {
        // Streaming-style WAV: RIFF size and data size left as 0xFFFFFFFF, plus a LIST chunk.
        val pcm = TestAudio.pcm(1200)
        val head = ByteBuffer.allocate(12 + 24 + 8 + 4 + 8).order(ByteOrder.LITTLE_ENDIAN)
        head.put("RIFF".toByteArray()).putInt(-1).put("WAVE".toByteArray())
        head.put("fmt ".toByteArray()).putInt(16).putShort(1).putShort(1).putInt(24000).putInt(48000).putShort(2).putShort(16)
        head.put("LIST".toByteArray()).putInt(4).put("INFO".toByteArray())
        head.put("data".toByteArray()).putInt(-1)
        server.handler = { interactionsReply(head.array() + pcm, "audio/wav") }
        val p = server.providers()
        val audio = p.synthesize(p.resolve(ProviderId.GEMINI, ProviderSettings(), Lang.JA), "テスト", 1f, "test-key")
        TestAudio.assertWav(audio, 24000, 1200)
        val f = java.io.File.createTempFile("gemini", ".wav")
        try { f.writeBytes(audio.wav); assertEquals(50L, Wav.inspect(f).durationMs) } finally { f.delete() }
    }

    @Test fun legacyModelUsesGenerateContentAndL16Rate() = runBlocking {
        server.handler = {
            MockProviderServer.Reply(
                body = """{"candidates":[{"content":{"parts":[{"inlineData":{"mimeType":"audio/L16;codec=pcm;rate=16000","data":"${b64.encodeToString(TestAudio.pcm(1600, 16000))}"}}]}}]}""".toByteArray(),
                contentType = "application/json",
            )
        }
        val p = server.providers()
        val c = p.resolve(ProviderId.GEMINI, ProviderSettings(geminiModel = "gemini-2.5-flash-preview-tts", geminiVoice = "Puck"), Lang.JA)
        val audio = p.synthesize(c, "こんにちは", 1f, "test-key")
        TestAudio.assertWav(audio, 16000, 1600)

        val r = server.requests.single()
        assertEquals("/v1beta/models/gemini-2.5-flash-preview-tts:generateContent", r.rawPath)
        assertNull(r.rawQuery)
        assertEquals("test-key", r.header("x-goog-api-key"))
        assertNull("legacy requests carry no Api-Revision", r.header("api-revision"))
        val body = r.json()
        assertEquals(
            "Read the following text in clear natural standard Japanese with Tokyo pronunciation. Speak only the text: こんにちは",
            body["contents"]!!.jsonArray[0].jsonObject["parts"]!!.jsonArray[0].jsonObject["text"]!!.jsonPrimitive.content,
        )
        val gen = body["generationConfig"]!!.jsonObject
        assertEquals("AUDIO", gen["responseModalities"]!!.jsonArray[0].jsonPrimitive.content)
        assertEquals("Puck", gen["speechConfig"]!!.jsonObject["voiceConfig"]!!.jsonObject["prebuiltVoiceConfig"]!!.jsonObject["voiceName"]!!.jsonPrimitive.content)
    }

    @Test fun englishLinesAskForBritishEnglishAndTheLearnersPace() = runBlocking {
        server.handler = { interactionsReply(TestAudio.pcm(), "audio/l16", 24000) }
        val p = server.providers()
        val c = p.resolve(ProviderId.GEMINI, ProviderSettings(geminiVoice = "Kore", geminiEnglishVoice = "Aoede"), Lang.EN)
        assertEquals("Aoede", c.voice)
        p.synthesize(c, "It is a fine day.", 0.9f, "test-key")
        val note = server.requests.single().json()["input"]!!.jsonArray[0].jsonObject["content"]!!.jsonArray[0].jsonObject["annotations"]!!.jsonArray[0].jsonObject
        assertEquals(
            "Use clear natural British English. Read the text exactly; do not translate it. Speak at 90% of a normal speaking pace.",
            note["style"]!!.jsonPrimitive.content,
        )
    }

    @Test fun replyWithoutAudioIsCorruptAudio() {
        server.handler = { MockProviderServer.Reply(body = """{"steps":[{"type":"model_output","content":[{"type":"text","text":"no"}]}]}""".toByteArray(), contentType = "application/json") }
        val p = server.providers()
        val e = expectFailure<SpeechFailure.CorruptAudio> { p.synthesize(p.resolve(ProviderId.GEMINI, ProviderSettings(), Lang.JA), "テスト", 1f, "test-key") }
        assertEquals("Gemini returned no audio. Please try again.", e.message)
    }

    @Test fun unreadableJsonIsCorruptAudio() {
        server.handler = { MockProviderServer.Reply(body = "<html>oops</html>".toByteArray(), contentType = "text/html") }
        val p = server.providers()
        expectFailure<SpeechFailure.CorruptAudio> { p.synthesize(p.resolve(ProviderId.GEMINI, ProviderSettings(), Lang.JA), "テスト", 1f, "test-key") }
    }

    @Test fun compressedAudioIsRefused() {
        server.handler = { interactionsReply(ByteArray(3000) { 0x55 }, "audio/mpeg") }
        val p = server.providers()
        val e = expectFailure<SpeechFailure.CorruptAudio> { p.synthesize(p.resolve(ProviderId.GEMINI, ProviderSettings(), Lang.JA), "テスト", 1f, "test-key") }
        assertTrue(e.message!!.contains("compressed audio"))
    }

    @Test fun corruptWavInsideJsonIsCorruptAudio() {
        server.handler = { interactionsReply("RIFF\u0000\u0000\u0000\u0000WAVEjunkjunkjunk".toByteArray(), "audio/wav") }
        val p = server.providers()
        expectFailure<SpeechFailure.CorruptAudio> { p.synthesize(p.resolve(ProviderId.GEMINI, ProviderSettings(), Lang.JA), "テスト", 1f, "test-key") }
    }
}
