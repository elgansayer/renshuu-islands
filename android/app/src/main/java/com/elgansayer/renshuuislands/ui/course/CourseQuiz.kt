package com.elgansayer.renshuuislands.ui.course

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.course.Act
import com.elgansayer.renshuuislands.core.course.Course
import com.elgansayer.renshuuislands.core.course.CourseBook
import com.elgansayer.renshuuislands.core.course.CourseQuestion
import com.elgansayer.renshuuislands.core.words.JapaneseText
import com.elgansayer.renshuuislands.ui.Heading
import com.elgansayer.renshuuislands.ui.Meter
import com.elgansayer.renshuuislands.ui.PrimaryButton
import com.elgansayer.renshuuislands.ui.SecondaryButton
import com.elgansayer.renshuuislands.ui.theme.Ri
import com.elgansayer.renshuuislands.ui.words.Expandable
import com.elgansayer.renshuuislands.ui.words.Mark
import com.elgansayer.renshuuislands.ui.words.OptionButton
import com.elgansayer.renshuuislands.ui.words.Picker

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
            Buttons {
                if (!(q.type in setOf("later", "grammar-test") && item.kind == "Language")) {
                    ActButton(Act(if (ui.heard) "Replay" else "Listen", "audio", "question", item.listening), ctl, icon = Icons.AutoMirrored.Filled.VolumeUp)
                }
                if (!textOn) ActButton(Act("Show text instead", "hint"), ctl) else Spelling(ctl, c)
            }
            if (textOn) { if (item.written.isNotEmpty()) JpLine(writer, item.written, item.reading) }
            else Para("Listen first. Showing the text records a supported answer.", muted = true)
            Heading(item.ask)
            val japanese = item.readings != null || (item.kind == "Language" && q.type in CourseBook.UNIT_QUIZZES)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (index in ui.order) {
                    if (index !in item.options.indices) continue
                    val mark = when { a == null -> Mark.NONE; index == 0 -> Mark.CORRECT; a.choice == index -> Mark.WRONG; else -> Mark.NONE }
                    OptionButton(option(writer, item, index), mark, a == null && (textOn || ui.heard), japanese) { ctl.act("answer", index.toString()) }
                }
            }
            if (a != null) {
                Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Heading(if (a.choice == 0) "Correct" else "Answer · " + option(writer, item, 0), style = MaterialTheme.typography.titleMedium)
                    Para(item.english)
                }
                if (item.english.isNotEmpty()) Buttons { ActButton(Act("Hear English", "audio", "review-english-${q.answers.size - 1}"), ctl, icon = Icons.AutoMirrored.Filled.VolumeUp) }
                Para(writer.plain(item.why), muted = true)
                Buttons {
                    if (JapaneseText.hasHan(item.written)) SecondaryButton("Study these kanji", { ctl.act("kanji-open") })
                    PrimaryButton(if (n + 1 == qs.size) "See result" else "Next question", { ctl.act("advance") })
                }
            }
        }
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
            Buttons { for (act in r.actions) ActButton(act, ctl) }
        }
    }
    q.answers.forEachIndexed { n, a ->
        val item = r.questions.getOrNull(n) ?: return@forEachIndexed
        item("answer-$n") {
            Card {
                Expandable((if (a.choice == 0) "Correct" else "Review") + " · " + item.ask + " · ${n + 1}", a.choice != 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        JpLine(writer, item.written, item.reading, MaterialTheme.typography.titleLarge)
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
        Buttons { ActButton(Act(if (hide) "Reveal readings" else "Hide readings", "mask"), ctl, selected = hide) }
    }
    item("kana-grid") {
        FlowRow(Wide, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            row.pairs.forEachIndexed { k, p ->
                Surface(
                    onClick = { ctl.act("audio", "kana$k") }, modifier = Modifier.widthIn(min = 140.dp).heightIn(min = 48.dp).weight(1f),
                    shape = RoundedCornerShape(14.dp), color = Ri.c.panel, border = BorderStroke(1.dp, Ri.c.border),
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${p.hiragana}　${p.katakana}", style = MaterialTheme.typography.headlineSmall, color = Ri.c.text)
                        if (!hide) Text(p.romaji, style = MaterialTheme.typography.bodyMedium, color = Ri.c.muted)
                        Text("Hear · ${p.word}", style = MaterialTheme.typography.titleSmall, color = Ri.c.accent)
                        Text(p.meaning, style = MaterialTheme.typography.bodySmall, color = Ri.c.muted)
                    }
                }
            }
        }
    }
    block("kana-actions") {
        Buttons {
            ActButton(Act(if (done) "Practise again" else "I know this group", "kana-known"), ctl, selected = done)
            if (index < rows.size - 1) ActButton(Act("Next group", "row", (index + 1).toString(), true), ctl)
            else ActButton(Act("Open N5", "level", "N5", true), ctl)
        }
    }
}
