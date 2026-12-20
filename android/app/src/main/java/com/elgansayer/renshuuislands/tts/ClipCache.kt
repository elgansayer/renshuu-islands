package com.elgansayer.renshuuislands.tts

import com.elgansayer.renshuuislands.core.audio.Wav
import com.elgansayer.renshuuislands.core.audio.WavInfo
import java.io.File
import java.security.MessageDigest
import java.util.UUID

/**
 * Bounded disk cache of synthesised speech. Keys cover text, language, provider, engine and its
 * version, voice, speed and format. Files are published atomically (temp file then rename) and
 * files queued for playback are pinned so eviction never removes them.
 */
class ClipCache(private val dir: File, private val capBytes: () -> Long) {
    @Volatile private var pinned: Set<String> = emptySet()
    private val lock = Any()

    init { dir.mkdirs(); dir.listFiles { f -> f.name.endsWith(".part") }?.forEach { it.delete() } }

    fun fileFor(key: String): File = File(dir, digest(key) + ".wav")

    fun lookup(key: String): Pair<File, WavInfo>? {
        val f = fileFor(key)
        if (!f.exists()) return null
        return try {
            val info = Wav.inspect(f)
            f.setLastModified(System.currentTimeMillis())
            f to info
        } catch (_: Wav.Invalid) {
            f.delete() // corrupt entry: never play it, synthesise again
            null
        }
    }

    fun newTempFile(): File = File(dir, "${UUID.randomUUID()}.part")

    /** Validates and atomically publishes [tmp] under [key]. Throws [Wav.Invalid] for bad audio. */
    fun publish(key: String, tmp: File): Pair<File, WavInfo> {
        val info = try { Wav.inspect(tmp) } catch (e: Wav.Invalid) { tmp.delete(); throw e }
        val target = fileFor(key)
        synchronized(lock) {
            if (!tmp.renameTo(target)) { target.delete(); check(tmp.renameTo(target)) { "could not publish audio" } }
        }
        trim()
        return target to info
    }

    fun pin(keys: Set<String>) { pinned = keys.map(::digest).toSet() }

    /**
     * Free space for the small "almost out of storage" floor before rendering. Plain usable space is
     * the conservative choice here: it never counts other apps' clearable caches as free.
     */
    @android.annotation.SuppressLint("UsableSpace")
    fun usableBytes(): Long = dir.usableSpace

    fun sizeBytes(): Long = dir.listFiles()?.sumOf { it.length() } ?: 0
    fun count(): Int = dir.listFiles { f -> f.name.endsWith(".wav") }?.size ?: 0

    /** Evicts least recently used files beyond the cap, never pinned ones. */
    fun trim(extraNeeded: Long = 0) = synchronized(lock) {
        val files = dir.listFiles { f -> f.name.endsWith(".wav") }?.sortedBy { it.lastModified() } ?: return
        var total = files.sumOf { it.length() }
        val cap = capBytes()
        for (f in files) {
            if (total + extraNeeded <= cap) break
            if (f.nameWithoutExtension in pinned) continue
            total -= f.length()
            f.delete()
        }
    }

    /** Clears everything not currently queued for playback. */
    fun clear() = synchronized(lock) {
        dir.listFiles()?.forEach { f -> if (f.nameWithoutExtension !in pinned) f.delete() }
    }

    companion object {
        fun digest(key: String): String = MessageDigest.getInstance("SHA-256").digest(key.toByteArray()).joinToString("") { "%02x".format(it) }.take(40)
    }
}
