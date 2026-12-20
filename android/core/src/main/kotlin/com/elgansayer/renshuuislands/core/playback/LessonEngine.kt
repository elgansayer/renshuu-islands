package com.elgansayer.renshuuislands.core.playback

import com.elgansayer.renshuuislands.core.content.Island
import com.elgansayer.renshuuislands.core.content.Sentence
import com.elgansayer.renshuuislands.core.walk.Clip
import com.elgansayer.renshuuislands.core.walk.Lang
import com.elgansayer.renshuuislands.core.walk.Phase
import com.elgansayer.renshuuislands.core.walk.Route
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

/** Builds the clips for a route line. `starting` is true for the first line of a run. */
fun interface LinePlanner {
    fun clips(route: Route, index: Int, starting: Boolean): List<Clip>
}

enum class EngineStatus { IDLE, PREPARING, PLAYING, PAUSED, WAITING_FOR_VOICE, ENDED, ERROR }

/** A completed Japanese clip that the learner actually heard from start to end. */
data class HeardEvent(
    val lineId: String,
    val islandId: String,
    val phase: Phase,
    val rep: Int?,
    /** Unique per played clip instance; repeated delivery of the same instance is a duplicate. */
    val instanceId: String,
    val atMs: Long,
)

/** Consistent restart point saved on transitions and pause. */
data class Checkpoint(
    val lineId: String,
    val islandId: String,
    val routeIndex: Int,
    val clipIndex: Int,
    val inGap: Boolean,
    /** Position inside the clip, or elapsed silence when [inGap]. */
    val offsetMs: Long,
    /** Remaining silence when paused in a gap. */
    val remainingGapMs: Long,
    val revision: Int,
    /** Next unfinished line (the bookmark). */
    val bookmarkLineId: String,
    val done: Boolean,
    val savedAtMs: Long,
)

data class SleepTimer(val deadlineMs: Long? = null, val endOfIsland: Boolean = false) {
    val active: Boolean get() = deadlineMs != null || endOfIsland
}

data class EngineState(
    val status: EngineStatus = EngineStatus.IDLE,
    val playWhenReady: Boolean = false,
    val routeSize: Int = 0,
    val visibleIndex: Int = -1,
    val bookmarkIndex: Int = -1,
    val done: Boolean = false,
    val line: Sentence? = null,
    val island: Island? = null,
    /** 1-based line number inside the island and the island's playable line count. */
    val lineInIsland: Int = 0,
    val islandLineCount: Int = 0,
    val clip: Clip? = null,
    val clipIndex: Int = -1,
    val clipCount: Int = 0,
    val inGap: Boolean = false,
    val gapMs: Long = 0,
    /** Clock time when the current item started (for countdown display only). */
    val itemStartedAtMs: Long = 0,
    val error: String? = null,
    val errorLang: Lang? = null,
    val pauseReason: PauseReason = PauseReason.NONE,
    val underruns: Int = 0,
    val revision: Int = 0,
    val sleep: SleepTimer = SleepTimer(),
)

interface EngineListener {
    fun onHeard(event: HeardEvent) {}
    fun onBookmark(lineId: String, done: Boolean) {}
    fun onCheckpoint(checkpoint: Checkpoint) {}
    fun onDiagnostic(message: String) {}
}

/**
 * Single playback authority for a lesson route. All public methods and sink callbacks must run on
 * the engine's (single-threaded) scope. Synthesis is requested ahead of playback in a bounded
 * rolling window; results from an older generation are discarded so navigation never races.
 */
