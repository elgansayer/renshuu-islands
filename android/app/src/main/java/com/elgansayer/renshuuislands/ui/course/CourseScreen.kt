package com.elgansayer.renshuuislands.ui.course

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.course.AtlasFilter
import com.elgansayer.renshuuislands.core.course.Course
import com.elgansayer.renshuuislands.core.course.CourseAtlas
import com.elgansayer.renshuuislands.core.course.CourseBook
import com.elgansayer.renshuuislands.core.course.CourseGo
import com.elgansayer.renshuuislands.core.course.CourseUi
import com.elgansayer.renshuuislands.core.course.Journey
import com.elgansayer.renshuuislands.core.walk.Lang
import com.elgansayer.renshuuislands.data.ContentStore
import com.elgansayer.renshuuislands.ui.AppModel
import com.elgansayer.renshuuislands.ui.EmptyNote
import com.elgansayer.renshuuislands.ui.PreviewPlayer
import com.elgansayer.renshuuislands.ui.QuietButton
import com.elgansayer.renshuuislands.ui.theme.Ri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * The guided course (journey.js): island map by level, unit lessons, checks, spoken recall, the
 * kana guide, the grammar guide and sentence search. Course levels are practice bands.
 */
@Composable
fun CourseScreen(
    model: AppModel,
    onBack: () -> Unit,
    onOpenIsland: (String) -> Unit,
    onOpenKanji: () -> Unit,
    onOpenDictionary: () -> Unit,
    onOpenExams: () -> Unit,
    onPlayFrom: (lineId: String) -> Unit,
) {
    val ready by model.ready.collectAsStateWithLifecycle()
    val content = ready?.content
    if (content == null) {
        Column { TopBar("Island map", null, onBack, null); EmptyNote("Opening the course…") }
        return
    }
    val journey = remember(content) { CourseData.journey(content) }
    val atlas = remember(journey) { CourseData.atlas(journey) }
    val scope = rememberCoroutineScope()
    val ui = rememberSaveable(saver = CourseUiState.Saver) { CourseUiState().also { it.pin(journey.course(model.learner.value)) } }
    val nav = CourseNav(onBack, onOpenIsland, onOpenKanji, onOpenDictionary, onOpenExams, onPlayFrom)
    val ctl = remember(journey, ui, scope) { CourseController(model, journey, atlas, ui, scope) }
    ctl.nav = nav
    val s by model.learner.collectAsStateWithLifecycle()
    // The island player moves `course.view/unit/part` to the line it plays; the open screen keeps
    // what the learner chose until they act here (see [CourseController.shown]).
    val shownState = remember(s, ui.view, ui.unit, ui.part) { ctl.shown(s) }
    val c = remember(shownState.course) { journey.course(shownState) }
    val writer = rememberWriter(model, s, c)
    DisposableEffect(ctl) { onDispose { ctl.stopAudio() } }

    val retell = ui.retell?.let(journey.book::unit)
    val chosen = c.view
    val view = when {
        retell != null -> "retell"
        chosen == "lesson" && journey.book.unit(c.unit) != null -> "lesson"
        chosen == "quiz" && c.quiz != null && journey.book.targets(c.quiz!!.type, c.quiz!!.key) != null -> "quiz"
        chosen in setOf("kana", "grammar", "words") -> chosen
        else -> "map"
    }
    BackHandler { if (view == "map") onBack() else ctl.act("map") }
    val full by rememberFullLines(content, if (view == "lesson") c.unit else null)

    val quizAt = c.quiz?.let { journey.position(it) } ?: 0
    // A new page, group or question starts at the top (journey.js `window.scrollTo`).
    val page = when (view) {
        "lesson", "retell" -> "${c.unit}/${c.part}"
        "quiz" -> "${c.quiz?.type}/${c.quiz?.key}/$quizAt"
        "kana" -> "${c.kanaRow}"
        "map" -> c.level
        else -> ""
    }
    val list = rememberSaveable(view, page, saver = LazyListState.Saver) { LazyListState() }
    val caption = when (view) {
        "lesson" -> journey.book.unit(c.unit)!!.let { "${it.level} · Island ${it.number} · ${journey.evidence(s, c, it)}" }
        "retell" -> "${retell!!.level} · Spoken recall"
        "quiz" -> journey.position(c.quiz!!).let { n ->
            val qs = journey.book.targets(c.quiz!!.type, c.quiz!!.key)!!
            if (n >= qs.size) journey.results(c, c.quiz!!).let { "${it.level} · ${it.score} / ${it.total}" } else "${qs[n].kind} · ${n + 1} of ${qs.size}"
        }
        "kana" -> "${c.kanaRows.size} / ${journey.book.syllabary.size} rows familiar"
        else -> null
    }
    Column(Modifier.fillMaxSize()) {
        TopBar(if (view == "map") "Back" else "Island map", caption, { if (view == "map") onBack() else ctl.act("map") }, if (ui.audio != null) ({ ctl.stopAudio() }) else null)
        LazyColumn(
            Modifier.fillMaxSize(), state = list,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (view) {
                "retell" -> retellView(ctl, s, c, retell!!, writer)
                "lesson" -> lessonView(ctl, s, c, writer, full)
                "quiz" -> quizView(ctl, s, c, writer)
                "kana" -> kanaView(ctl, c)
                "grammar" -> grammarView(ctl, s, c, writer, model.today())
                "words" -> wordsView(ctl, s, c, writer)
                else -> mapView(ctl, s, c, writer, model.today())
            }
        }
    }
}

