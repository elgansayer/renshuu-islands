package com.elgansayer.shimasanpo.ui.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.elgansayer.shimasanpo.core.backup.UserState
import com.elgansayer.shimasanpo.core.content.Island
import com.elgansayer.shimasanpo.core.content.Sentence
import com.elgansayer.shimasanpo.core.lesson.LessonRules
import com.elgansayer.shimasanpo.core.lesson.Stage
import com.elgansayer.shimasanpo.core.progress.Progress
import com.elgansayer.shimasanpo.core.walk.Lang
import com.elgansayer.shimasanpo.ui.AppModel
import com.elgansayer.shimasanpo.ui.EmptyState
import com.elgansayer.shimasanpo.ui.Grow
import com.elgansayer.shimasanpo.ui.Kicker
import com.elgansayer.shimasanpo.ui.LevelTag
import com.elgansayer.shimasanpo.ui.Meter
import com.elgansayer.shimasanpo.ui.PrimaryButton
import com.elgansayer.shimasanpo.ui.QuietButton
import com.elgansayer.shimasanpo.ui.RiCard
import com.elgansayer.shimasanpo.ui.SecondaryButton
import com.elgansayer.shimasanpo.ui.Tag
import com.elgansayer.shimasanpo.ui.isFavourite
import com.elgansayer.shimasanpo.ui.screens.RecordPanel
import com.elgansayer.shimasanpo.ui.screens.kanaOnly
import com.elgansayer.shimasanpo.ui.theme.Radius
import com.elgansayer.shimasanpo.ui.theme.Ri
import com.elgansayer.shimasanpo.ui.theme.Space
import com.elgansayer.shimasanpo.ui.toggleFavourite
import com.elgansayer.shimasanpo.ui.words.Jp
import com.elgansayer.shimasanpo.ui.words.Picker

/** Session state of the Study tab (the web's `ui.stage`, `ui.index`, `ui.peek`, `ui.word`). */
@Stable
class StudyUi(chosen: Int = 0, index: Int = 0, peek: Boolean = false, word: Int = -1) {
    /** Stage picked in this session (1..3), or 0 to follow the saved `settings.listeningStage`. */
    var chosen by mutableIntStateOf(chosen)
    var index by mutableIntStateOf(index)
    var peek by mutableStateOf(peek)
    /** Selected word chip, or -1. */
    var word by mutableIntStateOf(word)

    /** The web's `ui.stage`: starts from the saved setting; `jump` can change it without saving. */
    fun stage(s: UserState): Int = if (chosen in 1..3) chosen else LessonRules.listeningStage(s)

    companion object {
        val Saver = listSaver<StudyUi, Int>({ listOf(it.chosen, it.index, if (it.peek) 1 else 0, it.word) }, { StudyUi(it[0], it[1], it[2] == 1, it[3]) })
    }
}

@Composable
fun rememberStudyUi(): StudyUi = rememberSaveable(saver = StudyUi.Saver) { StudyUi() }

/** Japanese as shown on the island: kana with the learner's spacing, or the written form. */
fun shown(line: Sentence, s: UserState): String = if (s.kanaOnly()) LessonRules.kana(line, LessonRules.spacing(s)) else line.ttsText

/**
 * The web's Study tab (`shadow`, app.js:535): stage picker, one sentence with English support,
 * the listen-and-repeat loop, "I understand this", difficulty, recording, the word breakdown and
 * the island's line list (`jump`). [deck] is the island's full line list with tokens.
 */
