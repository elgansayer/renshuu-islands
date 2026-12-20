package com.elgansayer.shimasanpo.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elgansayer.shimasanpo.core.ai.AiIslands
import com.elgansayer.shimasanpo.core.ai.AiReport
import com.elgansayer.shimasanpo.core.audio.Wav
import com.elgansayer.shimasanpo.core.backup.UserState
import com.elgansayer.shimasanpo.core.builder.IslandBuilder
import com.elgansayer.shimasanpo.core.content.Island
import com.elgansayer.shimasanpo.core.content.Sentence
import com.elgansayer.shimasanpo.core.lesson.LessonRules
import com.elgansayer.shimasanpo.core.playback.RenderRequest
import com.elgansayer.shimasanpo.core.progress.Progress
import com.elgansayer.shimasanpo.core.session.Study
import com.elgansayer.shimasanpo.core.walk.ClipPlanner
import com.elgansayer.shimasanpo.core.walk.Lang
import com.elgansayer.shimasanpo.core.walk.Section
import com.elgansayer.shimasanpo.ui.AppModel
import com.elgansayer.shimasanpo.ui.EmptyNote
import com.elgansayer.shimasanpo.ui.Heading
import com.elgansayer.shimasanpo.ui.IslandArtwork
import com.elgansayer.shimasanpo.ui.Kicker
import com.elgansayer.shimasanpo.ui.PreviewPlayer
import com.elgansayer.shimasanpo.ui.PrimaryButton
import com.elgansayer.shimasanpo.ui.QuietButton
import com.elgansayer.shimasanpo.ui.RiCard
import com.elgansayer.shimasanpo.ui.SecondaryButton
import com.elgansayer.shimasanpo.ui.Tag
import com.elgansayer.shimasanpo.ui.isFavourite
import com.elgansayer.shimasanpo.ui.isParked
import com.elgansayer.shimasanpo.ui.islandColor
import com.elgansayer.shimasanpo.ui.islandOf
import com.elgansayer.shimasanpo.ui.lesson.PatternsTab
import com.elgansayer.shimasanpo.ui.lesson.StudyTab
import com.elgansayer.shimasanpo.ui.lesson.rememberLessonRunner
import com.elgansayer.shimasanpo.ui.lesson.rememberPatternsUi
import com.elgansayer.shimasanpo.ui.lesson.rememberStudyUi
import com.elgansayer.shimasanpo.ui.lesson.shown
import com.elgansayer.shimasanpo.ui.linesOf
import com.elgansayer.shimasanpo.ui.retire
import com.elgansayer.shimasanpo.ui.theme.Ri
import com.elgansayer.shimasanpo.ui.toggleFavourite
import java.io.File
import com.elgansayer.shimasanpo.ui.ai.ReportAiDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

fun UserState.kanaOnly(): Boolean = (course["kanji"] as? JsonPrimitive)?.booleanOrNull != true

