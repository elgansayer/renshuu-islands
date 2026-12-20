package com.elgansayer.renshuuislands.core.audio

import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Parsed PCM WAV header. */
data class WavInfo(val sampleRate: Int, val channels: Int, val bitsPerSample: Int, val dataOffset: Long, val dataBytes: Long) {
    val bytesPerFrame: Int get() = channels * bitsPerSample / 8
    val frames: Long get() = if (bytesPerFrame == 0) 0 else dataBytes / bytesPerFrame
    val durationMs: Long get() = if (sampleRate == 0) 0 else frames * 1000 / sampleRate
}

object Wav {
    class Invalid(message: String) : Exception(message)

    /**
     * Validates a complete, decodable 16-bit PCM WAV file and returns its layout. Data length is
     * clamped to the bytes actually present (some engines leave a streaming placeholder size).
     */
    fun inspect(file: File): WavInfo {
        val length = file.length()
        if (length < 46) throw Invalid("audio file too short ($length bytes)")
        RandomAccessFile(file, "r").use { raf ->
            val head = ByteArray(minOf(length, 4096L).toInt())
            raf.readFully(head)
            val b = ByteBuffer.wrap(head).order(ByteOrder.LITTLE_ENDIAN)
            if (String(head, 0, 4, Charsets.US_ASCII) != "RIFF" || String(head, 8, 4, Charsets.US_ASCII) != "WAVE") throw Invalid("not a WAV file")
            var pos = 12
            var fmt: IntArray? = null
            while (pos + 8 <= head.size) {
                val id = String(head, pos, 4, Charsets.US_ASCII)
                val size = b.getInt(pos + 4).toLong() and 0xffffffffL
                val body = pos + 8
                if (id == "fmt ") {
                    if (body + 16 > head.size) throw Invalid("truncated fmt chunk")
                    val format = b.getShort(body).toInt() and 0xffff
                    val channels = b.getShort(body + 2).toInt()
                    val rate = b.getInt(body + 4)
                    val bits = b.getShort(body + 14).toInt()
                    if (format != 1 && format != 0xFFFE) throw Invalid("unsupported WAV encoding $format")
                    if (channels !in 1..2 || rate !in 8000..96000 || bits != 16) throw Invalid("unsupported PCM layout $channels/$rate/$bits")
                    fmt = intArrayOf(channels, rate, bits)
                } else if (id == "data") {
                    val f = fmt ?: throw Invalid("data before fmt")
                    val available = length - body
                    val data = if (size == 0L || size > available) available else size
                    val info = WavInfo(f[1], f[0], f[2], body.toLong(), data - data % (f[0] * 2))
                    if (info.frames < f[1] / 50) throw Invalid("audio shorter than 20 ms")
                    return info
                }
                pos = body + size.toInt() + (size.toInt() and 1)
            }
            throw Invalid("no data chunk")
        }
    }

    fun header(sampleRate: Int, channels: Int, dataBytes: Long): ByteArray {
        val b = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray()); b.putInt((36 + dataBytes).toInt()); b.put("WAVE".toByteArray())
        b.put("fmt ".toByteArray()); b.putInt(16); b.putShort(1); b.putShort(channels.toShort()); b.putInt(sampleRate)
        b.putInt(sampleRate * channels * 2); b.putShort((channels * 2).toShort()); b.putShort(16)
        b.put("data".toByteArray()); b.putInt(dataBytes.toInt())
        return b.array()
    }

    /** Reads PCM as mono 16-bit samples at [targetRate] (down-mix, linear resample). */
    fun readMono(file: File, info: WavInfo, targetRate: Int): ShortArray {
        val raw = ByteArray(info.dataBytes.toInt())
        RandomAccessFile(file, "r").use { it.seek(info.dataOffset); it.readFully(raw) }
        val bb = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN)
        val frames = info.frames.toInt()
        val mono = ShortArray(frames) { i ->
            if (info.channels == 1) bb.getShort(i * 2) else ((bb.getShort(i * 4) + bb.getShort(i * 4 + 2)) / 2).toShort()
        }
        return resample(mono, info.sampleRate, targetRate)
    }

    fun resample(input: ShortArray, from: Int, to: Int): ShortArray {
        if (from == to || input.isEmpty()) return input
        val outLen = (input.size.toLong() * to / from).toInt()
        return ShortArray(outLen) { i ->
            val pos = i.toDouble() * from / to
            val a = pos.toInt().coerceAtMost(input.size - 1)
            val b = (a + 1).coerceAtMost(input.size - 1)
            val t = pos - a
            (input[a] * (1 - t) + input[b] * t).toInt().toShort()
        }
    }

    /** Streams a finite lesson: clips and exact silences into one mono WAV. Returns duration ms. */
    fun writeLesson(out: OutputStream, rate: Int, parts: List<Pair<ShortArray?, Long>>): Long {
        var frames = 0L
        for ((pcm, silenceMs) in parts) frames += (pcm?.size ?: 0) + silenceMs * rate / 1000
        out.write(header(rate, 1, frames * 2))
        val buf = ByteBuffer.allocate(8192).order(ByteOrder.LITTLE_ENDIAN)
        fun flush() { out.write(buf.array(), 0, buf.position()); buf.clear() }
        for ((pcm, silenceMs) in parts) {
            pcm?.forEach { s -> if (buf.remaining() < 2) flush(); buf.putShort(s) }
            repeat((silenceMs * rate / 1000).toInt()) { if (buf.remaining() < 2) flush(); buf.putShort(0) }
        }
        flush()
        return frames * 1000 / rate
    }

    @Suppress("unused") private fun InputStream.skipFully(n: Long) { var left = n; while (left > 0) { val s = skip(left); if (s <= 0) break; left -= s } }
}
