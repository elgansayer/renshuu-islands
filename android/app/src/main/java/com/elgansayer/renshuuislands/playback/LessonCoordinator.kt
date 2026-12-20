package com.elgansayer.renshuuislands.playback

import com.elgansayer.renshuuislands.ui.linesOf
import android.util.Log
import com.elgansayer.renshuuislands.Ready
import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.content.RiJson
import com.elgansayer.renshuuislands.core.content.Sentence
import com.elgansayer.renshuuislands.core.content.str
import com.elgansayer.renshuuislands.core.playback.AudioSink
import com.elgansayer.renshuuislands.core.playback.Checkpoint
import com.elgansayer.renshuuislands.core.playback.Clock
import com.elgansayer.renshuuislands.core.playback.EngineListener
import com.elgansayer.renshuuislands.core.playback.HeardEvent
import com.elgansayer.renshuuislands.core.playback.EngineStatus
import com.elgansayer.renshuuislands.core.playback.LessonEngine
import com.elgansayer.renshuuislands.core.playback.LinePlanner
import com.elgansayer.renshuuislands.core.playback.SleepTimer
import com.elgansayer.renshuuislands.core.playback.SpeechRenderer
import com.elgansayer.renshuuislands.core.session.WalkActions
import com.elgansayer.renshuuislands.core.walk.ClipPlanner
import com.elgansayer.renshuuislands.core.walk.Route
import com.elgansayer.renshuuislands.core.walk.RouteInputs
import com.elgansayer.renshuuislands.core.walk.RoutePlanner
import com.elgansayer.renshuuislands.core.walk.Section
import com.elgansayer.renshuuislands.core.walk.WalkScope
import com.elgansayer.renshuuislands.data.NativePrefs
import com.elgansayer.renshuuislands.data.NativeSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.util.UUID

/**
 * Owns the lesson engine inside the playback service: builds routes from learner state, applies
 * routine changes, persists bookmark, checkpoint and listening credit. All calls on the main thread.
 */
