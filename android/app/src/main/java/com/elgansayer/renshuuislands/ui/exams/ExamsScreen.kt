package com.elgansayer.renshuuislands.ui.exams

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.elgansayer.renshuuislands.core.exams.ExamCentre
import com.elgansayer.renshuuislands.core.exams.ExamsState
import com.elgansayer.renshuuislands.core.exams.PaperBank
import com.elgansayer.renshuuislands.core.walk.Lang
import com.elgansayer.renshuuislands.ui.AppModel
import com.elgansayer.renshuuislands.ui.EmptyNote
import com.elgansayer.renshuuislands.ui.PreviewPlayer
import com.elgansayer.renshuuislands.ui.theme.Ri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Exam centre (web exam.js): level choice, practice, timed mocks with wall-clock section deadlines,
 * diagnostics, mistake reviews, results and history. Learner data lives in `UserState.exams` in the
 * web shape; screen-only choices (which view is open) live in [ExamController].
 */
@Composable
fun ExamsScreen(
    model: AppModel, onBack: () -> Unit,
    /** Opens the kanji journey on a selection (web `kanji-text`) or on a level's mistakes (`kanji-missed`). */
    onStudyKanji: (chars: List<String>, title: String, missedLevel: String?) -> Unit = { _, _, _ -> },
    /** Opens a suggested island (web `course-open`). */
    onOpenIsland: (String) -> Unit = {},
) {
    val ready by model.ready.collectAsState()
    val content = ready?.content
    if (content == null) {
        Column { TopBar(onBack); EmptyNote("Loading the exam papers…") }
        return
    }
    val centre = remember(content) { ExamCentre(PaperBank.of(content.papers)) }
    val scope = rememberCoroutineScope()
    val ctl = rememberSaveable(centre, saver = ExamController.saver(model, centre, scope)) { ExamController(model, centre, scope) }
    ctl.studyKanji = onStudyKanji
    ctl.openIsland = onOpenIsland
    val learner by model.learner.collectAsState()
    val exams = remember(learner.exams) { ctl.load(learner.exams) }
    // Only the clock text reads this, so the rest of the screen does not recompose every tick.
    val now = remember { mutableLongStateOf(ctl.now()) }
    var synced by rememberSaveable { mutableStateOf(false) }

    // Opening the centre without an attempt follows the course level (app.js setTab).
    LaunchedEffect(Unit) {
        if (synced) return@LaunchedEffect
        synced = true
        model.update { s ->
            val e = ctl.load(s.exams)
            val n = if (e.active == null) centre.setLevel(e, s.courseLevel) else e
            if (n === e) s else s.copy(exams = n.toJson())
        }
    }
    DisposableEffect(Unit) { onDispose { ctl.stopAudio() } }

    // The section clock: wall-clock based, so it is right after the app was away or restarted.
    val active = exams.active
    val running = active != null && active.timed && !active.pause
    LaunchedEffect(running, active?.until) {
        while (running) {
            val t = ctl.now()
            now.longValue = t
            if (centre.isExpired(active, t)) { ctl.act { it }; break }
            delay(500)
        }
    }
    // Every action first closes a section whose time has run out (exam.js handle -> elapsed).
    LaunchedEffect(Unit) { ctl.act { it } }

    val view = ctl.view(exams)
    val back = { if (view is ExamView.Home) onBack() else ctl.goHome() }
    BackHandler(enabled = view !is ExamView.Home) { ctl.goHome() }

    Column(Modifier.fillMaxSize()) {
        TopBar(back)
        val scrollKey: Any = when (view) {
            is ExamView.Running -> "run-${view.run.at}-${view.run.pause}-${view.run.mode}"
            is ExamView.Results -> "result-${view.index}"
            is ExamView.Preview -> "preview-${view.form}"
            ExamView.Home -> "home"
        }
        key(scrollKey) {
            Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier.widthIn(max = 760.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    when (view) {
                        ExamView.Home -> ExamHome(ctl, exams)
                        is ExamView.Preview -> ExamPreview(ctl, exams.level, view.form)
                        is ExamView.Running -> if (view.run.pause) ExamBreak(ctl, view.run) else ExamRunner(ctl, view.run) { now.longValue }
                        is ExamView.Results -> ExamResults(ctl, exams, view.index)
                    }
                }
            }
        }
    }
}

@Composable
private fun TopBar(onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onBack, Modifier.semantics { contentDescription = "Back" }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
        Text("Exam centre", Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium, color = Ri.c.text)
    }
}

internal sealed interface ExamView {
    data object Home : ExamView
    data class Preview(val form: Int) : ExamView
    data class Running(val run: com.elgansayer.renshuuislands.core.exams.ExamRun) : ExamView
    data class Results(val index: Int) : ExamView
}