@Composable
private fun TopBar(backLabel: String, caption: String?, onBack: () -> Unit, onStop: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = backLabel) }
        Text(caption ?: "Course", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = Ri.c.muted, maxLines = 2)
        if (onStop != null) QuietButton("Stop audio", onStop, icon = Icons.Filled.Stop)
    }
}

/** The six screen callbacks (app.js actions that leave the course). */
internal class CourseNav(
    val back: () -> Unit,
    val island: (String) -> Unit,
    val kanji: () -> Unit,
    val dictionary: () -> Unit,
    val exams: () -> Unit,
    val play: (String) -> Unit,
)

/** The course book and index, built once per content database. */
internal object CourseData {
    private var cached: Pair<ContentStore, Journey>? = null
    private var atlas: CourseAtlas? = null

    @Synchronized fun journey(content: ContentStore): Journey = cached?.takeIf { it.first === content }?.second
        ?: Journey(CourseBook.from(content, content.exams, content.syllabary)).also { cached = content to it; atlas = null }

    @Synchronized fun atlas(journey: Journey): CourseAtlas = atlas?.takeIf { it.journey === journey } ?: CourseAtlas(journey).also { atlas = it }
}

/** journey.js `ui`: screen-only state, kept across rotation. Nothing here is saved to the learner. */
@Stable
internal class CourseUiState {
    var retell by mutableStateOf<String?>(null)
    var model by mutableStateOf(false)
    var showAsk by mutableStateOf(false)
    var heardAsk by mutableStateOf(false)
    var heard by mutableStateOf(false)
    var order by mutableStateOf(shuffle())
    var hideSounds by mutableStateOf(false)
    var filter by mutableStateOf(AtlasFilter())
    var bulk by mutableStateOf(false)
    var selected by mutableStateOf<Set<String>>(emptySet())
    var lastSkipped by mutableStateOf<List<String>>(emptyList())
    var lexQuery by mutableStateOf("")
    var lexLevel by mutableStateOf("")
    var lexPage by mutableIntStateOf(0)
    var audio by mutableStateOf<String?>(null)
    /** The view on screen; null until the learner acts here (then the saved view is shown). */
    var view by mutableStateOf<String?>(null)
    var unit by mutableStateOf<String?>(null)
    var part by mutableIntStateOf(0)

    /** Keeps [c]'s view, unit and group on screen. */
    fun pin(c: Course) { view = c.view; unit = c.unit; part = c.part }

    fun course() = CourseUi(heard, retell, model, showAsk, heardAsk)

    /** `clearQuizUI`: new option order, question not yet heard. */
    fun newQuestion() { order = shuffle(); heard = false }

    companion object {
        /** journey.js:300 `shuffleOptions`: the correct option is index 0 in the data. */
        fun shuffle(): List<Int> = listOf(0, 1, 2).shuffled()

        val Saver = listSaver<CourseUiState, Any?>(
            save = { u ->
                listOf(
                    u.retell, u.model, u.showAsk, u.heardAsk, u.heard, ArrayList(u.order), u.hideSounds,
                    u.filter.query, u.filter.level, u.filter.topic, u.filter.status, u.filter.page,
                    u.bulk, ArrayList(u.selected), ArrayList(u.lastSkipped), u.lexQuery, u.lexLevel, u.lexPage, u.view, u.unit, u.part,
                )
            },
            restore = { a ->
                CourseUiState().apply {
                    retell = a[0] as String?; model = a[1] as Boolean; showAsk = a[2] as Boolean; heardAsk = a[3] as Boolean
                    heard = a[4] as Boolean; @Suppress("UNCHECKED_CAST") (a[5] as List<Int>).let { if (it.sorted() == listOf(0, 1, 2)) order = it }
                    hideSounds = a[6] as Boolean
                    filter = AtlasFilter(a[7] as String, a[8] as String, a[9] as String, a[10] as String, a[11] as Int)
                    bulk = a[12] as Boolean
                    @Suppress("UNCHECKED_CAST") run { selected = (a[13] as List<String>).toSet(); lastSkipped = a[14] as List<String> }
                    lexQuery = a[15] as String; lexLevel = a[16] as String; lexPage = a[17] as Int
                    view = a[18] as String?; unit = a[19] as String?; part = a[20] as Int
                }
            },
        )
    }
}