@Composable
fun StudyTab(
    model: AppModel,
    s: UserState,
    island: Island,
    deck: List<Sentence>,
    ui: StudyUi,
    runner: LessonRunner,
    focus: Boolean,
    onDeckChange: () -> Unit,
    onExploreIslands: () -> Unit,
) {
    val t = Ri.c
    val day = model.today()
    val stage = ui.stage(s)
    val list = LessonRules.currentDeck(s, deck, stage, day)
    val at = LessonRules.clamp(ui.index, list.size)
    val line = list.getOrNull(at)
    val latestDeck by rememberUpdatedState(deck)

    fun nav(delta: Int) {
        runner.stop()
        ui.index = LessonRules.nav(ui.index, delta, list.size)
        ui.word = -1; ui.peek = false
    }

    // app.js:536 `shadowLoop`: credit each completed Japanese repeat; stop on the session size.
    fun shadowLoop() {
        if (runner.kind == "shadow") { runner.stop(); return }
        runner.start("shadow") {
            var completed = 0
            while (true) {
                val st = model.learner.value
                val today = model.today()
                val stg = ui.stage(st)
                val cur = LessonRules.currentDeck(st, latestDeck, stg, today)
                val l = cur.getOrNull(ui.index) ?: break
                for (n in 0 until LessonRules.reps(st)) {
                    status = LessonRules.repLabel(st, n); fraction = 0f
                    if (!speak("study-${l.id}-$n", l.ttsText, Lang.JA)) return@start
                    model.update { LessonRules.heard(it, l.id, LessonRules.touchKind(st), today) }
                    pause(LessonRules.gapMs(st), LessonRules.gapLabel(st))
                }
                completed++
                val a = LessonRules.afterSentence(ui.index, cur.size, completed, LessonRules.sessionSize(st), stg)
                ui.index = a.index
                if (a.stop) { a.toast?.let(model::toast); break }
                ui.word = -1; ui.peek = false
            }
            status = ""; fraction = 0f
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Space.gutter),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.widthIn(max = 860.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.md)) {
            StudyChoices(model, s, onDeckChange = { runner.stop(); ui.index = 0; ui.word = -1; onDeckChange() }, onStop = { runner.stop() })
            StagePicker(stage) { v ->
                runner.stop()
                ui.chosen = v; ui.index = 0; ui.peek = false; ui.word = -1
                model.update { LessonRules.setStage(it, v) }
            }
            if (line == null) EmptyStudy(stage, ui, runner, model, onExploreIslands)
            else {
                StudyCard(model, s, line, at, list.size, ui, runner, ::nav, ::shadowLoop)
                DifficultyCard(model, s, line, deck, ui, runner, onDeckChange)
                if (!s.settingBool("inputOnly")) RecordPanel(model, line)
                if (line.tokens.isNotEmpty() || !line.patternNote.isNullOrBlank()) Breakdown(model, line, ui, runner)
            }
            if (!focus) IslandQueue(model, s, deck, line?.id, ui, runner)
            Spacer(Modifier.height(Space.xl))
        }
    }
}

/** app.js:497 `learningControls`, folded on phones behind a summary. */
@Composable
private fun StudyChoices(model: AppModel, s: UserState, onDeckChange: () -> Unit, onStop: () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val summary = listOf(
        LessonRules.SESSION_SIZE.first { it.first == LessonRules.sessionSize(s) }.second,
        LessonRules.DECK_FOCUS.first { it.first == LessonRules.deckFocus(s) }.second,
        LessonRules.LEVELS.firstOrNull { it.first == LessonRules.levelFilter(s) }?.second ?: "All levels",
    ).joinToString(" · ") + if (s.settingBool("inputOnly")) " · Just listening" else ""
    RiCard(padding = Space.md) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClickLabel = if (open) "Hide study choices" else "Show study choices") { open = !open }
                .semantics { stateDescription = if (open) "Expanded" else "Collapsed" },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Study choices", style = MaterialTheme.typography.titleSmall, color = Ri.c.textPrimary)
                Text(summary, style = MaterialTheme.typography.bodyMedium, color = Ri.c.textSecondary)
            }
            Icon(if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = Ri.c.textSecondary)
        }
        if (open) LearningControls(model, s, onDeckChange, onStop)
    }
}