@Composable
fun IslandScreen(
    model: AppModel, islandId: String, onBack: () -> Unit, openPlayer: () -> Unit, openVoices: () -> Unit,
    /**
     * Optional start point (web actions that open the island page): "study", "study:<lineId>"
     * (`jump`), "patterns", "two-story" or "short-listening-check".
     */
    entry: String? = null,
    /** Focus mode changed (app.js:604): the app shell can hide its own navigation bar. */
    onFocusChange: (Boolean) -> Unit = {},
) {
    val ready by model.ready.collectAsStateWithLifecycle()
    val s by model.learner.collectAsStateWithLifecycle()
    val content = ready?.content ?: return
    val island = content.islandOf(s, islandId)
    val t = Ri.c
    if (island == null) { EmptyNote("This island is no longer available."); return }
    val lines = remember(islandId, s.customSentences) { content.linesOf(s, islandId) }
    // Study, Recall and Practice need tokens, blanks and notes, which the light catalogue omits.
    val full by produceState<List<Sentence>?>(null, islandId, s.customSentences) {
        value = withContext(Dispatchers.IO) {
            val built = runCatching { content.fullLines(islandId) }.getOrDefault(emptyList()).ifEmpty { content.builtinLines(islandId) }
            built + s.sentences.filter { it.islandId == islandId }
        }
    }
    val deck = full ?: lines
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var focus by rememberSaveable { mutableStateOf(false) }
    /** Bumped when the deck settings or a line's difficulty change: Recall and Practice restart (app.js:706, 828). */
    var deckGen by rememberSaveable { mutableIntStateOf(0) }
    var practiceStart by rememberSaveable { mutableStateOf<String?>(null) }
    val study = rememberStudyUi()
    val patterns = rememberPatternsUi()
    val runner = rememberLessonRunner(model)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }
    var reporting by remember { mutableStateOf(false) }
    // app.js `exportFile` puts a UTF-8 BOM before every export, so the file matches the website's Anki CSV byte for byte.
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) scope.launch { writeText(context, uri, "\uFEFF" + IslandBuilder.csv(lines)); model.toast("Anki CSV saved.") }
    }
    val wavLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/wav")) { uri ->
        if (uri != null) scope.launch { exportAudio(model, context, uri, island, lines.filterNot { s.isParked(it.id) }) }
    }

    fun selectTab(i: Int) {
        if (i == tab) return
        runner.stop()
        tab = i
        WEB_TABS[i]?.let { w -> if (model.learner.value.tab != w) model.update { it.copy(tab = w) } }
    }

    fun jumpTo(id: String) {
        runner.stop()
        val j = LessonRules.jump(model.learner.value, deck, id, fromStudyTab = tab == STUDY, stage = study.stage(model.learner.value), day = model.today())
        model.update { LessonRules.jump(it, deck, id, tab == STUDY, study.stage(it), model.today()).state }
        study.chosen = j.stage; study.index = j.index; study.word = -1; study.peek = false
        selectTab(STUDY)
    }

    // app.js:72 `setIsland`: this island becomes the active one; a level filter it cannot match is cleared.
    LaunchedEffect(islandId) {
        val cur = model.learner.value
        val next = LessonRules.levelFilterOnOpen(cur, lines).let { if (it.activeIslandId != islandId) it.copy(activeIslandId = islandId) else it }
        if (next != cur) model.update { st -> LessonRules.levelFilterOnOpen(st, lines).copy(activeIslandId = islandId) }
    }
    var entryDone by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(entry, deck) {
        if (entryDone || entry == null) return@LaunchedEffect
        if (entry.startsWith("study:") && deck.none { it.id == entry.removePrefix("study:") }) return@LaunchedEffect
        entryDone = true
        when {
            entry == "study" -> selectTab(STUDY)
            entry.startsWith("study:") -> jumpTo(entry.removePrefix("study:"))
            entry == "patterns" -> selectTab(PATTERNS)
            entry == "two-story" -> { patterns.twoStory(); selectTab(PATTERNS) }
            entry == "short-listening-check" -> {
                // app.js:709: a two-question listening round.
                model.update { LessonRules.withSetting(it, "practiceRound", "2") }
                practiceStart = Study.Mode.LISTENING.web; deckGen++
                selectTab(PRACTICE)
            }
        }
    }
    // app.js:865: Escape (Back) leaves focus mode first.
    BackHandler(enabled = focus) { focus = false }
    val focusChanged by rememberUpdatedState(onFocusChange)
    LaunchedEffect(focus) { focusChanged(focus) }
    DisposableEffect(Unit) { onDispose { focusChanged(false) } }

    Column {
        if (focus) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(TABS[tab], Modifier.weight(1f).padding(start = 8.dp), style = MaterialTheme.typography.labelLarge, color = t.muted)
                SecondaryButton("Exit focus", { focus = false }, icon = Icons.Filled.CenterFocusStrong)
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onBack, Modifier.semantics { contentDescription = "Back" }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                Text(island.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 1)
                // app.js:604 `focus`: hide the page chrome and keep the practice.
                IconButton({ focus = true }, Modifier.semantics { contentDescription = "Enter focus mode" }) { Icon(Icons.Filled.CenterFocusStrong, null) }
                Column {
                    QuietButton("More", { menu = true })
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem({ Text("Export Anki CSV") }, { menu = false; csvLauncher.launch("Shima-Sanpo-${island.id}.csv") })
                        DropdownMenuItem({ Text("Export island audio (WAV)") }, { menu = false; wavLauncher.launch("Shima-Sanpo-${island.id}.wav") })
                        DropdownMenuItem({ Text("Pre-render audio for offline") }, { menu = false; scope.launch { prerender(model, island, lines) } })
                        val skipped = island.id in s.retired
                        DropdownMenuItem({ Text(if (skipped) "Bring back this island" else "I know this island · skip it") }, {
                            menu = false; model.update { it.retire(island.id, !skipped) }; deckGen++
                            model.toast(if (skipped) "Island brought back." else "Island skipped. You can bring it back from Islands.")
                        })
                        if (island.custom) DropdownMenuItem({ Text("Report AI content") }, { menu = false; reporting = true })
                        if (island.custom) DropdownMenuItem({ Text("Delete this personal island") }, {
                            menu = false
                            model.update { st -> AiIslands.removeIsland(st, island.id) }
                            onBack()
                        })
                    }
                }
            }
            PrimaryScrollableTabRow(selectedTabIndex = tab, containerColor = t.bg, edgePadding = 12.dp) {
                TABS.forEachIndexed { i, label -> Tab(tab == i, { selectTab(i) }, text = { Text(label) }) }
            }
        }
        val deckKey = listOf(deckGen, LessonRules.deckFocus(s), LessonRules.levelFilter(s), LessonRules.sessionSize(s), full != null)
        val day = model.today()
        when (tab) {
            LINES -> LinesTab(model, s, island, lines, openPlayer, onStudy = ::jumpTo, onParkChange = { study.index = 0; deckGen++ })
            STUDY -> StudyTab(model, s, island, deck, study, runner, focus, onDeckChange = { deckGen++ }, onExploreIslands = onBack)
            RECALL -> key(deckKey) { RecallTab(model, s, deck, LessonRules.studyDeck(s, deck, day)) }
            PRACTICE -> key(deckKey) {
                PracticePanel(
                    model, s, LessonRules.studyDeck(s, deck, day),
                    lines + content.courseIslands.filter { it.level == island.level }.take(8).flatMap { content.builtinLines(it.id) },
                    excludeParked = false, initialMode = Study.Mode.entries.firstOrNull { it.web == practiceStart },
                )
            }
            else -> PatternsTab(model, s, patterns, runner, focus)
        }
    }
    if (reporting) {
        ReportAiDialog(
            model, AiReport.Feature.ISLAND, AiIslands.reportText(s, island.id) ?: island.name, removes = true,
            onDismiss = { reporting = false },
        ) {
            reporting = false
            model.update { st -> AiIslands.removeIsland(st, island.id) }
            onBack()
        }
    }
}

