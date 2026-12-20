package com.elgansayer.renshuuislands.ui.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selectableGroup
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.content.parseArray
import com.elgansayer.renshuuislands.core.lesson.LessonRules
import com.elgansayer.renshuuislands.core.lesson.PatternBook
import com.elgansayer.renshuuislands.core.lesson.PatternLine
import com.elgansayer.renshuuislands.core.lesson.PatternMode
import com.elgansayer.renshuuislands.core.lesson.Patterns
import com.elgansayer.renshuuislands.core.lesson.Story
import com.elgansayer.renshuuislands.core.walk.Lang
import com.elgansayer.renshuuislands.ui.AppModel
import com.elgansayer.renshuuislands.ui.Choices
import com.elgansayer.renshuuislands.ui.EmptyNote
import com.elgansayer.renshuuislands.ui.Grow
import com.elgansayer.renshuuislands.ui.Heading
import com.elgansayer.renshuuislands.ui.Kicker
import com.elgansayer.renshuuislands.ui.Meter
import com.elgansayer.renshuuislands.ui.PrimaryButton
import com.elgansayer.renshuuislands.ui.QuietButton
import com.elgansayer.renshuuislands.ui.RiCard
import com.elgansayer.renshuuislands.ui.SecondaryButton
import com.elgansayer.renshuuislands.ui.screens.Toggle
import com.elgansayer.renshuuislands.ui.screens.jaSize
import com.elgansayer.renshuuislands.ui.screens.kanaOnly
import com.elgansayer.renshuuislands.ui.theme.Ri
import com.elgansayer.renshuuislands.ui.words.Jp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Session state of the Patterns tab (the web's `ui.pattern`, `verb`, `mask`, `unmasked`, `step`, `monologue`, `storySpan`, `storyEnglish`). */
@Stable
class PatternsUi(
    mode: PatternMode = PatternMode.MATRIX, verb: Int = 0, mask: Boolean = false, unmasked: Set<Int> = emptySet(),
    step: Int = 0, monologue: Int = 0, span: Int? = 2, english: Boolean = false,
) {
    var mode by mutableStateOf(mode)
    var verb by mutableIntStateOf(verb)
    var mask by mutableStateOf(mask)
    var unmasked by mutableStateOf(unmasked)
    var step by mutableIntStateOf(step)
    var monologue by mutableIntStateOf(monologue)
    /** 2, 4, or null for the whole story. */
    var span by mutableStateOf(span)
    var english by mutableStateOf(english)

    /** app.js:710 `two-story`: the second story, two sentences, English hidden. */
    fun twoStory() {
        mode = PatternMode.MONOLOGUES; monologue = Patterns.TWO_STORY_INDEX; span = Patterns.TWO_STORY_SPAN; english = false
    }

    companion object {
        val Saver = listSaver<PatternsUi, Any>(
            { listOf(it.mode.web, it.verb, it.mask, it.unmasked.toIntArray(), it.step, it.monologue, it.span ?: 0, it.english) },
            { PatternsUi(PatternMode.of(it[0] as String) ?: PatternMode.MATRIX, it[1] as Int, it[2] as Boolean, (it[3] as IntArray).toSet(), it[4] as Int, it[5] as Int, (it[6] as Int).takeIf { n -> n > 0 }, it[7] as Boolean) },
        )
    }
}

@Composable
fun rememberPatternsUi(): PatternsUi = rememberSaveable(saver = PatternsUi.Saver) { PatternsUi() }

/**
 * The web's Patterns tab (app.js:572-583): verb pattern matrix, the six-step escalator and the
 * connected stories, with the recall mask, per-card audio and "Shadow this set". Only a story
 * line's completed Japanese clip counts as a listen; story check-ins save `storyProgress`.
 */
@Composable
fun PatternsTab(model: AppModel, s: UserState, ui: PatternsUi, runner: LessonRunner, focus: Boolean) {
    val ready by model.ready.collectAsStateWithLifecycle()
    val content = ready?.content
    val book by produceState<PatternBook?>(null, content) {
        if (content != null) value = withContext(Dispatchers.IO) {
            PatternBook.from(
                content.document("legacy.verbs")?.let(::parseArray),
                content.document("legacy.escalator")?.let(::parseArray),
                content.monologues,
            )
        }
    }
    val b = book ?: return
    val t = Ri.c
    val list = Patterns.patternSet(b, ui.mode, ui.verb, ui.monologue, ui.span)
    val story = if (ui.mode == PatternMode.MONOLOGUES) b.stories.getOrNull(ui.monologue) else null
    val playing = runner.kind == "pattern"

    // app.js:577 `playPatterns`.
    fun play() {
        if (runner.kind == "pattern") { runner.stop(); return }
        val mode = ui.mode
        runner.start("pattern") {
            val today = model.today()
            var completed = 0
            for (i in list.indices) {
                current = i; status = "Sentence ${i + 1} of ${list.size}"; fraction = 0f
                if (!speak("pattern-${mode.web}-$i", list[i].ttsText, Lang.JA)) break
                completed++
                if (story != null) { val id = Patterns.storyLineId(story, i); model.update { LessonRules.heard(it, id, "input", today) } }
                pause(Patterns.gapMs(mode, model.learner.value), Patterns.gapLabel(mode))
            }
            if (story != null && completed == list.size) model.update { Patterns.listenedWhole(it, story, today) }
            current = -1; status = ""; fraction = 0f
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = 860.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!focus) {
                Kicker("Connected Japanese at your pace")
                Heading("From a sentence to a story.")
                Text("Follow the meaning, add a little more, and speak when you want to.", color = t.muted)
            }
            Choices(PatternMode.entries.map { it to it.label }, ui.mode, { m ->
                runner.stop(); ui.mode = m; ui.unmasked = emptySet()
            }, Modifier.semantics { selectableGroup() })
            RiCard {
                val (title, sub) = Patterns.title(ui.mode)
                Text(title, style = MaterialTheme.typography.titleMedium, color = t.text, modifier = Modifier.semantics { heading() })
                Text(sub, style = MaterialTheme.typography.bodySmall, color = t.muted)
                Spacer(Modifier.height(8.dp))
                if (ui.mode != PatternMode.MONOLOGUES) Toggle("Recall mask · hide the kana", ui.mask) { on -> ui.mask = on; ui.unmasked = emptySet() }
                PrimaryButton(
                    if (playing) "Stop playing" else if (ui.mode == PatternMode.MONOLOGUES) "Listen to this passage" else "Shadow this set",
                    ::play, icon = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                )
                Spacer(Modifier.height(12.dp))
                when (ui.mode) {
                    PatternMode.MATRIX -> {
                        VerbPicker(b, ui, runner)
                        Spacer(Modifier.height(12.dp))
                        Cards(list.size) { i -> PatternCard(model, s, list[i], i, ui, runner) }
                    }
                    PatternMode.ESCALATOR -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        list.forEachIndexed { i, f ->
                            Row(verticalAlignment = Alignment.Top) {
                                StepNumber(i, ui.step == i) { ui.step = i; ui.unmasked = ui.unmasked + i }
                                Spacer(Modifier.size(12.dp))
                                Column(Modifier.weight(1f)) { PatternCard(model, s, f, i, ui, runner, active = ui.step == i) }
                            }
                        }
                    }
                    PatternMode.MONOLOGUES -> if (story != null) StoryView(model, s, b, story, ui, runner) else EmptyNote("No stories are available.")
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (playing && runner.status.isNotEmpty()) runner.status
                        else if (ui.mode == PatternMode.MONOLOGUES) "Enjoy the message. English support is there if you need it."
                        else "Listen to the full set, then try it from memory when you feel ready.",
                        Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = t.faint,
                    )
                    Text("${s.settingNumber("speed")}× speed", style = MaterialTheme.typography.bodySmall, color = t.muted)
                }
                Meter(if (playing) runner.fraction else 0f, Modifier.padding(top = 6.dp))
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** One or two columns of cards (two on tablets and in landscape). */
@Composable
private fun Cards(count: Int, card: @Composable (Int) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cols = if (maxWidth >= 600.dp) 2 else 1
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            (0 until count).chunked(cols).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { i -> Column(Modifier.weight(1f)) { card(i) } }
                    if (row.size < cols) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/** app.js:572 `verb-picker`: one verb at a time (a single choice). */
@Composable
private fun VerbPicker(b: PatternBook, ui: PatternsUi, runner: LessonRunner) {
    val t = Ri.c
    FlowRow(Modifier.fillMaxWidth().semantics { selectableGroup() }, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        b.verbs.forEachIndexed { i, v ->
            val on = ui.verb == i
            Column(
                Modifier.heightIn(min = 56.dp).widthIn(min = 72.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (on) t.accentSoft else t.panelDeep)
                    .border(1.dp, if (on) t.accent else t.border, RoundedCornerShape(9.dp))
                    .selectable(on, role = Role.RadioButton) { runner.stop(); ui.verb = i; ui.unmasked = emptySet() }
                    .semantics { contentDescription = "${v.kana}, ${v.english}" }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Jp(v.kana, color = if (on) t.accent else t.text, style = MaterialTheme.typography.titleSmall)
                Text(v.english, style = MaterialTheme.typography.labelSmall, color = if (on) t.accent else t.muted)
            }
        }
    }
}

@Composable
private fun StepNumber(i: Int, active: Boolean, onClick: () -> Unit) {
    val t = Ri.c
    Text(
        "${i + 1}",
        Modifier.padding(top = 12.dp).size(48.dp).clip(RoundedCornerShape(24.dp))
            .background(if (active) t.accent else t.panelDeep)
            .border(1.dp, if (active) t.accent else t.border, RoundedCornerShape(24.dp))
            .selectable(active, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Step ${i + 1}" }
            .padding(top = 13.dp),
        color = if (active) t.accentInk else t.muted, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge,
    )
}

/** Japanese of a pattern line: kana with spacing, or the written form (app.js:574 `kanji.writing`). */
private fun patternText(f: PatternLine, s: UserState): String =
    if (s.kanaOnly()) LessonRules.kanaText(f.kana, LessonRules.spacing(s)) else f.ttsText

/** app.js:574 `patternCard`. */
@Composable
private fun PatternCard(model: AppModel, s: UserState, f: PatternLine, i: Int, ui: PatternsUi, runner: LessonRunner, active: Boolean = false) {
    val t = Ri.c
    val hidden = Patterns.hidden(ui.mask, ui.unmasked, i)
    val playingHere = runner.kind == "pattern" && runner.current == i
    RiCard(padding = 14.dp, highlighted = playingHere || active) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(Patterns.cardLabel(f, i).uppercase(), style = MaterialTheme.typography.labelMedium, color = t.accent, modifier = Modifier.weight(1f))
            // app.js:766 `pattern-audio`: one Japanese play, no listening credit.
            IconButton({ model.single(runner, "pattern-audio-$i", f.ttsText, Lang.JA) }, Modifier.semantics { contentDescription = Patterns.audioLabel(f, i) }) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, null, tint = t.accent)
            }
        }
        if (hidden) SecondaryButton("Tap to reveal kana", { ui.unmasked = ui.unmasked + i }, Modifier.fillMaxWidth(), icon = Icons.Filled.Visibility)
        else {
            val px = jaSize(s.settingNumber("fontSize")) * 0.8f
            Jp(patternText(f, s), style = MaterialTheme.typography.titleLarge.copy(fontSize = px.sp, lineHeight = (px * 1.6f).sp))
            if (!s.kanaOnly()) Jp(LessonRules.kanaText(f.kana, LessonRules.spacing(s)), color = t.accent, style = MaterialTheme.typography.bodySmall)
        }
        Text(f.english, style = MaterialTheme.typography.bodyMedium, color = t.muted)
        QuietButton("English", { model.single(runner, "pattern-en-$i", f.english, Lang.EN) }, icon = Icons.AutoMirrored.Filled.VolumeUp, color = t.muted)
        f.note?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = t.faint) }
    }
}

