package com.elgansayer.shimasanpo.ui.course

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.elgansayer.shimasanpo.core.backup.UserState
import com.elgansayer.shimasanpo.core.course.Act
import com.elgansayer.shimasanpo.core.course.Course
import com.elgansayer.shimasanpo.core.course.CourseBook
import com.elgansayer.shimasanpo.core.course.CourseQuestion
import com.elgansayer.shimasanpo.core.words.JapaneseText
import com.elgansayer.shimasanpo.ui.Heading
import com.elgansayer.shimasanpo.ui.Meter
import com.elgansayer.shimasanpo.ui.PrimaryButton
import com.elgansayer.shimasanpo.ui.SecondaryButton
import com.elgansayer.shimasanpo.ui.theme.Radius
import com.elgansayer.shimasanpo.ui.theme.Ri
import com.elgansayer.shimasanpo.ui.theme.Space
import com.elgansayer.shimasanpo.ui.words.Expandable
import com.elgansayer.shimasanpo.ui.words.Jp
import com.elgansayer.shimasanpo.ui.words.Mark
import com.elgansayer.shimasanpo.ui.words.OptionButton
import com.elgansayer.shimasanpo.ui.words.Picker

/** journey.js:281 `challenge()`: one question at a time, then the result. */
internal fun LazyListScope.quizView(ctl: CourseController, s: UserState, c: Course, writer: Writer) {
    val j = ctl.journey
    val q = c.quiz ?: return
    val qs = ctl.book.targets(q.type, q.key) ?: return
    val n = j.position(q)
    if (n >= qs.size) return resultsView(ctl, c, writer)
    val item = qs[n]
    val a = if (q.feedback) q.answers.getOrNull(n) else null
    val ui = ctl.ui
    val textOn = !item.listening || q.hint || a != null
    block("quiz-head") {
        PageHeading(j.quizTitle(q))
        Meter(n.toFloat() / qs.size, label = "Question ${n + 1} of ${qs.size}")
    }
    item("quiz-card") {
        Card {
            if (q.type == "start" && n == 0) Para("Try three questions. Two correct answers bring up the next level. This won’t skip any islands.")
            ActionGrid { cell ->
                if (!(q.type in setOf("later", "grammar-test") && item.kind == "Language")) {
                    // Once answered, "Next question" is the card's one filled action.
                    ActButton(Act(if (ui.heard) "Replay" else "Listen", "audio", "question", item.listening && a == null), ctl, icon = Icons.AutoMirrored.Filled.VolumeUp, modifier = cell)
                }
                if (!textOn) ActButton(Act("Show text instead", "hint"), ctl, modifier = cell) else Spelling(ctl, c, cell)
            }
            if (textOn) { if (item.written.isNotEmpty()) JpLine(writer, item.written, item.reading) }
            else Para("Listen first. Showing the text records a supported answer.", muted = true)
            Heading(item.ask)
            val japanese = item.readings != null || (item.kind == "Language" && q.type in CourseBook.UNIT_QUIZZES)
            Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                for (index in ui.order) {
                    if (index !in item.options.indices) continue
                    val mark = when { a == null -> Mark.NONE; index == 0 -> Mark.CORRECT; a.choice == index -> Mark.WRONG; else -> Mark.NONE }
                    OptionButton(option(writer, item, index), mark, a == null && (textOn || ui.heard), japanese) { ctl.act("answer", index.toString()) }
                }
            }
            if (a != null) {
                Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }, verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    Verdict(a.choice == 0, if (a.choice == 0) "Correct" else "Answer · " + option(writer, item, 0))
                    Para(item.english)
                }
                Para(writer.plain(item.why), muted = true)
                ActionGrid { cell ->
                    if (item.english.isNotEmpty()) ActButton(Act("Hear English", "audio", "review-english-${q.answers.size - 1}"), ctl, icon = Icons.AutoMirrored.Filled.VolumeUp, modifier = cell)
                    if (JapaneseText.hasHan(item.written)) SecondaryButton("Study these kanji", { ctl.act("kanji-open") }, cell)
                }
                PrimaryButton(if (n + 1 == qs.size) "See result" else "Next question", { ctl.act("advance") }, Modifier.fillMaxWidth())
            }
        }
    }
}

