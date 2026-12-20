package com.elgansayer.shimasanpo.core.offline

import com.elgansayer.shimasanpo.core.playback.RenderRequest
import com.elgansayer.shimasanpo.core.playback.RenderedClip
import com.elgansayer.shimasanpo.core.playback.SpeechFailure
import com.elgansayer.shimasanpo.core.walk.Lang
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.util.Collections

class OfflineDownloaderTest {
    private class FakeAudio(
        val cached: MutableSet<String> = Collections.synchronizedSet(HashSet()),
        val fail: (RenderRequest, Int) -> SpeechFailure? = { _, _ -> null },
    ) : OfflineAudio {
        val kept: MutableSet<String> = Collections.synchronizedSet(LinkedHashSet())
        val rendered: MutableList<String> = Collections.synchronizedList(ArrayList())
        private val attempts = HashMap<String, Int>()
        var voiceMissing: Lang? = null

        override suspend fun keys(lang: Lang, speed: Float): (String) -> String {
            if (lang == voiceMissing) throw SpeechFailure.VoiceMissing(lang, "No voice.")
            return { text -> "${lang.tag}|$speed|$text" }
        }
        override fun has(key: String) = key in cached
        override fun keep(key: String) { kept += key }
        override suspend fun render(request: RenderRequest): RenderedClip {
            val key = "${request.lang.tag}|${request.speed}|${request.text}"
            val n = synchronized(attempts) { (attempts[key] ?: 0).also { attempts[key] = it + 1 } }
            fail(request, n)?.let { throw it }
            rendered += request.text
            cached += key
            return RenderedClip("file:///$key", 100, key)
        }
    }

    private val items = listOf(SpeechItem("一", Lang.JA), SpeechItem("one", Lang.EN), SpeechItem("二", Lang.JA), SpeechItem("two", Lang.EN))

    @Test fun cachedClipsAreKeptWithoutRenderingAndTheRestAreRenderedAndKept() = runTest {
        val audio = FakeAudio(cached = Collections.synchronizedSet(hashSetOf("ja-JP|1.0|一")))
        val seen = ArrayList<OfflineDownloader.Progress>()
        OfflineDownloader(audio).download(items, 1f) { synchronized(seen) { seen += it } }
        assertEquals(setOf("one", "二", "two"), audio.rendered.toSet())
        assertEquals(items.map { "${it.lang.tag}|1.0|${it.text}" }.toSet(), audio.kept)
        assertEquals(OfflineDownloader.Progress(1, 4), seen.first())
        assertEquals(OfflineDownloader.Progress(4, 4), seen.maxBy { it.done })
        assertEquals(4, OfflineDownloader(audio).ready(items, 1f))
        assertEquals(0, OfflineDownloader(audio).ready(items, 0.8f))
    }

    @Test fun retryableFailuresAreRetriedThenSucceed() = runTest {
        val audio = FakeAudio(fail = { r, n -> if (r.text == "二" && n < 2) SpeechFailure.Provider("Network.", true) else null })
        OfflineDownloader(audio, retryDelaysMs = listOf(1, 1, 1)).download(items, 1f) {}
        assertEquals(4, audio.kept.size)
    }

    @Test fun aFailureThatWillNotGoAwayStopsTheDownloadWithItsMessage() = runTest {
        val audio = FakeAudio(fail = { r, _ -> if (r.text == "one") SpeechFailure.Provider("Add your key.", false) else null })
        try {
            OfflineDownloader(audio, workers = 1).download(items, 1f) {}
            fail("expected the download to stop")
        } catch (e: SpeechFailure) {
            assertEquals("Add your key.", e.message)
        }
        assertTrue("two" !in audio.rendered)
    }

    @Test fun retriesRunOutAndTheLastFailureIsReported() = runTest {
        val audio = FakeAudio(fail = { _, _ -> SpeechFailure.Timeout("Too slow.") })
        try {
            OfflineDownloader(audio, retryDelaysMs = listOf(1, 1)).download(items, 1f) {}
            fail("expected the download to stop")
        } catch (e: SpeechFailure.Timeout) {
            assertEquals("Too slow.", e.message)
        }
        assertTrue(audio.kept.isEmpty())
    }

    @Test fun aMissingVoiceStopsBeforeAnythingIsRendered() = runTest {
        val audio = FakeAudio().apply { voiceMissing = Lang.EN }
        try {
            OfflineDownloader(audio).download(items, 1f) {}
            fail("expected the download to stop")
        } catch (e: SpeechFailure.VoiceMissing) {
            assertEquals(Lang.EN, e.lang)
        }
        assertTrue(audio.rendered.isEmpty())
    }

    @Test fun sizeEstimateGrowsWithTextAndShrinksWithSpeed() {
        val slow = OfflineSize.bytes(items, 0.7f)
        val normal = OfflineSize.bytes(items, 1f)
        assertTrue(slow > normal)
        assertTrue(OfflineSize.bytes(items + SpeechItem("とても長い日本語の文です。", Lang.JA), 1f) > normal)
        assertEquals(2L, OfflineSize.characters(items, setOf(Lang.JA)))
    }
}