@Composable
private fun EmptyStudy(stage: Int, ui: StudyUi, runner: LessonRunner, model: AppModel, onExploreIslands: () -> Unit) {
    val known = stage == Stage.KNOWN.value
    val backToStudy: () -> Unit = {
        runner.stop(); ui.chosen = Stage.STUDY.value; ui.index = 0; ui.peek = false
        model.update { LessonRules.setStage(it, Stage.STUDY.value) }
    }
    EmptyState(
        Icons.Filled.Headphones,
        if (known) "A playlist you already understand." else "A little island of your own.",
        body = if (known) "Mark a sentence as known yourself, or pass an unaided listening check on two different days. Previous known marks are kept and labelled."
        else "This filter has no sentences. Show all sentences, change the level, or choose another island.",
        action = if (known) "Return to Study" else "Explore islands",
        onAction = if (known) backToStudy else onExploreIslands,
    )
}

@Composable
private fun StudyCard(
    model: AppModel, s: UserState, line: Sentence, at: Int, size: Int,
    ui: StudyUi, runner: LessonRunner, nav: (Int) -> Unit, play: () -> Unit,
) {
    val t = Ri.c
    val fav = s.isFavourite(line.id)
    val running = runner.kind == "shadow"
    val status = Progress.status(s.progress.record(line.id))
    RiCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // The island's name is already in the page header above the tabs.
            Box(Modifier.weight(1f)) { LevelTag(line.level) }
            Text("%02d / %02d".format(at + 1, size), style = MaterialTheme.typography.labelMedium, color = t.textPrimary,
                modifier = Modifier.semantics { contentDescription = "Sentence ${at + 1} of $size" })
            IconButton({ model.update { it.toggleFavourite(line.id) } }, Modifier.semantics {
                contentDescription = if (fav) "Remove from My collection" else "Save to My collection"
                stateDescription = if (fav) "Saved" else "Not saved"
            }) { Icon(if (fav) Icons.Filled.Star else Icons.Filled.StarBorder, null, tint = t.warning) }
        }
        val stage = ui.stage(s)
        Kicker(LessonRules.overline(s, stage))
        Jp(shown(line, s), style = Ri.jp.hero)
        if (!s.kanaOnly()) Jp(LessonRules.kana(line, LessonRules.spacing(s)), color = t.textSecondary, style = Ri.jp.inline)
        if (s.settingBool("romaji")) Text(line.romaji, color = t.textSecondary)
        if (LessonRules.showEnglish(stage, ui.peek)) Text(line.english, color = t.textSecondary, style = MaterialTheme.typography.bodyLarge)
        EqualButtons(Modifier.padding(top = Space.xs)) {
            if (!LessonRules.showEnglish(stage, ui.peek)) QuietButton("Reveal English", { ui.peek = !ui.peek }, icon = Icons.Filled.Visibility)
            QuietButton("Hear English", { model.single(runner, "${line.id}/en-GB", line.english, Lang.EN) }, icon = Icons.AutoMirrored.Filled.VolumeUp, color = t.textSecondary)
        }
        Spacer(Modifier.height(Space.sm))
        Text(
            if (running && runner.status.isNotEmpty()) runner.status else "Listen for the meaning. Speaking is optional.",
            style = MaterialTheme.typography.bodyMedium, color = t.textSecondary,
        )
        Meter(if (running) runner.fraction else 0f, Modifier.padding(vertical = Space.sm))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
            IconButton({ nav(-1) }, Modifier.semantics { contentDescription = "Previous sentence" }) { Icon(Icons.Filled.SkipPrevious, null) }
            PrimaryButton(LessonRules.playLabel(s, running), play, Modifier.weight(1f).semantics { stateDescription = if (running) "Playing" else "Stopped" },
                icon = if (running) Icons.Filled.Pause else Icons.Filled.PlayArrow)
            IconButton({ nav(1) }, Modifier.semantics { contentDescription = "Next sentence" }) { Icon(Icons.Filled.SkipNext, null) }
            // app.js:739 `replay`: one Japanese play, no listening credit.
            IconButton({ model.single(runner, "${line.id}/replay", line.ttsText, Lang.JA) }, Modifier.semantics { contentDescription = "Play original" }) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, null)
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm), modifier = Modifier.padding(top = Space.sm)) {
            // Equal shares of each row: one picker per row on narrow phones, all three on a tablet.
            val pick = Modifier.weight(1f).widthIn(min = 150.dp)
            Picker("Repeat", listOf(1 to "1 time", 2 to "2 times", 3 to "3 times", 5 to "5 times"), s.settingNumber("shadowReps").toInt(), { v ->
                runner.stop(); model.update { LessonRules.withSetting(it, "shadowReps", v) }
            }, pick)
            Picker("Speed", listOf(0.7, 0.8, 0.9, 1.0, 1.1).map { it to "$it×" }, Math.round(s.settingNumber("speed") * 10) / 10.0, { v ->
                runner.stop(); model.update { LessonRules.withSetting(it, "speed", v) }
            }, pick)
            Picker("Your speaking time", listOf(0 to "No gap · shadow together", 1500 to "1.5 seconds", 2500 to "2.5 seconds", 3000 to "3 seconds", 4000 to "4 seconds"),
                s.settingNumber("shadowGap").toInt(), { v -> runner.stop(); model.update { LessonRules.withSetting(it, "shadowGap", v) } }, pick)
        }
        Row(Modifier.fillMaxWidth().padding(top = Space.sm), verticalAlignment = Alignment.CenterVertically) {
            QuietButton(if (status.known) status.label else "I understand this without English", {
                // app.js:729 `understood`.
                model.update { LessonRules.understood(it, line.id, model.today()) }
                model.toast(LessonRules.UNDERSTOOD_TOAST)
            }, Modifier.weight(1f), icon = Icons.Filled.Check, color = if (status.known) t.primary else t.textSecondary)
            Text("${s.passes[line.id] ?: 0} listens", style = MaterialTheme.typography.bodyMedium, color = t.textSecondary)
        }
    }
}