/** The view, unit and group on screen when an action started. */
internal data class Pin(val view: String?, val unit: String?, val part: Int)

/** One spoken item: Japanese course lines carry their ID for listening credit. */
internal data class Say(val text: String, val lang: Lang, val lineId: String? = null)

/** Runs `course-*` actions against the learner state and plays course audio (journey.js `handle`, `sound`). */
@Stable
internal class CourseController(
    val model: AppModel,
    val journey: Journey,
    val atlas: CourseAtlas,
    val ui: CourseUiState,
    private val scope: CoroutineScope,
) {
    lateinit var nav: CourseNav
    private var audioToken = 0
    val book: CourseBook get() = journey.book
    private val state: UserState get() = model.learner.value

    fun act(name: String, id: String = "") {
        when (name) {
            "audio" -> return audio(id)
            "model" -> { ui.model = true; return }
            "show-ask" -> { ui.showAsk = true; return }
            "ask" -> return ask()
            "mask" -> { ui.hideSounds = !ui.hideSounds; return }
            "sample" -> { book.sentence(id)?.let { listen(id, listOf(Say(it.ttsText, Lang.JA, it.id))) }; return }
            "walk" -> { stopAudio(); nav.play(id); return }
            "choose-island" -> { stopAudio(); nav.island(id); return }
            "kanji-open" -> { stopAudio(); nav.kanji(); return }
            "wordlist-open" -> { stopAudio(); nav.dictionary(); return }
            "exam-home" -> { stopAudio(); nav.exams(); return }
            "lex-drill" -> { go(CourseGo.Review(id.split(',').filter { it in book.coreIds })); return }
        }
        stopAudio()
        val flags = ui.course()
        val day = model.today()
        // The commit below runs after the pin moves, so both runs use the view as it was.
        val pin = Pin(ui.view, ui.unit, ui.part)
        val pre = journey.handle(shown(state, pin), name, id, day, flags) ?: return
        pre.go?.let { go(it); return }
        ui.pin(journey.course(pre.state))
        if (name in setOf("level", "map", "grammar", "words")) {
            ui.filter = AtlasFilter(); ui.bulk = false; ui.selected = emptySet()
            ui.lexQuery = ""; ui.lexPage = 0; ui.lexLevel = ""
        }
        if (pre.clearQuiz) ui.newQuestion()
        if (pre.retell != null) { ui.retell = pre.retell; ui.model = false; ui.showAsk = false; ui.heardAsk = false }
        else if (name != "kanji") ui.retell = null
        commit { s -> journey.handle(shown(s, pin), name, id, day, flags)?.let { it.state to it.toast } }
    }

    /**
     * The learner state with the view, unit and group on screen, so the screen does not move while
     * the island player plays and actions act on what the learner sees.
     */
    fun shown(s: UserState, pin: Pin = Pin(ui.view, ui.unit, ui.part)): UserState {
        val v = pin.view ?: return s
        val c = journey.course(s)
        val u = book.unit(pin.unit)
        val part = if (u != null) pin.part.coerceIn(0, book.lastPart(u)) else 0
        val view = if (v in Course.SAVED_VIEWS) v else c.view
        if (c.view == view && c.unit == u?.id && c.part == part) return s
        return s.copy(course = c.copy(view = view, unit = u?.id, part = part).toJson())
    }

    /** Applies a change to the saved learner state, then shows its toast. */
    fun commit(change: (UserState) -> Pair<UserState, String?>?) {
        var toast: String? = null
        val job = model.update { s -> change(s)?.let { (next, t) -> toast = t; next } ?: s }
        scope.launch { job.join(); toast?.let(model::toast) }
    }

    /** `multi-skip`, `multi-restore`, `undo-batch` (journey.js:454). */
    fun bulk(ids: Collection<String>, skip: Boolean, undo: Boolean = false) {
        stopAudio()
        val list = ids.toList()
        val pin = Pin(ui.view, ui.unit, ui.part)
        commit { s -> journey.bulk(shown(s, pin), list, skip).let { (step, changed) -> if (!undo) ui.lastSkipped = changed else ui.lastSkipped = emptyList(); step.state to step.toast } }
        ui.selected = emptySet(); ui.bulk = false
    }

    private fun go(g: CourseGo) {
        stopAudio()
        when (g) {
            is CourseGo.Study -> nav.island(g.islandId)
            is CourseGo.Review -> if (g.ids.isNotEmpty()) model.toast("Your due sentences are waiting in the Review tab.")
            is CourseGo.Build -> nav.island(g.parent)
        }
    }

    // ---- audio (journey.js:388 `sound`, app.js:83 `listenCourse`) ---------------------------

    fun stopAudio() {
        if (ui.audio == null) return
        audioToken++
        ui.audio = null
        model.preview.stop()
    }

    /** Plays [items] one after another; each completed Japanese course line earns listening credit. */
    fun listen(key: String, items: List<Say>, onDone: (Boolean) -> Unit = {}) {
        stopAudio()
        if (items.isEmpty()) { onDone(false); return }
        val token = ++audioToken
        ui.audio = key
        fun step(i: Int) {
            if (token != audioToken) { onDone(false); return }
            if (i == items.size) { ui.audio = null; onDone(true); return }
            val item = items[i]
            model.preview.play("course:$key:$i", listOf(PreviewPlayer.Part(item.text, item.lang, null))) { ok ->
                if (!ok || token != audioToken) {
                    if (token == audioToken) ui.audio = null
                    onDone(false)
                    return@play
                }
                val id = item.lineId
                if (id != null && item.lang == Lang.JA) {
                    val day = model.today()
                    model.update { s -> journey.creditListen(s, id, day) }
                }
                scope.launch { step(i + 1) }
            }
        }
        step(0)
    }

    private fun audio(id: String) {
        val s = shown(state)
        val c = journey.course(s)
        val q = c.quiz
        val setAside = "These lines are set aside. Bring one back to listen."
        when {
            id.startsWith("review-english-") && q != null -> {
                val n = id.removePrefix("review-english-").toIntOrNull() ?: return
                if (n !in q.answers.indices || (!journey.finished(q) && !(q.feedback && n == q.answers.size - 1))) return
                val text = book.targets(q.type, q.key)?.getOrNull(n)?.english?.takeIf { it.isNotEmpty() } ?: return
                listen(id, listOf(Say(text, Lang.EN)))
            }
            id == "follow-english" -> {
                val u = book.unit(ui.retell) ?: return
                if (ui.showAsk && u.followEn.isNotEmpty()) listen(id, listOf(Say(u.followEn, Lang.EN)))
            }
            id == "english-pair" || id == "english-whole" -> {
                if (c.view != "lesson") return
                val lines = journey.englishPlaylist(s, c, id)
                if (lines.isEmpty()) model.toast(setAside) else listen(id, lines.map { Say(it.english, Lang.EN) })
            }
            id == "question" && q != null -> {
                val n = journey.position(q)
                val item = book.targets(q.type, q.key)?.getOrNull(n) ?: return
                if (q.type in setOf("later", "grammar-test") && item.kind == "Language") return
                listen(id, listOf(Say(item.written, Lang.JA))) { ok ->
                    val now = journey.course(state)
                    if (ok && now.quiz?.type == q.type && now.quiz?.key == q.key && now.quiz?.answers?.size == n && now.quiz?.feedback == false && now.view == "quiz") ui.heard = true
                }
            }
            id.startsWith("kana") -> {
                val pair = book.syllabary.getOrNull(c.kanaRow)?.pairs?.getOrNull(id.removePrefix("kana").toIntOrNull() ?: -1) ?: return
                listen(id, listOf(Say(pair.tts, Lang.JA)))
            }
            book.unit(c.unit) != null -> {
                val lines = journey.playlist(s, c, id)
                if (lines.isEmpty()) { model.toast(setAside); return }
                val key = c.unit
                listen(id, lines.map { Say(it.ttsText, Lang.JA, it.id) }) { ok ->
                    // A completed single line becomes the lesson bookmark (journey.js:426).
                    model.update { st -> val v = shown(st); val next = journey.afterLineAudio(v, key, id, ok); if (next === v) st else next }
                }
            }
        }
    }

    /** `ask`: the follow-up question in Japanese; hearing it to the end unlocks "Also answered". */
    private fun ask() {
        val u = book.unit(ui.retell) ?: return
        listen("ask", listOf(Say(u.follow, Lang.JA))) { ok -> if (ok && ui.retell == u.id) ui.heardAsk = true }
    }
}