/**
 * Screen state and actions. Mirrors exam.js `ui.exam*` flags and `handle()`: every action stops
 * exam audio, closes an expired section first, then applies a pure [ExamCentre] transition and
 * saves through [AppModel.update].
 */
internal class ExamController(val model: AppModel, val centre: ExamCentre, private val scope: CoroutineScope) {
    var studyKanji: (List<String>, String, String?) -> Unit = { _, _, _ -> }
    var openIsland: (String) -> Unit = {}
    var home by mutableStateOf(false)
    var result by mutableStateOf<Int?>(null)
    var preview by mutableStateOf<Int?>(null)
    var showAll by mutableStateOf(false)
    var discard by mutableStateOf(false)
    var confirm by mutableStateOf(false)
    var drills by mutableStateOf(false)
    var warning by mutableStateOf("")
    /** Which exam control is speaking ("listen", "test", "read", ...), or null. */
    var audio by mutableStateOf<String?>(null)
        private set
    private var audioJob: Job? = null
    private var seq = 0

    fun now(): Long = model.graph.clock.nowMs()
    fun today(): String = model.today()
    fun load(json: kotlinx.serialization.json.JsonObject): ExamsState = centre.load(json, now(), today())

    fun view(e: ExamsState): ExamView {
        val r = result
        val p = preview
        return when {
            r != null && r in e.history.indices -> ExamView.Results(r)
            e.active != null && !home -> ExamView.Running(e.active!!)
            p != null && p in 0 until 5 && e.active == null -> ExamView.Preview(p)
            else -> ExamView.Home
        }
    }

    fun goHome() { stopAudio(); warning = ""; home = true; result = null; preview = null; discard = false; confirm = false }
    fun resume() { stopAudio(); warning = ""; home = false; result = null; discard = false }
    fun showResult(i: Int) { stopAudio(); warning = ""; result = i; showAll = false }

    /** Applies [f] to the saved exam state. Returns immediately; the save is serialised by the repository. */
    fun act(f: (ExamsState) -> ExamsState) {
        stopAudio()
        warning = ""
        model.update { s ->
            val now = now()
            val today = today()
            val e = centre.load(s.exams, now, today)
            val expired = centre.expire(e, now, today)
            val n = if (expired !== e) expired.also { model.toast("Time is up. Your answers have been saved.") } else f(e)
            if (n === e) return@update s
            val before = e.active
            val after = n.active
            when {
                before != null && after == null && n.history !== e.history -> {
                    result = 0; home = false; showAll = false; confirm = false
                }
                before == null && after != null -> { home = false; result = null; preview = null; confirm = false }
                before != null && after != null && (before.pause != after.pause || before.at != after.at) -> confirm = false
            }
            s.copy(exams = n.toJson())
        }
    }

    fun start(f: (ExamsState, Long, String, Random) -> ExamsState) { act { f(it, now(), today(), Random.Default) }; preview = null }

    fun stopAudio() {
        audioJob?.cancel()
        audioJob = null
        if (audio != null) { audio = null; model.preview.stop() }
    }

    /**
     * Speaks [texts] and calls [onDone] only after a COMPLETED play: a play stopped by another
     * action, or one whose voice failed (the preview player reports completion explicitly), never
     * counts. This is what keeps a timed listening item to one completed play.
     */
    fun speak(kind: String, texts: List<Pair<String, Lang>>, onDone: () -> Unit = {}) {
        stopAudio()
        warning = ""
        if (texts.isEmpty()) return
        val key = "exam/$kind/${seq++}"
        audio = kind
        audioJob = scope.launch {
            val completed = kotlinx.coroutines.CompletableDeferred<Boolean>()
            model.preview.play(key, texts.map { (t, l) -> PreviewPlayer.Part(t, l, null) }) { completed.complete(it) }
            val ok = completed.await()
            audio = null
            audioJob = null
            if (!ok) warning = "Audio did not finish. Check your Japanese voice in Settings and try again." else onDone()
        }
    }

    fun checkAudio() = speak("test", listOf(ExamCentre.AUDIO_CHECK to Lang.JA))

    companion object {
        fun saver(model: AppModel, centre: ExamCentre, scope: CoroutineScope) = Saver<ExamController, List<Any>>(
            save = { listOf(it.home, it.result ?: -1, it.preview ?: -1, it.showAll, it.drills) },
            restore = { v ->
                ExamController(model, centre, scope).apply {
                    home = v[0] as Boolean; result = (v[1] as Int).takeIf { it >= 0 }; preview = (v[2] as Int).takeIf { it >= 0 }
                    showAll = v[3] as Boolean; drills = v[4] as Boolean
                }
            },
        )
    }
}
