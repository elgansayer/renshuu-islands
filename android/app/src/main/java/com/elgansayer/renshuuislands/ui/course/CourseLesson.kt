package com.elgansayer.renshuuislands.ui.course

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.content.Sentence
import com.elgansayer.renshuuislands.core.course.Act
import com.elgansayer.renshuuislands.core.course.Course
import com.elgansayer.renshuuislands.core.course.CourseUnit
import com.elgansayer.renshuuislands.core.words.JapaneseText
import com.elgansayer.renshuuislands.data.ContentStore
import com.elgansayer.renshuuislands.ui.Choices
import com.elgansayer.renshuuislands.ui.Heading
import com.elgansayer.renshuuislands.ui.Kicker
import com.elgansayer.renshuuislands.ui.SecondaryButton
import com.elgansayer.renshuuislands.ui.theme.Ri
import com.elgansayer.renshuuislands.ui.words.Expandable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A unit's lines with tokens and grammar notes (loaded off the main thread). */
@Composable
internal fun rememberFullLines(content: ContentStore, unitId: String?): State<Map<String, Sentence>> =
    produceState(emptyMap(), content, unitId) {
        value = if (unitId == null) emptyMap() else withContext(Dispatchers.IO) { content.fullLines(unitId).associateBy { it.id } }
    }

/** journey.js:259 `pageLesson()`: one group of lines, or the "Your turn" page. */
internal fun LazyListScope.lessonView(ctl: CourseController, s: UserState, c: Course, writer: Writer, full: Map<String, Sentence>) {
    val book = ctl.book
    val j = ctl.journey
    val u = book.unit(c.unit) ?: return
    val p = c.part.coerceIn(0, book.lastPart(u))
    val end = book.lastPart(u)
    val a = book.stops(u)
    val d = c.memory[u.id]
    val title = if (u.story && p < 3) "pair" else "group"
    val lines = book.lines(u)
    block("lesson-head") {
        PageHeading(u.name)
        Para(writer.plain(u.description))
        Buttons {
            WalkButton(ctl, j.firstFor(s, c, u.id, lines), "Play from here", primary = true)
            listOf("shadow" to "Study", "recall" to "Recall cards", "practice" to "Practice").forEach { (m, label) -> ActButton(Act(label, "study", m), ctl) }
            KanjiIslandButton(ctl, s, lines)
        }
    }
    item("concept") { Card { Concept(ctl, c, u, writer) } }
    block("parts") {
        Choices(a.indices.map { k -> k to if (k == end) "Your turn" else "${a[k] + 1}–${a[k + 1]}" }, p, { ctl.act("part", it.toString()) })
        Small("${j.reached(s, c, u)} / 15 lines covered · ${j.heard(s, u)} heard")
        Buttons {
            if (p < end) {
                ActButton(Act("Play $title", "audio", "pair"), ctl, icon = Icons.Filled.Headphones)
                ActButton(Act("English $title", "audio", "english-pair"), ctl, icon = Icons.AutoMirrored.Filled.VolumeUp)
                Spelling(ctl, c)
            } else {
                ActButton(Act("Play all 15", "audio", "whole"), ctl, icon = Icons.Filled.Headphones)
                ActButton(Act("English · all 15", "audio", "english-whole"), ctl, icon = Icons.AutoMirrored.Filled.VolumeUp)
            }
        }
    }
    if (p == end) {
        item("yours") {
            Card {
                Kicker("Make it yours · Optional")
                Heading(writer.plain(u.prompt))
                Para("Say two connected sentences from memory. Change a detail and try again.")
                Buttons {
                    val said = u.id in c.spoken
                    ActButton(Act(if (said) "Reply practised" else "I said my reply", "speak", u.id), ctl, selected = said, icon = if (said) Icons.Filled.Check else null)
                    ActButton(Act("Retell & respond", "retell", u.id), ctl)
                }
            }
        }
        item("check") {
            Card {
                Heading("Can you follow a different situation?")
                Para("One reading question and one listening question. Use the written version if you need it.")
                Buttons { ActButton(Act("Check my understanding", "unit", u.id, true), ctl) }
            }
        }
    } else {
        book.segment(u, p).forEachIndexed { k, line ->
            item("line-${line.id}") { LineCard(ctl, s, c, writer, full[line.id] ?: line, a[p] + k + 1) }
        }
        block("pair-actions") {
            Buttons {
                ActButton(Act("I follow this · " + if (p == end - 1) "Your turn" else "Next group", "follow", u.id, true), ctl)
                ActButton(Act("Try the check now", "unit", u.id), ctl)
                ActButton(Act("Check grammar", "grammar-test", u.id), ctl)
                ActButton(Act("Retell & respond", "retell", u.id), ctl)
            }
        }
    }
    if (d?.due != null) block("next-review") {
        Para("Next review · ${d.due}")
        if (j.reviewDue(c, u, ctl.model.today())) Buttons { ActButton(Act("Review now", if (d.needs) "unit" else "later", u.id), ctl) }
    }
    block("study-links") {
        Buttons {
            WalkButton(ctl, lines.firstOrNull()?.id, "Play from line 1")
            SkipButton(ctl, c, u.id, u.name)
        }
        val linked = s.islands.filter { c.links[it.id] == u.id && !j.retired(c, it.id) }
        if (linked.isNotEmpty()) Buttons { for (x in linked) SecondaryButton("Practise · ${x.name}", { ctl.act("choose-island", x.id) }) }
    }
}

