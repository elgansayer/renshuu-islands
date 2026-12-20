package com.elgansayer.shimasanpo.tts

import com.elgansayer.shimasanpo.core.audio.Wav
import com.elgansayer.shimasanpo.core.audio.WavInfo
import java.io.File
import java.security.MessageDigest
import java.util.UUID

/**
 * Disk cache of synthesised speech. Keys cover text, language, provider, engine and its version,
 * voice, speed and format. Files are published atomically (temp file then rename) and files
 * queued for playback are pinned so eviction never removes them.
 *
 * Clips the learner downloaded for offline use are kept: they are listed in [KEPT_FILE], never
 * evicted, never counted against the size cap and survive [clear]. Only [removeKept] drops them.
 */
class ClipCache(private val dir: File, private val capBytes: () -> Long) {
    @Volatile private var pinned: Set<String> = emptySet()
    private val lock = Any()
    private val keptFile = File(dir, KEPT_FILE)
    /** Digests of kept clips; loaded on first use. Guarded by [lock]. */
    private var keptSet: MutableSet<String>? = null
    /**
     * Bytes of clips that are not kept, as of the last [trim] plus later publishes; -1 until the
     * first trim. It lets [publish] skip listing the directory (tens of thousands of kept files
     * during a download) while the cache is under its cap. Guarded by [lock].
     */
    private var evictable = -1L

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

    /** True when a clip for [key] is on disk (not checked for corruption; [lookup] does that). */
    fun has(key: String): Boolean = fileFor(key).exists()

    fun newTempFile(): File = File(dir, "${UUID.randomUUID()}.part")

    /** Validates and atomically publishes [tmp] under [key]. Throws [Wav.Invalid] for bad audio. */
    fun publish(key: String, tmp: File): Pair<File, WavInfo> {
        val info = try { Wav.inspect(tmp) } catch (e: Wav.Invalid) { tmp.delete(); throw e }
        val target = fileFor(key)
        val over = synchronized(lock) {
            if (!tmp.renameTo(target)) { target.delete(); check(tmp.renameTo(target)) { "could not publish audio" } }
            if (evictable >= 0) evictable += target.length()
            evictable < 0 || evictable > capBytes()
        }
        if (over) trim()
        return target to info
    }

    fun pin(keys: Set<String>) { pinned = keys.map(::digest).toSet() }

    /** Keeps the clip for [key] for offline use: eviction and [clear] leave it alone. */
    fun keep(key: String) = synchronized(lock) {
        val d = digest(key)
        if (kept().add(d)) {
            keptFile.appendText(d + "\n")
            if (evictable >= 0) evictable -= fileFor(key).length()
        }
    }

    /**
     * Free space for the small "almost out of storage" floor before rendering. Plain usable space is
     * the conservative choice here: it never counts other apps' clearable caches as free.
     */
    @android.annotation.SuppressLint("UsableSpace")
    fun usableBytes(): Long = dir.usableSpace

    /** Bytes of ordinary cached clips (the part the size cap applies to). */
    fun sizeBytes(): Long = synchronized(lock) { clips().filter { it.nameWithoutExtension !in kept() }.sumOf { it.length() } }

    /** Bytes of clips downloaded for offline use. */
    fun keptBytes(): Long = synchronized(lock) { clips().filter { it.nameWithoutExtension in kept() }.sumOf { it.length() } }

    fun count(): Int = clips().size

    /** Evicts least recently used clips beyond the cap, never pinned or kept ones. */
    fun trim(extraNeeded: Long = 0) = synchronized(lock) {
        val kept = kept()
        val files = clips().filter { it.nameWithoutExtension !in kept }.sortedBy { it.lastModified() }
        var total = files.sumOf { it.length() }
        val cap = capBytes()
        for (f in files) {
            if (total + extraNeeded <= cap) break
            if (f.nameWithoutExtension in pinned) continue
            total -= f.length()
            f.delete()
        }
        evictable = total
    }

    /** Clears every cached clip that is neither queued for playback nor downloaded for offline use. */
    fun clear() = synchronized(lock) {
        val kept = kept()
        dir.listFiles { f -> f.name.endsWith(".wav") || f.name.endsWith(".part") }?.forEach { f ->
            if (f.nameWithoutExtension !in pinned && f.nameWithoutExtension !in kept) f.delete()
        }
        evictable = -1
    }

    /** Deletes the downloaded clips; ones queued for playback stay as ordinary cache. */
    fun removeKept() = synchronized(lock) {
        val kept = kept()
        clips().forEach { f -> if (f.nameWithoutExtension in kept && f.nameWithoutExtension !in pinned) f.delete() }
        kept.clear()
        keptFile.delete()
        trim()
    }

    private fun clips(): List<File> = dir.listFiles { f -> f.name.endsWith(".wav") }?.toList() ?: emptyList()

    /** Must hold [lock]. A torn last line from a crash matches no clip, so it is harmless. */
    private fun kept(): MutableSet<String> = keptSet ?: HashSet<String>().also { set ->
        if (keptFile.exists()) keptFile.forEachLine { if (it.length == DIGEST_LENGTH) set += it }
        keptSet = set
    }

    companion object {
        private const val KEPT_FILE = "kept.txt"
        private const val DIGEST_LENGTH = 40
        fun digest(key: String): String = MessageDigest.getInstance("SHA-256").digest(key.toByteArray()).joinToString("") { "%02x".format(it) }.take(DIGEST_LENGTH)
    }
}