class LessonEngine(
    private val scope: CoroutineScope,
    private val clock: Clock,
    private val renderer: SpeechRenderer,
    private val sink: AudioSink,
    private val listener: EngineListener,
    private val config: Config = Config(),
) : SinkListener {

    data class Config(
        /** Appended-but-unfinished timeline items kept ahead of the listener. */
        val aheadItems: Int = 10,
        /** Never plan further than this many lines ahead. */
        val aheadLines: Int = 3,
        val retryDelaysMs: List<Long> = listOf(400, 1500),
        /** Per-clip synthesis bound: max(minTimeout, chars * perCharMs / speed), capped. */
        val minRenderTimeoutMs: Long = 15_000,
        val maxRenderTimeoutMs: Long = 180_000,
        val perCharTimeoutMs: Long = 450,
        val restartWindowMs: Long = 3_000,
    )

    private class Planned(
        val id: String,
        val generation: Int,
        val lineIndex: Int,
        val clipIndex: Int,
        val clip: Clip,
        val isGap: Boolean,
        /** True for the last spoken clip of the line: completing it finishes the line. */
        val completesLine: Boolean,
        /** True for the last timeline item of the line (speech or its trailing gap). */
        val endsLine: Boolean,
        var durationMs: Long = 0,
        var cacheKey: String? = null,
    )

    private val _state = MutableStateFlow(EngineState())
    val state: StateFlow<EngineState> = _state.asStateFlow()

    private var route: Route? = null
    private var planner: LinePlanner? = null
    private var speed: Float = 1f
    private var generation = 0
    private var revision = 0
    private var sequence = 0L
    private var runStartIndex = 0
    private var nextLineToPlan = 0
    private var pending = ArrayDeque<Planned>()
    private val appended = LinkedHashMap<String, Planned>()
    private var current: Planned? = null
    private var renderJob: Job? = null
    private val wake = Channel<Unit>(Channel.CONFLATED)
    private var playRequested = false
    private var timelineClosed = false
    private var sinkErrors = 0
    private var bookmark = -1
    private var done = false
    private var sleep = SleepTimer()
    private val credited = HashSet<String>()

    init {
        sink.listener = this
    }

    val routeOrNull: Route? get() = route

    // ---------------------------------------------------------------- loading

    /**
     * Loads a route and positions at [index] (clip [startClip]). Does not start audio unless
     * [play] is true. Revision identifies the clip plan; a different revision restarts the line.
     */
    fun load(route: Route, planner: LinePlanner, speed: Float, index: Int, startClip: Int = 0, play: Boolean, done: Boolean = false) {
        this.route = route
        this.planner = planner
        this.speed = speed
        revision++
        if (route.lines.isEmpty()) {
            reset(EngineStatus.ENDED)
            return
        }
        val at = index.coerceIn(0, route.lines.size - 1)
        if (done) {
            this.done = true
            bookmark = at
            reposition(at, 0, play = false)
            this.done = true
            publish(status = EngineStatus.ENDED)
            return
        }
        reposition(at, startClip, play)
    }

    /** Applies a routine or speed change without losing the current line (restarts the line). */
    fun replan(planner: LinePlanner, speed: Float) {
        this.planner = planner
        this.speed = speed
        revision++
        val r = route ?: return
        if (r.lines.isEmpty()) return
        val at = visibleIndex().coerceAtLeast(0)
        reposition(at, 0, playRequested && !done)
    }

    /** Swaps the route (scope or personal islands changed) keeping the current line if present. */
    fun reroute(newRoute: Route, fallbackIndex: Int) {
        val keepId = currentLine()?.id
        route = newRoute
        revision++
        if (newRoute.lines.isEmpty()) { reset(EngineStatus.ENDED); return }
        val idx = keepId?.let { newRoute.indexOf(it) }?.takeIf { it >= 0 } ?: fallbackIndex.coerceIn(0, newRoute.lines.size - 1)
        reposition(idx, 0, playRequested && !done)
    }

    // ---------------------------------------------------------------- commands

    fun play() {
        val r = route ?: return
        if (r.lines.isEmpty()) return
        if (done) return // End of course: the learner chooses where to go next.
        playRequested = true
        if (_state.value.status == EngineStatus.ERROR || (appended.isEmpty() && pending.isEmpty() && renderJob?.isActive != true)) {
            // Nothing queued (after stop, an error or a fresh load): rebuild from the visible line.
            val cp = _state.value
            reposition(visibleIndex().coerceAtLeast(0), if (cp.status == EngineStatus.ERROR) cp.clipIndex.coerceAtLeast(0) else 0, true)
            return
        }
        sink.play()
        publish(status = if (current == null) EngineStatus.PREPARING else EngineStatus.PLAYING, playWhenReady = true)
    }

    fun pause(reason: PauseReason = PauseReason.USER) {
        playRequested = false
        sink.pause()
        publish(status = if (done) EngineStatus.ENDED else EngineStatus.PAUSED, playWhenReady = false, pauseReason = reason)
        checkpoint()
    }

    /** Stops output and releases queued audio; the bookmark and checkpoint stay. */
    fun stop() {
        playRequested = false
        val at = visibleIndex()
        cancelRendering()
        sink.clear()
        appended.clear()
        pending.clear()
        current = null
        if (at >= 0) checkpoint(forceClip = 0)
        publish(status = if (done) EngineStatus.ENDED else EngineStatus.IDLE, playWhenReady = false, clip = null, clipIndex = -1, inGap = false)
    }

    fun nextLine() = moveTo(visibleIndex() + 1)
    fun previousLine() = moveTo(visibleIndex() - 1)
    fun replayLine() = moveTo(visibleIndex())
    fun jumpTo(index: Int) = moveTo(index)
    fun jumpToLine(lineId: String) { route?.indexOf(lineId)?.takeIf { it >= 0 }?.let(::moveTo) }

    /** Restarts the current line if more than [Config.restartWindowMs] in, otherwise previous line. */
    fun previousOrRestart(elapsedInLineMs: Long) {
        if (elapsedInLineMs > config.restartWindowMs || visibleIndex() <= 0) replayLine() else previousLine()
    }

    fun nextIsland() { islandStart(+1)?.let(::moveTo) }
    fun previousIsland() { islandStart(-1)?.let(::moveTo) }
    fun restartIsland() { islandStart(0)?.let(::moveTo) }

    /** Restart the whole route from its first line (explicit learner action after the end). */
    fun restartRoute() { done = false; moveTo(0, forcePlay = true) }

    /** Interrupts the current silence (answer gap or pause between plays). */
    fun skipGap() {
        val c = current ?: return
        if (c.isGap) sink.skipCurrent()
    }

    fun setSleepTimer(timer: SleepTimer) {
        sleep = timer
        publish()
    }

    /** Retry after an error (for example after installing a missing voice). */
    fun retry() {
        val at = visibleIndex().coerceAtLeast(0)
        val clip = _state.value.clipIndex.coerceAtLeast(0)
        reposition(at, clip, true)
    }

    fun release() {
        cancelRendering()
        sink.listener = null
        sink.clear()
        appended.clear()
        pending.clear()
        current = null
    }

    // ---------------------------------------------------------------- sink events

    override fun onItemStarted(id: String) {
        val item = appended[id] ?: return
        val previousLine = lastStartedLine
        current = item
        lastStartedLine = item.lineIndex
        sinkErrors = 0
        if (previousLine >= 0 && previousLine != item.lineIndex) {
            if (shouldSleepBefore(item.lineIndex, previousLine)) {
                sleep = SleepTimer()
                pause(PauseReason.USER)
                listener.onDiagnostic("sleep timer paused playback before line ${item.lineIndex}")
            }
        }
        publish(
            status = if (sink.isPlaying()) EngineStatus.PLAYING else EngineStatus.PAUSED,
            visibleIndex = item.lineIndex,
        )
        checkpoint()
    }

    override fun onItemEnded(id: String, natural: Boolean) {
        val item = appended.remove(id) ?: return
        if (current === item) current = null
        if (natural && !item.isGap) {
            if (item.clip.lang == Lang.JA && credited.add(item.id)) {
                val line = route?.lines?.getOrNull(item.lineIndex)
                if (line != null) listener.onHeard(HeardEvent(line.id, line.islandId, item.clip.phase, item.clip.rep, item.id, clock.nowMs()))
            }
            if (item.completesLine) advanceBookmark(item.lineIndex)
        }
        if (natural && item.endsLine && timelineClosed && appended.isEmpty() && pending.isEmpty()) {
            finishRoute()
        }
        wake.trySend(Unit)
    }

    override fun onStarved() {
        if (!playRequested) return
        // Waiting for the very first clip of a run is preparation, not an underrun.
        if (_state.value.status == EngineStatus.PREPARING) return
        if (timelineClosed && appended.isEmpty() && pending.isEmpty()) return
        val s = _state.value
        publish(status = EngineStatus.WAITING_FOR_VOICE, underruns = s.underruns + 1)
        listener.onDiagnostic("underrun at line ${visibleIndex()}")
    }

    override fun onPlayingChanged(playing: Boolean, reason: PauseReason) {
        if (playing) {
            playRequested = true
            publish(status = if (current == null) EngineStatus.PREPARING else EngineStatus.PLAYING, playWhenReady = true, pauseReason = PauseReason.NONE)
        } else {
            // Focus loss and noisy-route pauses come from the sink; they are never auto-resumed
            // unless the platform grants focus back after a transient loss (handled by the sink).
            if (reason != PauseReason.FOCUS_LOSS_TRANSIENT) playRequested = false
            publish(status = if (done) EngineStatus.ENDED else EngineStatus.PAUSED, playWhenReady = reason == PauseReason.FOCUS_LOSS_TRANSIENT, pauseReason = reason)
            checkpoint()
        }
    }

    override fun onSinkError(message: String) {
        sinkErrors++
        listener.onDiagnostic("sink error $sinkErrors: $message")
        val at = visibleIndex().coerceAtLeast(0)
        val clip = current?.clipIndex ?: _state.value.clipIndex.coerceAtLeast(0)
        if (sinkErrors <= 2) {
            reposition(at, clip, playRequested)
        } else {
            fail("Audio could not be played. Tap Play to try again.", null)
        }
    }

    // ---------------------------------------------------------------- internals

    private fun moveTo(index: Int, forcePlay: Boolean = false) {
        val r = route ?: return
        if (index !in r.lines.indices) return
        done = false
        bookmark = index
        listener.onBookmark(r.lines[index].id, false)
        reposition(index, 0, forcePlay || playRequested)
    }

    private fun islandStart(direction: Int): Int? {
        val r = route ?: return null
        val line = currentLine() ?: return null
        val pos = r.islands.indexOfFirst { it.id == line.islandId }
        if (pos < 0) return null
        val target = r.islands.getOrNull(pos + direction) ?: return null
        return r.sections[target.id]?.first
    }

    private fun reposition(index: Int, startClip: Int, play: Boolean) {
        val r = route ?: return
        cancelRendering()
        sink.clear()
        appended.clear()
        pending.clear()
        current = null
        generation++
        timelineClosed = false
        runStartIndex = index
        nextLineToPlan = index
        lastStartedLine = -1
        if (bookmark < 0 || bookmark >= r.lines.size) bookmark = index
        playRequested = play
        planLine(index, startClip)
        val first = pending.firstOrNull()
        publish(
            status = if (play) EngineStatus.PREPARING else EngineStatus.PAUSED,
            playWhenReady = play,
            visibleIndex = index,
            clip = first?.clip,
            clipIndex = first?.clipIndex ?: 0,
            inGap = false,
            error = null,
            errorLang = null,
            pauseReason = PauseReason.NONE,
        )
        if (play) sink.play() else sink.pause()
        startRendering()
    }

    private fun planLine(index: Int, startClip: Int = 0) {
        val r = route ?: return
        val p = planner ?: return
        if (index >= r.lines.size) return
        val clips = p.clips(r, index, starting = index == runStartIndex)
        val lastSpoken = clips.indices.lastOrNull { clips[it].phase != Phase.TITLE && clips[it].phase != Phase.TALK } ?: clips.lastIndex
        val from = startClip.coerceIn(0, clips.size)
        for (ci in from until clips.size) {
            val clip = clips[ci]
            val hasGap = clip.gapMs > 0
            pending += Planned(newId("s", index, ci), generation, index, ci, clip, isGap = false,
                completesLine = ci == lastSpoken, endsLine = ci == clips.lastIndex && !hasGap)
            if (hasGap) pending += Planned(newId("g", index, ci), generation, index, ci, clip, isGap = true,
                completesLine = false, endsLine = ci == clips.lastIndex, durationMs = clip.gapMs.toLong())
        }
        nextLineToPlan = index + 1
    }

    private fun newId(kind: String, line: Int, clip: Int) = "g$generation.$kind.$line.$clip.${sequence++}"

    private fun startRendering() {
        val gen = generation
        renderJob = scope.launch {
            try {
                renderLoop(gen)
            } catch (c: CancellationException) {
                throw c
            }
        }
    }

    private fun cancelRendering() {
        renderJob?.cancel()
        renderJob = null
    }

    private suspend fun renderLoop(gen: Int) {
        val r = route ?: return
        while (gen == generation) {
            // Keep a bounded window: wait while enough audio is queued ahead of the listener.
            while (gen == generation && appended.size >= config.aheadItems) wake.receive()
            if (gen != generation) return
            if (pending.isEmpty()) {
                val aheadLines = nextLineToPlan - (current?.lineIndex ?: visibleIndex())
                if (nextLineToPlan >= r.lines.size) {
                    if (!timelineClosed) { timelineClosed = true; sink.markEndOfTimeline() }
                    if (appended.isEmpty() && current == null) finishRoute()
                    return
                }
                if (aheadLines > config.aheadLines) { wake.receive(); continue }
                planLine(nextLineToPlan)
                continue
            }
            val item = pending.first()
            if (item.isGap) {
                pending.removeFirst()
                appended[item.id] = item
                sink.append(listOf(SinkItem.Silence(item.id, item.durationMs)))
                continue
            }
            val clip = renderWithRetry(item, gen) ?: return
            if (gen != generation) return
            pending.removeFirst()
            item.durationMs = clip.durationMs
            item.cacheKey = clip.cacheKey
            appended[item.id] = item
            renderer.pin(appended.values.mapNotNull { it.cacheKey }.toSet())
            sink.append(listOf(SinkItem.Speech(item.id, clip.uri, clip.durationMs)))
            if (playRequested && _state.value.status == EngineStatus.PREPARING) sink.play()
        }
    }

    private suspend fun renderWithRetry(item: Planned, gen: Int): RenderedClip? {
        val request = RenderRequest(item.clip.text, item.clip.lang, speed)
        val timeout = (item.clip.text.length * config.perCharTimeoutMs / speed).toLong()
            .coerceIn(config.minRenderTimeoutMs, config.maxRenderTimeoutMs)
        var attempt = 0
        while (true) {
            if (gen != generation) return null
            try {
                return withTimeout(timeout) { renderer.render(request) }
            } catch (c: CancellationException) {
                if (gen != generation) return null
                // withTimeout throws TimeoutCancellationException, a CancellationException subtype.
                if (c is kotlinx.coroutines.TimeoutCancellationException) {
                    if (attempt < config.retryDelaysMs.size) { delay(config.retryDelaysMs[attempt++]); continue }
                    fail("The voice took too long to speak. Tap Play to try again.", item.clip.lang)
                    return null
                }
                throw c
            } catch (f: SpeechFailure) {
                if (gen != generation) return null
                listener.onDiagnostic("render failure (${f::class.simpleName}): ${f.message}")
                if (f.retryable && attempt < config.retryDelaysMs.size) { delay(config.retryDelaysMs[attempt++]); continue }
                fail(f.message ?: "Speech failed.", (f as? SpeechFailure.VoiceMissing)?.lang ?: item.clip.lang)
                return null
            } catch (e: Exception) {
                // Any other renderer bug (e.g. a malformed reply) stops with a retryable error card
                // instead of crashing the playback service; the learner keeps their place.
                if (gen != generation) return null
                listener.onDiagnostic("render error (${e::class.simpleName})")
                fail("Speech failed. Tap Retry to try again.", item.clip.lang)
                return null
            }
        }
    }

    private fun fail(message: String, lang: Lang?) {
        // Keep the learner's place: the visible line and clip stay so Retry resumes here.
        playRequested = false
        sink.pause()
        publish(status = EngineStatus.ERROR, playWhenReady = false, error = message, errorLang = lang)
        checkpoint()
    }

    private fun advanceBookmark(lineIndex: Int) {
        val r = route ?: return
        if (lineIndex + 1 < r.lines.size) {
            if (bookmark <= lineIndex) {
                bookmark = lineIndex + 1
                listener.onBookmark(r.lines[bookmark].id, false)
            }
        } else {
            bookmark = lineIndex
            done = true
            listener.onBookmark(r.lines[lineIndex].id, true)
        }
        publish()
    }

    private fun finishRoute() {
        val r = route ?: return
        done = true
        playRequested = false
        val last = r.lines.size - 1
        bookmark = last
        publish(status = EngineStatus.ENDED, playWhenReady = false, inGap = false, clip = null)
        checkpoint()
    }

    private fun shouldSleepBefore(nextLine: Int, previousLine: Int): Boolean {
        val r = route ?: return false
        val deadline = sleep.deadlineMs
        if (deadline != null && clock.nowMs() >= deadline) return true
        if (sleep.endOfIsland) {
            val a = r.lines.getOrNull(previousLine)?.islandId
            val b = r.lines.getOrNull(nextLine)?.islandId
            if (a != null && b != null && a != b) return true
        }
        return false
    }

    private fun reset(status: EngineStatus) {
        cancelRendering()
        sink.clear()
        appended.clear()
        pending.clear()
        current = null
        publish(status = status, playWhenReady = false, visibleIndex = -1, clip = null)
    }

    private fun visibleIndex(): Int = current?.lineIndex ?: _state.value.visibleIndex
    private fun currentLine(): Sentence? = route?.lines?.getOrNull(visibleIndex())

    /** Elapsed time inside the visible line (sum of finished items is not tracked; clip-level). */
    fun positionInItemMs(): Long = sink.currentItemPositionMs()

    private fun checkpoint(forceClip: Int? = null) {
        val r = route ?: return
        val idx = visibleIndex()
        val line = r.lines.getOrNull(idx) ?: return
        val c = current
        val pos = if (c != null && forceClip == null) sink.currentItemPositionMs() else 0L
        val bm = r.lines.getOrNull(bookmark.coerceIn(0, r.lines.size - 1)) ?: line
        listener.onCheckpoint(
            Checkpoint(
                lineId = line.id,
                islandId = line.islandId,
                routeIndex = idx,
                clipIndex = forceClip ?: c?.clipIndex ?: _state.value.clipIndex.coerceAtLeast(0),
                inGap = forceClip == null && c?.isGap == true,
                offsetMs = pos,
                remainingGapMs = if (forceClip == null && c?.isGap == true) (c.durationMs - pos).coerceAtLeast(0) else 0,
                revision = revision,
                bookmarkLineId = bm.id,
                done = done,
                savedAtMs = clock.nowMs(),
            ),
        )
    }

    private fun publish(
        status: EngineStatus = _state.value.status,
        playWhenReady: Boolean = _state.value.playWhenReady,
        visibleIndex: Int = visibleIndex(),
        clip: Clip? = current?.clip ?: _state.value.clip,
        clipIndex: Int = current?.clipIndex ?: _state.value.clipIndex,
        inGap: Boolean = current?.isGap ?: _state.value.inGap,
        error: String? = if (status == EngineStatus.ERROR) _state.value.error else null,
        errorLang: Lang? = if (status == EngineStatus.ERROR) _state.value.errorLang else null,
        pauseReason: PauseReason = _state.value.pauseReason,
        underruns: Int = _state.value.underruns,
    ) {
        val r = route
        val line = r?.lines?.getOrNull(visibleIndex)
        val section = line?.let { r.sections[it.islandId] }
        val islandLines = section?.let { s -> r.lines.subList(s.first, r.lines.size).takeWhile { it.islandId == s.island.id }.size } ?: 0
        val clipCount = if (r != null && line != null) planner?.clips(r, visibleIndex, visibleIndex == runStartIndex)?.size ?: 0 else 0
        _state.value = EngineState(
            status = status,
            playWhenReady = playWhenReady,
            routeSize = r?.lines?.size ?: 0,
            visibleIndex = visibleIndex,
            bookmarkIndex = bookmark,
            done = done,
            line = line,
            island = section?.island,
            lineInIsland = if (section != null) visibleIndex - section.first + 1 else 0,
            islandLineCount = islandLines,
            clip = clip,
            clipIndex = clipIndex,
            clipCount = clipCount,
            inGap = inGap,
            gapMs = if (inGap) current?.durationMs ?: 0 else 0,
            itemStartedAtMs = if (current != null && (current?.id != lastPublishedItem)) clock.nowMs() else _state.value.itemStartedAtMs,
            error = error,
            errorLang = errorLang,
            pauseReason = pauseReason,
            underruns = underruns,
            revision = revision,
            sleep = sleep,
        )
        lastPublishedItem = current?.id
    }

    private var lastPublishedItem: String? = null
    private var lastStartedLine = -1
}