private const val LINES = 0
private const val STUDY = 1
private const val RECALL = 2
private const val PRACTICE = 3
private const val PATTERNS = 4
private val TABS = listOf("Lines", "Study", "Recall", "Practice", "Patterns")
/** The web's `S.tab` for each tab (saved so the website opens the same place); Lines has none. */
private val WEB_TABS = listOf(null, "shadow", "recall", "practice", "patterns")

@Composable
private fun LinesTab(
    model: AppModel, s: UserState, island: Island, lines: List<Sentence>, openPlayer: () -> Unit,
    onStudy: (String) -> Unit, onParkChange: () -> Unit,
) {
    val t = Ri.c
    val playing by model.preview.playing.collectAsStateWithLifecycle()
    val kanaOnly = s.kanaOnly()
    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(Modifier.widthIn(max = 860.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IslandArtwork(islandColor(island.color, island.level), island.level, Modifier.size(width = 150.dp, height = 98.dp))
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Tag(if (island.custom) "Personal island" else island.level)
                        Heading(island.name)
                        Text(island.kana, color = t.accent)
                    }
                }
                if (island.description.isNotBlank()) Text(island.description, color = t.muted)
                island.grammar?.takeIf { it.isNotBlank() }?.let { Text("Grammar · $it", color = t.blue, style = MaterialTheme.typography.bodySmall) }
                val first = lines.firstOrNull { !s.isParked(it.id) }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton("Play from line 1", { first?.let { model.playFrom(it.id); openPlayer() } }, icon = Icons.Filled.Headphones, enabled = first != null)
                    SecondaryButton("Play this island only", { first?.let { model.playFrom(it.id, com.elgansayer.shimasanpo.core.walk.WalkScope.ISLAND); openPlayer() } }, enabled = first != null)
                }
                if (first == null) Text("These lines are set aside. Bring one back to listen.", color = t.muted)
            }
        }
        itemsIndexed(lines, key = { _, l -> l.id }) { i, l ->
            val parked = s.isParked(l.id)
            RiCard(Modifier.widthIn(max = 860.dp), padding = 16.dp, highlighted = s.walk.id == l.id) {
                Row(verticalAlignment = Alignment.Top) {
                    Text("${i + 1}", color = t.faint, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(end = 10.dp, top = 4.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if (kanaOnly) LessonRules.kana(l, LessonRules.spacing(s)) else l.ttsText, fontSize = jaSize(s.settingNumber("fontSize")).times(0.75f).sp, fontWeight = FontWeight.Medium, color = if (parked) t.faint else t.text)
                        if (!kanaOnly) Text(LessonRules.kana(l, LessonRules.spacing(s)), color = t.accent, style = MaterialTheme.typography.bodySmall)
                        if (s.settingBool("romaji")) Text(l.romaji, color = t.muted, style = MaterialTheme.typography.bodySmall)
                        Text(l.english, color = t.muted)
                        l.patternNote?.takeIf { it.isNotBlank() }?.let { Text(it, color = t.faint, style = MaterialTheme.typography.bodySmall) }
                    }
                    IconButton({ model.update { it.toggleFavourite(l.id) } }, Modifier.semantics { contentDescription = if (s.isFavourite(l.id)) "Remove from favourites" else "Add to favourites" }) {
                        Icon(if (s.isFavourite(l.id)) Icons.Filled.Star else Icons.Filled.StarBorder, null, tint = t.gold)
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    // A course lesson's "Japanese" (journey.js `audio` -> app.js `listenCourse`): a completed
                    // play is a listen and the first one schedules tomorrow's review. Never a known mark.
                    QuietButton(if (playing == "${l.id}/ja-JP") "Playing…" else "Japanese", {
                        model.preview.play("${l.id}/ja-JP", listOf(PreviewPlayer.Part(l.ttsText, Lang.JA, null))) { done ->
                            if (done) model.update { LessonRules.heardCourse(it, l.id, model.today()) }
                        }
                    }, icon = Icons.AutoMirrored.Filled.VolumeUp)
                    QuietButton("English", { model.preview.line(l, Lang.EN) }, icon = Icons.AutoMirrored.Filled.VolumeUp, color = t.muted)
                    QuietButton("Play from here", { model.playFrom(l.id); openPlayer() }, icon = Icons.Filled.PlayArrow)
                    // app.js:726 `jump`: open this line in the Study tab.
                    QuietButton("Study", { onStudy(l.id) }, icon = Icons.Filled.School)
                    QuietButton(if (parked) "Bring back" else "I know this", {
                        model.update { st ->
                            val p = Progress.mark(st.progress, l.id, if (parked) "restore" else "easy", model.today())
                            val c = if (parked) st.comprehension else st.comprehension + (l.id to maxOf(2, st.comprehension[l.id] ?: 0))
                            st.copy(progress = p, comprehension = c)
                        }
                        // journey.js:533 `park` restarts the Study, Recall and Practice positions.
                        onParkChange()
                    }, color = t.muted)
                }
            }
        }
        item { Spacer(Modifier.height(32.dp)) }
    }
}