/** journey.js:139 `concept(u)`: the grammar focus with its example and a variation. */
@Composable
private fun Concept(ctl: CourseController, c: Course, u: CourseUnit, writer: Writer) {
    val hidden = u.id in c.grammar
    val ex = ctl.book.lines(u).getOrNull(u.focusIndex)
    Expandable((if (hidden) "Grammar set aside" else "Grammar") + " · " + writer.plain(u.grammar), false) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Heading(u.focusTitle, style = MaterialTheme.typography.titleMedium)
            Buttons { ActButton(Act(if (hidden) "Restore grammar" else "I know this grammar", "grammar-known", u.id), ctl) }
            Para(writer.plain(u.focusExplain))
            if (ex != null) {
                JpLine(writer, ex.ttsText, writer.kana(ex))
                Para(ex.english, muted = true)
                Buttons {
                    ActButton(Act("Japanese", "audio", ex.id), ctl, icon = Icons.AutoMirrored.Filled.VolumeUp)
                    EnglishButton(ctl, ex)
                    ActButton(Act("Check the grammar", "grammar-test", u.id), ctl)
                }
            }
            Heading("Change one detail", style = MaterialTheme.typography.titleSmall)
            Para(writer.plain(u.focusVary))
        }
    }
}

@Composable
private fun LineCard(ctl: CourseController, s: UserState, c: Course, writer: Writer, line: Sentence, number: Int) {
    val j = ctl.journey
    val parked = j.parked(s, line.id)
    val state = when {
        parked -> " · Set aside"
        j.seen(s, c, line) -> " · Covered"
        (s.progress.records[line.id]?.listens ?: 0) > 0 -> " · Heard"
        else -> ""
    } + if (!parked && s.walk.id == line.id && !s.walk.done) " · Audio bookmark" else ""
    Card {
        Kicker("Line $number$state")
        if (parked) Para(line.english)
        else {
            JpLine(writer, line.ttsText, writer.kana(line))
            if (s.settingBool("romaji")) Small(line.romaji)
            Expandable("Meaning & grammar · line $number", false) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Para(line.english)
                    if (JapaneseText.hasHan(line.ttsText)) Buttons { SecondaryButton("Kanji in this line", { ctl.act("kanji-open") }) }
                    line.patternNote?.takeIf { it.isNotEmpty() }?.let { Para(writer.plain(it), muted = true) }
                    for (t in line.tokens) Row {
                        Text(t.kana, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = Ri.c.accent)
                        Text(t.meaning, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Ri.c.text)
                    }
                }
            }
        }
        Buttons {
            if (!parked) {
                ActButton(Act("Japanese", "audio", line.id), ctl, icon = Icons.AutoMirrored.Filled.VolumeUp, description = "Japanese · line $number")
                EnglishButton(ctl, line)
                WalkButton(ctl, line.id, "Player")
            }
            ActButton(Act(if (parked) "Bring back" else "I know this", "park", line.id), ctl, description = (if (parked) "Bring back" else "I know this") + " · line $number")
        }
    }
}

/** kanji.js:162 `islandButton`: kanji on this island the learner has unlocked. */
@Composable
private fun KanjiIslandButton(ctl: CourseController, s: UserState, lines: List<Sentence>) {
    val set = JapaneseText.han(lines.joinToString("") { it.ttsText })
    if (set.isEmpty()) return
    val bank = com.elgansayer.renshuuislands.core.words.KanjiBank.from(s.kanji)
    val all = JapaneseText.codePoints(set)
    SecondaryButton("Kanji · ${all.count(bank::known)} / ${all.size}", { ctl.act("kanji-open") })
}

/** journey.js:244 `retell(u)`: say it from memory, then answer a question back. */
internal fun LazyListScope.retellView(ctl: CourseController, s: UserState, c: Course, u: CourseUnit, writer: Writer) {
    val ui = ctl.ui
    val d = c.memory[u.id]
    val set = ctl.book.lines(u).filter { !ctl.journey.parked(s, it.id) }
    block("retell-head") { PageHeading(u.name) }
    item("retell-1") {
        Card {
            Kicker("Step 1 · From memory")
            Heading(writer.plain(u.prompt))
            RetellRecorder(ctl, u.id)
            Para("Say two or three connected sentences out loud. Add one true detail. Use the prompt only if you get stuck.")
            Buttons {
                ActButton(Act("Show examples", "model"), ctl, selected = ui.model)
                ActButton(Act("Return to lesson", "open", u.id), ctl)
            }
            if (ui.model) for (line in set.take(3)) {
                JpLine(writer, line.ttsText, writer.kana(line))
                Para(line.english, muted = true)
                Buttons { EnglishButton(ctl, line) }
            }
        }
    }
    item("retell-2") {
        Card {
            Kicker("Step 2 · A question back")
            Heading("Listen and answer in your own words")
            Buttons {
                ActButton(Act("Hear the question", "ask", u.id, true), ctl, icon = Icons.AutoMirrored.Filled.VolumeUp)
                ActButton(Act("Show question", "show-ask"), ctl, selected = ui.showAsk)
            }
            if (ui.showAsk) {
                JpLine(writer, u.follow, u.followKana)
                Expandable("English", false) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Para(u.followEn)
                        ActButton(Act("Hear English", "audio", "follow-english"), ctl, icon = Icons.AutoMirrored.Filled.VolumeUp)
                    }
                }
            }
            Para("How did it go? This is your own assessment. Using examples makes this a rehearsal. Your recording stays on this phone until you record another.")
            Buttons {
                ActButton(Act("Needed help", "rating", "help"), ctl)
                ActButton(Act("Retold it", "rating", "said"), ctl, enabled = !ui.model)
                ActButton(Act("Also answered the follow-up", "rating", "both"), ctl, enabled = !ui.model && (ui.showAsk || ui.heardAsk))
            }
            Small("${d?.retells ?: 0} days of independent retelling" + if (d?.active == true) " · Active" else "")
        }
    }
}
