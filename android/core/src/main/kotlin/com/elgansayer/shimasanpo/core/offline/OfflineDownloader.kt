package com.elgansayer.shimasanpo.core.offline

import com.elgansayer.shimasanpo.core.playback.RenderRequest
import com.elgansayer.shimasanpo.core.playback.RenderedClip
import com.elgansayer.shimasanpo.core.playback.SpeechFailure
import com.elgansayer.shimasanpo.core.walk.Lang
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.util.concurrent.atomic.AtomicInteger

/** The voice and clip cache as a download sees them. */
interface OfflineAudio {
    /**
     * Builds cache keys for [lang] text with the voice now in use, exactly as [render] keys its
     * clips. Throws [SpeechFailure] when that voice cannot be used (none installed, no consent).
     */
    suspend fun keys(lang: Lang, speed: Float): (String) -> String
    fun has(key: String): Boolean
    /** Keeps the clip for [key] out of cache eviction until downloads are removed. */
    fun keep(key: String)
    suspend fun render(request: RenderRequest): RenderedClip
}

/**
 * Renders and keeps every clip of a download that is not already on the phone. Clips already
 * cached are only marked as kept, so a stopped download resumes where it left off. Retryable
 * failures (network, timeouts) are retried with [retryDelaysMs]; anything else stops the download
 * with that failure, because every later clip would fail the same way (no key, quota, storage).
 */
class OfflineDownloader(
    private val audio: OfflineAudio,
    private val workers: Int = 2,
    private val retryDelaysMs: List<Long> = listOf(2_000, 10_000, 30_000),
    private val renderTimeoutMs: Long = 120_000,
) {
    data class Progress(val done: Int, val total: Int)

    /** How many of [items] are on the phone for the current voice and [speed]. */
    suspend fun ready(items: List<SpeechItem>, speed: Float): Int {
        val keys = keyers(items, speed)
        return items.count { audio.has(keys.getValue(it.lang)(it.text)) }
    }

    /** Downloads [items]; returns when all are kept and throws the failure that stopped it. */
    suspend fun download(items: List<SpeechItem>, speed: Float, progress: (Progress) -> Unit) {
        val keys = keyers(items, speed)
        val total = items.size
        val missing = ArrayList<SpeechItem>()
        var cached = 0
        for (item in items) {
            val key = keys.getValue(item.lang)(item.text)
            if (audio.has(key)) { audio.keep(key); cached++ } else missing += item
        }
        val done = AtomicInteger(cached)
        progress(Progress(cached, total))
        if (missing.isEmpty()) return
        val queue = Channel<SpeechItem>(Channel.UNLIMITED)
        missing.forEach { queue.trySend(it) }
        queue.close()
        coroutineScope {
            repeat(workers.coerceAtLeast(1)) {
                launch {
                    for (item in queue) {
                        renderAndKeep(RenderRequest(item.text, item.lang, speed))
                        progress(Progress(done.incrementAndGet(), total))
                    }
                }
            }
        }
    }

    private suspend fun keyers(items: List<SpeechItem>, speed: Float): Map<Lang, (String) -> String> =
        items.mapTo(LinkedHashSet()) { it.lang }.associateWith { audio.keys(it, speed) }

    private suspend fun renderAndKeep(request: RenderRequest) {
        var attempt = 0
        while (true) {
            val failure: Exception = try {
                val clip = withTimeout(renderTimeoutMs) { audio.render(request) }
                audio.keep(clip.cacheKey)
                return
            } catch (e: TimeoutCancellationException) {
                SpeechFailure.Timeout("The voice took too long to speak a line.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e
            }
            val retryable = (failure as? SpeechFailure)?.retryable ?: true
            if (!retryable || attempt >= retryDelaysMs.size) throw failure
            delay(retryDelaysMs[attempt++])
        }
    }
}

/** Rough download sizes, so the learner can see the cost before starting. */
object OfflineSize {
    /** 16-bit mono WAV at 24 kHz, the rate of the cloud voices and most device voices. */
    private const val BYTES_PER_SECOND = 48_000.0
    /** Typical speaking rates at 100%, and the silence a voice adds around each clip. */
    private const val JA_CHARS_PER_SECOND = 7.0
    private const val EN_CHARS_PER_SECOND = 14.0
    private const val PADDING_SECONDS = 0.4

    fun bytes(items: List<SpeechItem>, speed: Float): Long = items.sumOf { item ->
        val rate = if (item.lang == Lang.JA) JA_CHARS_PER_SECOND else EN_CHARS_PER_SECOND
        (item.text.length / rate / speed.coerceAtLeast(0.5f) + PADDING_SECONDS) * BYTES_PER_SECOND
    }.toLong()

    /** Characters a provider would be sent for [items] in [langs]. */
    fun characters(items: List<SpeechItem>, langs: Set<Lang>): Long = items.sumOf { if (it.lang in langs) it.text.length.toLong() else 0L }
}
