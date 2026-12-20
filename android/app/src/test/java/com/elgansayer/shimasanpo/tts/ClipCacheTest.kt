package com.elgansayer.shimasanpo.tts

import com.elgansayer.shimasanpo.core.audio.Wav
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ClipCacheTest {
    @get:Rule val tmp = TemporaryFolder()

    private var clock = 1_700_000_000_000L

    /** Publishes a valid 16-bit mono WAV of silence, each one a second newer than the last. */
    private fun ClipCache.add(key: String, dataBytes: Int = 10_000) {
        val f = newTempFile()
        f.writeBytes(Wav.header(22_050, 1, dataBytes.toLong()) + ByteArray(dataBytes))
        f.setLastModified(clock)
        clock += 1_000
        publish(key, f)
    }

    @Test fun keptClipsAreNeverEvictedOrClearedAndDoNotCountAgainstTheCap() {
        val dir = tmp.newFolder("speech")
        val cache = ClipCache(dir) { 25_000 }
        cache.add("a"); cache.keep("a")
        cache.add("b"); cache.add("c"); cache.add("d")
        // The cap holds two ordinary clips; the kept one is extra.
        assertTrue(cache.has("a"))
        assertEquals(2, listOf("b", "c", "d").count(cache::has))
        assertFalse("the oldest ordinary clip is evicted first", cache.has("b"))
        assertEquals(cache.fileFor("a").length(), cache.keptBytes())
        assertEquals(listOf("c", "d").sumOf { cache.fileFor(it).length() }, cache.sizeBytes())

        cache.clear()
        assertTrue(cache.has("a"))
        assertFalse(cache.has("c"))
        assertEquals(0L, cache.sizeBytes())

        // Kept clips survive a restart (the list is on disk).
        val again = ClipCache(dir) { 25_000 }
        again.add("e"); again.add("f"); again.add("g")
        assertTrue(again.has("a"))

        again.removeKept()
        assertFalse(again.has("a"))
        assertEquals(0L, again.keptBytes())
    }

    @Test fun keepingAnAlreadyCachedClipFreesItsRoomInTheCap() {
        val cache = ClipCache(tmp.newFolder("speech")) { 25_000 }
        cache.add("a"); cache.add("b")
        cache.keep("a"); cache.keep("b")
        cache.add("c"); cache.add("d")
        assertTrue(listOf("a", "b", "c", "d").all(cache::has))
    }

    @Test fun pinnedClipsStayWhenDownloadsAreRemoved() {
        val cache = ClipCache(tmp.newFolder("speech")) { 1_000_000 }
        cache.add("a"); cache.keep("a")
        cache.add("b"); cache.keep("b")
        cache.pin(setOf("b"))
        cache.removeKept()
        assertFalse(cache.has("a"))
        assertTrue("a clip queued for playback stays as ordinary cache", cache.has("b"))
        assertEquals(0L, cache.keptBytes())
    }
}