@Composable
private fun RecallTab(model: AppModel, s: UserState, lines: List<Sentence>, studyDeck: List<Sentence>) {
    val t = Ri.c
    // app.js:537 `recallDeck`: the study deck (sentence set, level), shuffled, cut to the session size.
    val deck = remember { studyDeck }
    var queue by rememberSaveable { mutableStateOf(LessonRules.recallQueue(deck, s, kotlin.random.Random.Default)) }
    var at by rememberSaveable { mutableIntStateOf(0) }
    var reveal by remember { mutableStateOf(false) }
    var hint by remember { mutableStateOf(false) }
    var grades by remember { mutableStateOf(listOf<com.elgansayer.shimasanpo.core.session.Study.Grade>()) }
    if (deck.isEmpty()) { EmptyNote("Start with a few sentences."); return }
    Column(Modifier.padding(16.dp).widthIn(max = 860.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (at >= queue.size) {
            Heading("You showed up. That counts.")
            val e = grades.count { it.name == "EASY" }; val h = grades.count { it.name == "HARD" }; val m = grades.count { it.name == "MISSED" }
            Text("$e easy · $h hard · $m missed", color = t.muted)
            PrimaryButton("Practise again", { at = 0; grades = emptyList(); queue = LessonRules.recallQueue(deck, model.learner.value, kotlin.random.Random.Default) })
            return@Column
        }
        val l = lines.firstOrNull { it.id == queue[at] } ?: deck.first { it.id == queue[at] }
        Kicker("Card ${at + 1} of ${queue.size}")
        RiCard {
            Text(l.english, style = MaterialTheme.typography.titleLarge, color = t.text)
            Spacer(Modifier.height(8.dp))
            if (reveal) {
                Text(shown(l, s), fontSize = jaSize(s.settingNumber("fontSize")).sp, lineHeight = (jaSize(s.settingNumber("fontSize")) * 1.5f).sp, color = t.text)
                if (!s.kanaOnly()) Text(LessonRules.kana(l, LessonRules.spacing(s)), color = t.accent)
                if (s.settingBool("romaji")) Text(l.romaji, color = t.muted)
            } else if (hint) Text((l.tokens.firstOrNull()?.kana ?: "") + "…", color = t.accent)
            else Text("Say it in Japanese, then reveal the answer.", color = t.faint)
        }
        if (!reveal) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton("First-word hint", { hint = true }, enabled = !hint)
            PrimaryButton("Reveal answer", { reveal = true; if (s.settingBool("autoAudio")) model.preview.line(l, Lang.JA) })
            QuietButton("Hear English", { model.preview.line(l, Lang.EN) })
        }
        // app.js:539 recall tools: the mic check sits beside the hint and reveal, before the answer shows.
        if (!reveal) com.elgansayer.shimasanpo.ui.ai.SpeakingCheck(model, l.ttsText)
        else {
            Text("How did that feel?", color = t.text)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (g in com.elgansayer.shimasanpo.core.session.Study.Grade.entries) {
                    SecondaryButton(when (g.name) { "MISSED" -> "Missed"; "HARD" -> "Hard"; else -> "Easy" }, {
                        val usedHint = hint
                        model.update { st -> com.elgansayer.shimasanpo.core.session.Study.gradeRecall(st, l.id, g, usedHint, model.today()) }
                        if (g.name == "EASY" && usedHint) model.toast("Saved as supported practice. Try without a hint when you are ready.")
                        if (g.name == "MISSED") queue = queue.toMutableList().also { it.add(minOf(at + 3, it.size), l.id) }
                        grades = grades + g; at++; reveal = false; hint = false
                    })
                }
                QuietButton("Listen again", { model.preview.line(l, Lang.JA) })
            }
        }
    }
}