/** app.js:499 `sentenceDifficulty` and the `difficulty` action (app.js:700-707). */
@Composable
private fun DifficultyCard(model: AppModel, s: UserState, line: Sentence, deck: List<Sentence>, ui: StudyUi, runner: LessonRunner, onDeckChange: () -> Unit) {
    val t = Ri.c
    val record = s.progress.record(line.id)
    val status = Progress.status(record)
    fun choose(value: String) {
        val d = LessonRules.difficulty(s, line.id, value, model.today()) ?: return
        runner.stop()
        model.update { LessonRules.difficulty(it, line.id, value, model.today())?.state ?: it }
        if (d.needsSupport) { ui.chosen = Stage.STUDY.value; ui.peek = true }
        ui.index = LessonRules.clamp(ui.index, LessonRules.currentDeck(d.state, deck, ui.stage(d.state), model.today()).size)
        onDeckChange()
        model.toast(d.toast)
    }
    RiCard {
        Text("Does this sentence fit?", style = MaterialTheme.typography.titleSmall, color = t.textPrimary, modifier = Modifier.semantics { heading() })
        Text("${status.label}. ${LessonRules.statusReason(s, line.id)}", style = MaterialTheme.typography.bodyMedium, color = t.textSecondary)
        EqualButtons(Modifier.padding(vertical = Space.sm)) {
            val kept = record.difficulty == "just-right"
            SecondaryButton("Too easy · park it", { choose("easy") })
            SecondaryButton("Keep practising", { choose("restore") }, icon = if (kept) Icons.Filled.Check else null, selected = kept)
            SecondaryButton("Needs support", { choose("hard") })
        }
        Text("Parked sentences leave your learning sessions and stay available in Known only or All. You can bring them back at any time.",
            style = MaterialTheme.typography.bodyMedium, color = t.textSecondary)
    }
}

