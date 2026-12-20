package com.elgansayer.renshuuislands.core.providers

import com.elgansayer.renshuuislands.core.audio.Wav
import com.elgansayer.renshuuislands.core.playback.SpeechFailure
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** A provider clip as a canonical 16-bit PCM WAV file (44-byte header, exact sizes). */
class ProviderAudio(val wav: ByteArray, val sampleRate: Int, val channels: Int) {
    val frames: Long get() = (wav.size - 44L) / (channels * 2)
    val durationMs: Long get() = frames * 1000 / sampleRate
}

/** Turns provider replies into [ProviderAudio], with the same rules as `Wav.inspect`. */
object ProviderAudioDecoder {
    private val RATE = Regex("rate=(\\d+)", RegexOption.IGNORE_CASE)

    /** Sample rate from a MIME type such as `audio/L16;codec=pcm;rate=24000`. */
    fun rateFromMime(mime: String?): Int? = mime?.let { RATE.find(it)?.groupValues?.get(1)?.toIntOrNull() }

    /**
     * Wraps raw little-endian 16-bit PCM (OpenAI `pcm`, ElevenLabs `pcm_24000`, Gemini L16) in a
     * WAV header. A trailing half sample is dropped.
     */
    fun fromPcm16(pcm: ByteArray, rate: Int, channels: Int, who: String): ProviderAudio {
        if (rate !in 8000..96000 || channels !in 1..2) throw unplayable(who, "unsupported PCM layout")
        val usable = pcm.size - pcm.size % (channels * 2)
        if (usable <= 0) throw noAudio(who)
        if (usable / (channels * 2) < rate / 50) throw tooShort(who)
        val out = Wav.header(rate, channels, usable.toLong()) + pcm.copyOf(usable)
        return ProviderAudio(out, rate, channels)
    }

    /** Validates a WAV reply (16-bit PCM only) and rewrites it with an exact header. */
    fun fromWav(bytes: ByteArray, who: String): ProviderAudio {
        if (bytes.isEmpty()) throw noAudio(who)
        if (bytes.size < 12 || ascii(bytes, 0) != "RIFF" || ascii(bytes, 8) != "WAVE") throw unplayable(who, "not a WAV file")
        val b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        var pos = 12L
        var channels = 0
        var rate = 0
        // Chunk offsets are Long so a hostile chunk size cannot wrap the position.
        while (pos + 8 <= bytes.size) {
            val at = pos.toInt()
            val id = ascii(bytes, at)
            val size = b.getInt(at + 4).toLong() and 0xffffffffL
            val body = at + 8
            if (id == "fmt ") {
                if (body + 16 > bytes.size) throw unplayable(who, "truncated header")
                val format = b.getShort(body).toInt() and 0xffff
                channels = b.getShort(body + 2).toInt()
                rate = b.getInt(body + 4)
                val bits = b.getShort(body + 14).toInt()
                if (format != 1 && format != 0xFFFE) throw unplayable(who, "compressed audio")
                if (channels !in 1..2 || rate !in 8000..96000 || bits != 16) throw unplayable(who, "unsupported PCM layout")
            } else if (id == "data") {
                if (channels == 0) throw unplayable(who, "data before format")
                val available = (bytes.size - body).toLong()
                // Streaming encoders may leave a placeholder size (0 or 0xFFFFFFFF): use what arrived.
                val data = if (size == 0L || size > available) available else size
                return fromPcm16(bytes.copyOfRange(body, body + data.toInt()), rate, channels, who)
            }
            pos = body + size + (size and 1L)
        }
        throw unplayable(who, "no audio data")
    }

    private fun ascii(bytes: ByteArray, at: Int) = String(bytes, at, 4, Charsets.US_ASCII)

    fun noAudio(who: String) = SpeechFailure.CorruptAudio("$who returned no audio. Please try again, or try another voice.")
    private fun tooShort(who: String) = SpeechFailure.CorruptAudio("$who returned audio too short to play. Please try again.")
    private fun unplayable(who: String, why: String) = SpeechFailure.CorruptAudio("$who returned audio this app cannot play ($why).")
}