/** The answer's verdict: a tick or a cross as well as its colour and wording. */
@Composable
private fun Verdict(right: Boolean, text: String) {
    val tint = if (right) Ri.c.primary else Ri.c.danger
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
        Icon(if (right) Icons.Filled.CheckCircle else Icons.Filled.Cancel, null, Modifier.size(24.dp), tint = tint)
        Heading(text, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
    }
}

private fun option(writer: Writer, item: CourseQuestion, index: Int): String {
    val text = item.options.getOrElse(index) { "" }
    val reading = item.readings?.getOrNull(index) ?: return text
    return writer.text(text, reading)
}

/** journey.js:305 `results(q)`. */
private fun LazyListScope.resultsView(ctl: CourseController, c: Course, writer: Writer) {
    val q = c.quiz ?: return
    val r = ctl.journey.results(c, q)
    block("results-head") { PageHeading(r.title) }
    item("results") {
        Card {
            Para(r.copy)
            Small(r.detail)
            ActGroup(r.actions, ctl)
        }
    }
    q.answers.forEachIndexed { n, a ->
        val item = r.questions.getOrNull(n) ?: return@forEachIndexed
        item("answer-$n") {
            Card {
                Expandable((if (a.choice == 0) "Correct" else "Review") + " · " + item.ask + " · ${n + 1}", a.choice != 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                        JpLine(writer, item.written, item.reading)
                        Para("Answer · " + if (item.readings != null && !c.kanji) item.readings!![0] else item.options.getOrElse(0) { "" })
                        Para(item.english, muted = true)
                        if (item.english.isNotEmpty()) Buttons { ActButton(Act("Hear English", "audio", "review-english-$n"), ctl, icon = Icons.AutoMirrored.Filled.VolumeUp) }
                        Para(writer.plain(item.why), muted = true)
                    }
                }
            }
        }
    }
}

/** journey.js:341 `kanaGuide()`: one kana group at a time, with example words. */
@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.kanaView(ctl: CourseController, c: Course) {
    val rows = ctl.book.syllabary
    if (rows.isEmpty()) return
    val index = c.kanaRow.coerceIn(0, rows.size - 1)
    val row = rows[index]
    val done = index in c.kanaRows
    val hide = ctl.ui.hideSounds
    block("kana-head") {
        PageHeading("Kana guide")
        Picker("Choose a group", rows.mapIndexed { k, g -> k to g.title + if (k in c.kanaRows) " · familiar" else "" }, index, { ctl.act("row", it.toString()) }, Modifier.fillMaxWidth())
        Para(row.note)
        ActButton(Act(if (hide) "Reveal readings" else "Hide readings", "mask"), ctl, selected = hide, modifier = Modifier.fillMaxWidth())
    }
    item("kana-grid") {
        FlowRow(Wide, horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            row.pairs.forEachIndexed { k, p ->
                Surface(
                    onClick = { ctl.act("audio", "kana$k") }, modifier = Modifier.widthIn(min = 140.dp * Ri.fontScale).heightIn(min = 48.dp).weight(1f).fillMaxRowHeight(),
                    shape = Radius.md, color = Ri.c.surface1, border = BorderStroke(1.dp, Ri.c.borderStrong),
                ) {
                    Column(Modifier.padding(Space.md), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                        Jp("${p.hiragana}　${p.katakana}", style = Ri.jp.hero)
                        if (!hide) Text(p.romaji, style = MaterialTheme.typography.bodyMedium, color = Ri.c.textSecondary)
                        // The speaker marks the tile as something to listen to.
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, null, Modifier.size(20.dp), tint = Ri.c.primary)
                            Jp("Hear · ${p.word}", style = MaterialTheme.typography.titleSmall)
                        }
                        Text(p.meaning, style = MaterialTheme.typography.bodyMedium, color = Ri.c.textSecondary)
                    }
                }
            }
        }
    }
    block("kana-actions") {
        if (index < rows.size - 1) ActButton(Act("Next group", "row", (index + 1).toString(), true), ctl, modifier = Modifier.fillMaxWidth())
        else ActButton(Act("Open N5", "level", "N5", true), ctl, modifier = Modifier.fillMaxWidth())
        ActButton(Act(if (done) "Practise again" else "I know this group", "kana-known"), ctl, selected = done, modifier = Modifier.fillMaxWidth())
    }
}