class LessonCoordinator(
    private val scope: CoroutineScope,
    private val deps: Deferred<Ready>,
    private val prefs: NativePrefs,
    private val native: StateFlow<NativeSettings>,
    renderer: SpeechRenderer,
    sink: AudioSink,
    private val clock: Clock,
) : EngineListener {

    private val sessionTag = UUID.randomUUID().toString().substring(0, 8)
    val engine = LessonEngine(scope, clock, renderer, sink, this)
    private var ready: Ready? = null
    private var planner: RoutePlanner? = null
    private var routeKey: Any? = null
    private var planKey: String? = null

    val route: Route? get() = engine.routeOrNull
    val isReady: Boolean get() = ready != null
    val learner: UserState? get() = ready?.repo?.state?.value

    /** Loads content and learner state, restores the saved place (paused) and follows changes. */
    fun start(onReady: () -> Unit) {
        scope.launch {
            val r = deps.await()
            ready = r
            planner = RoutePlanner(r.content)
            val cp = prefs.checkpoint.first()?.let(::parseCheckpoint)
            load(r.repo.state.value, from = null, play = false, checkpoint = cp)
            onReady()
            scope.launch { countPlayingTime(r) }
            combine(r.repo.state, native) { s, n -> s to n }.collect { (s, n) -> onLearnerChanged(s, n) }
        }
    }

    /**
     * Native: practice minutes. While the route is playing, elapsed time (gaps included: they are
     * the learner's turns) is added every [TIME_POLL_MS] and written to today's activity every
     * [TIME_FLUSH_S] seconds, when playback stops and when the service ends. Nothing polls while
     * paused. Study screens count only while it is not playing.
     */
    private suspend fun countPlayingTime(r: Ready) {
        var pending = 0.0
        suspend fun flush() {
            if (pending <= 0) return
            val seconds = pending
            pending = 0.0
            r.repo.update { s -> WalkActions.addStudyTime(s, r.repo.today(), seconds) }
        }
        try {
            engine.state.map { it.status == EngineStatus.PLAYING }.distinctUntilChanged().collectLatest { playing ->
                if (!playing) { flush(); return@collectLatest }
                var last = clock.nowMs()
                while (true) {
                    delay(TIME_POLL_MS)
                    val now = clock.nowMs()
                    pending += (now - last).coerceIn(0, 2 * TIME_POLL_MS) / 1000.0
                    last = now
                    if (pending >= TIME_FLUSH_S) flush()
                }
            }
        } finally {
            withContext(NonCancellable) { flush() }
        }
    }

    private fun inputs(s: UserState) = RouteInputs(
        customIslands = s.islands,
        customSentences = s.sentences,
        links = s.links,
        retired = s.retired,
        courseLevel = s.courseLevel,
        isParked = { id -> s.progress.records[id]?.parked == true },
    )

    private fun routeKeyOf(s: UserState): Any = listOf(
        // course.level is only a fallback root and changes as the player crosses levels; not a key.
        s.walk.scope, s.walk.mix, s.customIslands, s.customSentences, s.links, s.retired,
        s.progress.records.filterValues { it.parked }.keys,
    )

    private fun planKeyOf(s: UserState, n: NativeSettings): String =
        listOf(s.walk.copy(id = null, done = false, scope = WalkScope.ALL, mix = false), s.practice, s.speed, n.longSentenceTime).toString().hashCode().toString(16)

    private fun linePlanner(s: UserState, n: NativeSettings): LinePlanner {
        val walk = s.walk
        val practice = s.practice
        val longTime = n.longSentenceTime
        return LinePlanner { route, index, starting ->
            val line = route.lines[index]
            val section = route.sectionFor(line)?.let { Section(it.island, it.firstLine) }
            val clips = ClipPlanner.clips(walk, practice, line, section, starting)
            val timed = if (longTime) WalkActions.withSpeakingTime(clips, line) else clips
            WalkActions.withTalkBreak(timed, index, walk)
        }
    }

    /** `firstFor(course.next())`: the course cursor, else the first open line of the current unit. */
    /**
     * app.js `firstFor(course.next())`: the open course unit's saved line when it is still in the
     * saved part and not set aside, else the first line of that part (then of the unit) that is not
     * set aside. Falls back to the first course line (`RI_BOOK.sentences[0]`).
     */
    private fun defaultStart(s: UserState): String? {
        val content = ready?.content ?: return null
        val journey = com.elgansayer.renshuuislands.ui.course.CourseData.journey(content)
        val book = journey.book
        val c = journey.course(s)
        val u = journey.next(c) ?: return content.courseIslands.firstOrNull()?.let { content.builtinLines(it.id).firstOrNull()?.id }
        val a = content.linesOf(s, u.id)
        val lesson = book.unit(u.id) != null
        val parked = { id: String -> s.progress.records[id]?.parked == true }
        val pos = if (u.id == c.unit && lesson) book.startAt(u, c.part) else 0
        val cursor = a.indexOfFirst { it.id == c.line }
        if (cursor >= 0 && u.id == c.unit && lesson && book.partAt(u, cursor) == c.part && !parked(a[cursor].id)) return a[cursor].id
        return a.drop(pos).firstOrNull { !parked(it.id) }?.id ?: a.firstOrNull { !parked(it.id) }?.id ?: a.firstOrNull()?.id
    }

    /** `walkLoad(from)`: route from [from] (or the bookmark), never wrapping past the end. */
    private fun load(s: UserState, from: String?, play: Boolean, checkpoint: Pair<Checkpoint, String>? = null) {
        val p = planner ?: return
        val n = native.value
        val startId = from ?: s.walk.id ?: defaultStart(s)
        val wasDone = startId == s.walk.id && s.walk.done
        val r = p.path(s.walk, inputs(s), startId)
        routeKey = routeKeyOf(s)
        planKey = planKeyOf(s, n)
        if (r.lines.isEmpty()) {
            engine.load(r, linePlanner(s, n), s.speed, 0, play = false)
            return
        }
        val (index, done) = if (r.at >= 0) r.at to (wasDone && r.at == r.lines.lastIndex) else r.lines.lastIndex to true
        val line = r.lines[index]
        val startClip = checkpoint?.takeIf { (cp, key) -> !done && cp.lineId == line.id && key == planKey }?.first?.clipIndex ?: 0
        engine.load(r, linePlanner(s, n), s.speed, index, startClip, play = play && !done, done = done)
        persistPoint(r, line.id, done)
    }

    private fun onLearnerChanged(s: UserState, n: NativeSettings) {
        val rk = routeKeyOf(s)
        val pk = planKeyOf(s, n)
        if (rk == routeKey && pk == planKey) return
        val routeChanged = rk != routeKey
        val oldPlan = planKey
        routeKey = rk
        planKey = pk
        if (routeChanged) {
            val p = planner ?: return
            val keep = engine.state.value.line?.id ?: s.walk.id
            val r = p.path(s.walk, inputs(s), keep)
            if (r.lines.isEmpty()) { engine.load(r, linePlanner(s, n), s.speed, 0, play = false); return }
            val same = route?.lines?.map { it.id } == r.lines.map { it.id }
            if (same) { if (pk != oldPlan) engine.replan(linePlanner(s, n), s.speed); return }
            val at = r.indexOf(keep ?: "").takeIf { it >= 0 } ?: r.at.takeIf { it >= 0 } ?: r.lines.lastIndex
            val playing = engine.state.value.playWhenReady
            engine.load(r, linePlanner(s, n), s.speed, at, play = playing)
            persistPoint(r, r.lines[at].id, false)
        } else {
            engine.replan(linePlanner(s, n), s.speed)
        }
    }

    // ------------------------------------------------------------------ commands

    /** `walkEnter(from)`: play from a line; a new start resets scope to all unless one is given. */
    fun startFrom(lineId: String?, scope: WalkScope?, play: Boolean) {
        val r = ready ?: return
        this.scope.launch {
            val s = r.repo.update { st -> st.copy(walk = st.walk.copy(scope = scope ?: WalkScope.ALL, done = if (lineId != null) false else st.walk.done)) }
            load(s, from = lineId, play = play)
        }
    }

    /** After an import, restore or reset: forget the old plan and start from the new bookmark (paused). */
    fun reloadFromBookmark() {
        val r = ready ?: return
        scope.launch {
            prefs.saveCheckpoint(null)
            engine.stop()
            load(r.repo.state.value, from = null, play = false)
        }
    }

    fun play() {
        if (engine.state.value.done) engine.restartRoute() else engine.play()
    }

    fun setSleep(minutes: Int, endOfIsland: Boolean) {
        engine.setSleepTimer(
            when {
                endOfIsland -> SleepTimer(endOfIsland = true)
                minutes > 0 -> SleepTimer(deadlineMs = clock.nowMs() + minutes * 60_000L)
                else -> SleepTimer()
            },
        )
    }

    // ------------------------------------------------------------------ engine events

    override fun onHeard(event: HeardEvent) {
        val r = ready ?: return
        scope.launch {
            val fresh = r.repo.recordHeardOnce("$sessionTag/${event.instanceId}", event.lineId, event.phase.web, event.atMs)
            if (fresh) r.repo.update { s -> WalkActions.credit(s, event.lineId, s.walk.mode, r.repo.today()) }
        }
    }

    override fun onBookmark(lineId: String, done: Boolean) {
        val route = route ?: return
        persistPoint(route, lineId, done)
    }

    private fun persistPoint(route: Route, lineId: String, done: Boolean) {
        val r = ready ?: return
        scope.launch { r.repo.update { s -> if (s.walk.id == lineId && s.walk.done == done) s else WalkActions.point(s, route, lineId, done) } }
    }

    override fun onCheckpoint(checkpoint: Checkpoint) {
        val key = planKey ?: return
        scope.launch { prefs.saveCheckpoint(checkpointJson(checkpoint, key)) }
    }

    override fun onDiagnostic(message: String) {
        Log.d(TAG, message)
    }

    fun release() = engine.release()

    fun currentLine(): Sentence? = engine.state.value.line

    companion object {
        private const val TAG = "LessonCoordinator"
        private const val TIME_POLL_MS = 2_000L
        private const val TIME_FLUSH_S = 30.0

        fun checkpointJson(c: Checkpoint, planKey: String): String = buildJsonObject {
            put("v", 1); put("lineId", c.lineId); put("islandId", c.islandId); put("routeIndex", c.routeIndex)
            put("clipIndex", c.clipIndex); put("inGap", c.inGap); put("offsetMs", c.offsetMs)
            put("remainingGapMs", c.remainingGapMs); put("revision", c.revision); put("bookmarkLineId", c.bookmarkLineId)
            put("done", c.done); put("savedAtMs", c.savedAtMs); put("plan", planKey)
        }.toString()

        fun parseCheckpoint(json: String): Pair<Checkpoint, String>? = runCatching {
            val o: JsonObject = RiJson.parseToJsonElement(json).jsonObject
            if (o["v"]?.jsonPrimitive?.int != 1) return null
            fun s(k: String) = o[k]!!.jsonPrimitive.content
            fun l(k: String) = s(k).toLong()
            Checkpoint(
                lineId = s("lineId"), islandId = s("islandId"), routeIndex = s("routeIndex").toInt(), clipIndex = s("clipIndex").toInt(),
                inGap = s("inGap").toBoolean(), offsetMs = l("offsetMs"), remainingGapMs = l("remainingGapMs"),
                revision = s("revision").toInt(), bookmarkLineId = s("bookmarkLineId"), done = s("done").toBoolean(), savedAtMs = l("savedAtMs"),
            ) to s("plan")
        }.getOrNull()
    }
}