@Composable
fun PracticePanel(
    model: AppModel, s: UserState, lines: List<Sentence>, pool: List<Sentence>,
    /** False when [lines] is already the web's `studyDeck` (which keeps parked lines for "All"). */
    excludeParked: Boolean = true,
    initialMode: Study.Mode? = null,
) {
    val t = Ri.c
    val open = if (excludeParked) lines.filterNot { s.isParked(it.id) } else lines
    var mode by rememberSaveable { mutableStateOf(initialMode ?: Study.Mode.BLANK) }
    var round by remember(mode) { mutableStateOf(open.shuffled().take(roundSize(s))) }
    var at by remember(mode) { mutableIntStateOf(0) }
    var chosen by remember(mode, at) { mutableStateOf<String?>(null) }
    var placed by remember(mode, at) { mutableStateOf(listOf<Int>()) }
    var heard by remember(mode, at) { mutableStateOf(false) }
    var hinted by remember(mode, at) { mutableStateOf(false) }
    var correct by remember(mode) { mutableIntStateOf(0) }
    var missed by remember(mode) { mutableStateOf(listOf<String>()) }
    if (open.isEmpty()) { EmptyNote("This island needs some sentences."); return }
    Column(Modifier.padding(16.dp).widthIn(max = 860.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        com.elgansayer.shimasanpo.ui.Choices(com.elgansayer.shimasanpo.core.session.Study.Mode.entries.map { it to it.label }, mode, { mode = it })
        if (at >= round.size) {
            val pct = if (round.isEmpty()) 0 else Math.round(correct * 100.0 / round.size).toInt()
            Heading("$pct%")
            Text("$correct of ${round.size} correct · ${missed.distinct().size} sentences to revisit", color = t.muted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrimaryButton("Start another round", { round = open.shuffled().take(roundSize(s)); at = 0; correct = 0; missed = emptyList() })
                if (missed.isNotEmpty()) SecondaryButton("Review missed", { round = open.filter { it.id in missed }; at = 0; correct = 0; missed = emptyList() })
            }
            return@Column
        }
        val l = round[at]
        val q = remember(l.id, mode) { com.elgansayer.shimasanpo.core.session.Study.question(l, mode, pool, kotlin.random.Random(l.id.hashCode() xor mode.ordinal)) }
        val answered = chosen != null
        Kicker("Question ${at + 1} of ${round.size}")
        RiCard {
            when (mode) {
                com.elgansayer.shimasanpo.core.session.Study.Mode.BLANK -> {
                    Text("Choose the missing piece.", color = t.muted)
                    // app.js:554: words joined with the learner's spacing, then 。
                    Text(l.tokens.mapIndexed { i, tk -> if (i == l.blankIndex) "•••" else tk.kana }.joinToString(if (LessonRules.spacing(s)) " " else "") + "。", fontSize = 22.sp, color = t.text)
                    Text(l.english, color = t.muted)
                }
                com.elgansayer.shimasanpo.core.session.Study.Mode.BUILDER -> {
                    Text("Rebuild the study sentence.", color = t.muted)
                    Text(l.english, color = t.text)
                    Text(placed.joinToString(if (LessonRules.spacing(s)) " " else "") { l.tokens[it].kana }.ifEmpty { "…" }, fontSize = 22.sp, color = t.accent)
                }
                com.elgansayer.shimasanpo.core.session.Study.Mode.MEANING -> {
                    Text(shown(l, s), fontSize = 22.sp, color = t.text)
                    QuietButton("Listen", { model.preview.line(l, Lang.JA) }, icon = Icons.AutoMirrored.Filled.VolumeUp)
                }
                com.elgansayer.shimasanpo.core.session.Study.Mode.LISTENING -> {
                    Text("Listen, then choose the meaning.", color = t.muted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrimaryButton("Play", {
                            // app.js practice listening: heard (and credited) only once the play completes.
                            model.preview.play("practice-${l.id}", listOf(PreviewPlayer.Part(l.ttsText, Lang.JA, l.id))) { ok -> if (ok) heard = true }
                        }, icon = Icons.AutoMirrored.Filled.VolumeUp)
                        SecondaryButton("Reveal kana hint", { hinted = true }, enabled = !hinted)
                    }
                    if (hinted) Text(LessonRules.kana(l, LessonRules.spacing(s)), color = t.accent)
                }
            }
        }
        if (mode == com.elgansayer.shimasanpo.core.session.Study.Mode.BUILDER) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in q.tokenOrder) if (i !in placed) SecondaryButton(l.tokens[i].kana, { if (!answered) placed = placed + i })
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuietButton("Undo", { placed = placed.dropLast(1) })
                QuietButton("Clear", { placed = emptyList() })
                PrimaryButton("Check sentence", {
                    val ok = com.elgansayer.shimasanpo.core.session.Study.builderCorrect(l, placed)
                    chosen = if (ok) q.correct else "x"
                    if (ok) correct++ else missed = missed + l.id
                    model.update { st -> com.elgansayer.shimasanpo.core.session.Study.answer(st, l.id, ok, mode, false, model.today()) }
                }, enabled = placed.size == l.tokens.size && !answered)
            }
        } else {
            val locked = mode == com.elgansayer.shimasanpo.core.session.Study.Mode.LISTENING && !heard && !hinted
            q.options.forEach { o ->
                val isRight = answered && o == q.correct
                val isWrong = answered && o == chosen && o != q.correct
                SecondaryButton(
                    o + if (isRight) "  ✓" else if (isWrong) "  ✗" else "",
                    {
                        if (answered || locked) return@SecondaryButton
                        chosen = o
                        val ok = o == q.correct
                        if (ok) correct++ else missed = missed + l.id
                        model.update { st -> com.elgansayer.shimasanpo.core.session.Study.answer(st, l.id, ok, mode, hinted, model.today()) }
                        if (s.settingBool("autoAudio")) model.preview.line(l, Lang.JA)
                    },
                    Modifier.fillMaxWidth(), enabled = !locked, selected = isRight,
                )
            }
        }
        if (answered) {
            val ok = chosen == q.correct
            Text(if (ok) "That’s it. Nicely connected." else "Keep this one. It will get easier.", color = if (ok) t.accent else t.red, style = MaterialTheme.typography.titleSmall)
            Text(LessonRules.kana(l, LessonRules.spacing(s)), color = t.text)
            l.patternNote?.let { Text(it, color = t.muted, style = MaterialTheme.typography.bodySmall) }
            Text(l.english, color = t.muted)
            PrimaryButton("Next", { at++ })
        }
    }
}

