package com.elgansayer.renshuuislands.core.support

import com.elgansayer.renshuuislands.core.playback.AudioSink
import com.elgansayer.renshuuislands.core.playback.Clock
import com.elgansayer.renshuuislands.core.playback.PauseReason
import com.elgansayer.renshuuislands.core.playback.RenderRequest
import com.elgansayer.renshuuislands.core.playback.RenderedClip
import com.elgansayer.renshuuislands.core.playback.SinkItem
import com.elgansayer.renshuuislands.core.playback.SinkListener
import com.elgansayer.renshuuislands.core.playback.SpeechFailure
import com.elgansayer.renshuuislands.core.playback.SpeechRenderer
import com.elgansayer.renshuuislands.core.walk.Lang
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope

class VirtualClock(private val scope: TestScope) : Clock {
    override fun nowMs(): Long = scope.testScheduler.currentTime
}

/**
 * Fake voices: duration = 100 ms per character, rendered after [latencyMs] of virtual time.
 * Failures and delays can be scripted per text.
 */
class FakeRenderer(private val latencyMs: Long = 50) : SpeechRenderer {
    val requests = mutableListOf<RenderRequest>()
    val missing = mutableSetOf<Lang>()
    val corruptOnce = mutableSetOf<String>()
    val corruptAlways = mutableSetOf<String>()
    val gates = mutableMapOf<String, CompletableDeferred<Unit>>()
    var pinned: Set<String> = emptySet()

    override suspend fun render(request: RenderRequest): RenderedClip {
        requests += request
        if (request.lang in missing) throw SpeechFailure.VoiceMissing(request.lang, "No ${request.lang.tag} voice is installed.")
        gates[request.text]?.await()
        delay(latencyMs)
        if (corruptOnce.remove(request.text) || request.text in corruptAlways) throw SpeechFailure.CorruptAudio("bad wav")
        return RenderedClip("file:///${request.lang.tag}/${request.text.hashCode()}.wav", durationFor(request.text), "k:${request.lang.tag}:${request.text}")
    }

    override fun pin(keys: Set<String>) { pinned = keys }

    companion object { fun durationFor(text: String): Long = 100L * text.length }
}

/** A virtual-time timeline that behaves like the Media3 sink: ordered items, real silence, holds. */
class FakeSink(private val scope: TestScope) : AudioSink {
    data class Event(val atMs: Long, val kind: String, val id: String, val durationMs: Long = 0)

    override var listener: SinkListener? = null
    val queue = ArrayDeque<SinkItem>()
    val log = mutableListOf<Event>()
    var currentItem: SinkItem? = null
    private var startedAt = 0L
    private var elapsedBeforePause = 0L
    private var playing = false
    private var job: Job? = null
    private var endOfTimeline = false
    var starved = false

    private fun now() = scope.testScheduler.currentTime

    override fun append(items: List<SinkItem>) {
        queue.addAll(items)
        items.forEach { log += Event(now(), "append", it.id, dur(it)) }
        if (playing && currentItem == null) startNext()
    }

    override fun clear() {
        job?.cancel()
        currentItem?.let { log += Event(now(), "cleared", it.id) }
        currentItem = null
        queue.clear()
        elapsedBeforePause = 0
        endOfTimeline = false
        starved = false
    }

    override fun play() {
        if (playing) return
        playing = true
        log += Event(now(), "play", "")
        val c = currentItem
        if (c == null) startNext() else { startedAt = now(); schedule(c, dur(c) - elapsedBeforePause) }
        listener?.onPlayingChanged(true, PauseReason.NONE)
    }

    override fun pause() {
        if (!playing) return
        playing = false
        job?.cancel()
        if (currentItem != null) elapsedBeforePause += now() - startedAt
        log += Event(now(), "pause", currentItem?.id ?: "")
        listener?.onPlayingChanged(false, PauseReason.USER)
    }

    /** Simulates a headset or focus pause that originates in the platform player. */
    fun externalPause(reason: PauseReason) {
        playing = false
        job?.cancel()
        if (currentItem != null) elapsedBeforePause += now() - startedAt
        log += Event(now(), "pause", currentItem?.id ?: "")
        listener?.onPlayingChanged(false, reason)
    }

    override fun skipCurrent() {
        val c = currentItem ?: return
        job?.cancel()
        log += Event(now(), "skip", c.id)
        currentItem = null
        elapsedBeforePause = 0
        listener?.onItemEnded(c.id, false)
        if (playing) startNext()
    }

    override fun markEndOfTimeline() { endOfTimeline = true }

    override fun currentItemPositionMs(): Long = currentItem?.let { if (playing) elapsedBeforePause + now() - startedAt else elapsedBeforePause } ?: 0

    override fun isPlaying(): Boolean = playing

    private fun startNext() {
        val next = queue.removeFirstOrNull()
        if (next == null) {
            if (!endOfTimeline && !starved) { starved = true; log += Event(now(), "starved", ""); listener?.onStarved() }
            return
        }
        starved = false
        currentItem = next
        elapsedBeforePause = 0
        startedAt = now()
        log += Event(now(), "start", next.id, dur(next))
        listener?.onItemStarted(next.id)
        if (playing && currentItem === next) schedule(next, dur(next))
    }

    private fun schedule(item: SinkItem, remaining: Long) {
        job?.cancel()
        job = scope.launch {
            delay(remaining)
            log += Event(now(), "end", item.id)
            currentItem = null
            elapsedBeforePause = 0
            listener?.onItemEnded(item.id, true)
            if (playing) startNext()
        }
    }

    private fun dur(i: SinkItem) = when (i) { is SinkItem.Speech -> i.durationMs; is SinkItem.Silence -> i.durationMs }

    fun starts(): List<Event> = log.filter { it.kind == "start" }
}