/** app.js:570 `storyView`. */
@Composable
private fun StoryView(model: AppModel, s: UserState, b: PatternBook, story: Story, ui: PatternsUi, runner: LessonRunner) {
    val t = Ri.c
    val lines = Patterns.storyLines(story, ui.span)
    val saved = Patterns.progress(s, story)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Choices(b.stories.mapIndexed { i, m -> i to m.title }, ui.monologue, { i ->
            runner.stop(); ui.monologue = i; ui.unmasked = emptySet()
        }, Modifier.semantics { selectableGroup() })
        Text("${story.description} Start with enough context to follow the message; add more when it feels comfortable.", color = t.muted)
        Text("Connected speech length", style = MaterialTheme.typography.labelLarge, color = t.muted)
        FlowRow(Modifier.semantics { selectableGroup() }, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((v, label) in Patterns.SPANS) {
                val on = ui.span == v
                val done = Patterns.spanDone(s, story, v)
                SecondaryButton(label, { runner.stop(); ui.span = v },
                    Modifier.semantics { selected = on; if (done) stateDescription = "Followed" },
                    icon = if (done) Icons.Filled.Check else null, selected = on)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val px = jaSize(s.settingNumber("fontSize")) * 0.8f
            lines.forEachIndexed { i, l ->
                val now = runner.kind == "pattern" && runner.current == i
                Jp(
                    patternText(l, s),
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(if (now) t.accentSoft else Color.Transparent).padding(6.dp),
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = px.sp, lineHeight = (px * 1.6f).sp),
                )
            }
        }
        SecondaryButton(
            if (ui.english) "Hide English support" else "Show English support", { ui.english = !ui.english },
            Modifier.semantics { stateDescription = if (ui.english) "Expanded" else "Collapsed" },
            icon = if (ui.english) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
        )
        if (ui.english) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            lines.forEachIndexed { i, l ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(l.english, Modifier.weight(1f), color = t.text)
                    // app.js:738 `pattern-english`.
                    QuietButton("English", { model.single(runner, "story-en-$i", l.english, Lang.EN) }, icon = Icons.AutoMirrored.Filled.VolumeUp, color = t.muted)
                }
            }
        }
        RiCard(padding = 14.dp) {
            PrimaryButton("I followed these ${lines.size} sentences", {
                // app.js:714 `story-followed`.
                model.update { Patterns.followed(it, story, ui.span, model.today()) }
                model.toast(Patterns.followedToast(lines.size))
            }, Modifier.fillMaxWidth(), icon = Icons.Filled.Check)
            Text(
                (if (lines.size in saved.steps) "You marked this step as understood. Revisit it whenever you want."
                else "A personal check-in. It does not award a tested known label.") + " Speaking is optional.",
                style = MaterialTheme.typography.bodySmall, color = t.muted, modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}