private fun roundSize(s: UserState): Int = when (s.settingString("practiceRound")) { "5" -> 5; "10" -> 10; "continuous" -> 1000; else -> 2 }

private suspend fun writeText(context: Context, uri: Uri, text: String) = withContext(Dispatchers.IO) {
    context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
}

/** Renders the island into a finite WAV file (speech plus timed pauses) for use in other players. */
private suspend fun exportAudio(model: AppModel, context: Context, uri: Uri, island: Island, lines: List<Sentence>) {
    val s = model.learner.value
    try {
        model.toast("Preparing island audio…")
        val rate = 24_000
        val parts = ArrayList<Pair<ShortArray?, Long>>()
        lines.forEachIndexed { i, l ->
            val clips = ClipPlanner.clips(s.walk, s.practice, l, Section(island, lines.first()), i == 0)
            for (c in clips) {
                val r = model.graph.renderer.render(RenderRequest(c.text, c.lang, s.speed))
                val pcm = withContext(Dispatchers.IO) { val f = File(java.net.URI(r.uri)); Wav.readMono(f, Wav.inspect(f), rate) }
                parts += pcm to c.gapMs.toLong()
            }
        }
        withContext(Dispatchers.IO) {
            context.contentResolver.openOutputStream(uri, "wt")?.use { out -> Wav.writeLesson(out, rate, parts) }
        }
        model.toast("Island audio saved.")
    } catch (e: Exception) {
        model.toast(e.message ?: "Audio export failed.")
    }
}

/** Optional per-island pre-render so this island plays instantly later. Bounded to one island. */
private suspend fun prerender(model: AppModel, island: Island, lines: List<Sentence>) {
    val s = model.learner.value
    var n = 0
    try {
        lines.forEachIndexed { i, l ->
            for (c in ClipPlanner.clips(s.walk, s.practice, l, Section(island, lines.first()), i == 0)) {
                model.graph.renderer.render(RenderRequest(c.text, c.lang, s.speed)); n++
            }
        }
        model.toast("$n clips ready for ${island.name}.")
    } catch (e: Exception) {
        model.toast(e.message ?: "Pre-rendering stopped.")
    }
}