/** app.js:463 `words`: tap a word to hear it (no listening credit) and see its meaning. */
@Composable
private fun Breakdown(model: AppModel, line: Sentence, ui: StudyUi, runner: LessonRunner) {
    val t = Ri.c
    RiCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("A sentence, piece by piece", style = MaterialTheme.typography.titleSmall, color = t.textPrimary, modifier = Modifier.weight(1f).semantics { heading() })
            if (line.tokens.isNotEmpty()) Text("Tap to listen", style = MaterialTheme.typography.bodyMedium, color = t.textSecondary)
        }
        if (line.tokens.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm), modifier = Modifier.padding(vertical = Space.sm)) {
                line.tokens.forEachIndexed { i, tk ->
                    val on = ui.word == i
                    SecondaryButton(tk.kana, {
                        ui.word = i
                        model.single(runner, "word-${line.id}-$i", tk.tts.ifEmpty { tk.kana }, Lang.JA)
                    }, Modifier.semantics { contentDescription = "${tk.kana} — ${tk.meaning}"; selected = on }, icon = if (on) Icons.Filled.Check else null, selected = on)
                }
            }
            val tk = line.tokens.getOrNull(ui.word)
            if (tk != null) {
                Jp(tk.kana, style = Ri.jp.body)
                Text("${tk.romaji} · ${tk.pos}", style = MaterialTheme.typography.bodyMedium, color = t.textSecondary)
                Text(tk.meaning, style = MaterialTheme.typography.bodyLarge, color = t.textPrimary)
                QuietButton("English", { model.single(runner, "token-${line.id}-${ui.word}", tk.meaning, Lang.EN) }, icon = Icons.AutoMirrored.Filled.VolumeUp)
            } else Text("Tap a word to hear it and explore its meaning.", style = MaterialTheme.typography.bodyMedium, color = t.textSecondary)
        }
        line.patternNote?.takeIf { it.isNotBlank() }?.let {
            Row(Modifier.padding(top = Space.sm)) {
                Icon(Icons.Filled.AutoAwesome, null, tint = t.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.size(Space.sm))
                Text(it, color = t.textSecondary, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** app.js:465 sidebar "On this island": every line of the island, tap to `jump` to it. */
@Composable
private fun IslandQueue(model: AppModel, s: UserState, deck: List<Sentence>, currentId: String?, ui: StudyUi, runner: LessonRunner) {
    val t = Ri.c
    val known = deck.count { LessonRules.known(s, it.id) }
    RiCard(padding = Space.md) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("On this island", style = MaterialTheme.typography.titleSmall, color = t.textPrimary, modifier = Modifier.semantics { heading() })
            Grow()
            Tag("${deck.size}")
        }
        Text("$known / ${deck.size} familiar sentences. Known marks are separate from speaking confidence.", style = MaterialTheme.typography.bodyMedium, color = t.textSecondary)
        deck.forEachIndexed { i, l ->
            val parked = s.progress.records[l.id]?.parked == true
            val isKnown = LessonRules.known(s, l.id)
            val active = l.id == currentId
            // The sentence being studied has a 2dp edge as well as its fill, so it never rests on colour alone.
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(Radius.sm)
                    .then(if (active) Modifier.background(t.surface2).border(2.dp, t.primary, Radius.sm) else Modifier)
                    .clickable(role = Role.Button, onClickLabel = "Study this sentence") {
                        runner.stop()
                        val stage = ui.stage(s)
                        val j = LessonRules.jump(s, deck, l.id, fromStudyTab = true, stage = stage, day = model.today())
                        model.update { LessonRules.jump(it, deck, l.id, true, stage, model.today()).state }
                        ui.chosen = j.stage; ui.index = j.index; ui.word = -1; ui.peek = false
                    }
                    .semantics { selected = active; stateDescription = listOfNotNull(if (isKnown) "Known" else null, if (parked) "Parked" else null).joinToString(", ") }
                    .padding(horizontal = Space.sm, vertical = Space.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("%02d".format(i + 1), style = MaterialTheme.typography.labelMedium, color = if (active) t.textPrimary else t.textSecondary, modifier = Modifier.padding(end = Space.md))
                Column(Modifier.weight(1f)) {
                    Text(l.english, color = t.textPrimary, style = MaterialTheme.typography.bodyMedium)
                    if (parked) Text("Parked", style = MaterialTheme.typography.labelSmall, color = t.textSecondary)
                }
                if (isKnown) Icon(Icons.Filled.Check, null, tint = t.primary, modifier = Modifier.size(20.dp))
            }
        }
    }
}
