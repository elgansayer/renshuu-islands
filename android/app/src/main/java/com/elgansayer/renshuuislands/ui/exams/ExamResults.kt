package com.elgansayer.renshuuislands.ui.exams

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.elgansayer.renshuuislands.core.exams.ExamCentre
import com.elgansayer.renshuuislands.core.exams.ExamsState
import com.elgansayer.renshuuislands.core.walk.Lang
import com.elgansayer.renshuuislands.ui.Heading
import com.elgansayer.renshuuislands.ui.Kicker
import com.elgansayer.renshuuislands.ui.Meter
import com.elgansayer.renshuuislands.ui.PrimaryButton
import com.elgansayer.renshuuislands.ui.QuietButton
import com.elgansayer.renshuuislands.ui.RiCard
import com.elgansayer.renshuuislands.ui.SecondaryButton
import com.elgansayer.renshuuislands.ui.theme.Ri

/** exam.js `results()`: raw accuracy by skill, the weakest skill, a retry of missed items and a review. */
@Composable
internal fun ExamResults(ctl: ExamController, e: ExamsState, index: Int) {
    val c = ctl.centre
    val r = e.history[index]
    val t = Ri.c
    val total = c.score(r)
    val weak = c.weakest(r)
    val errors = r.ids.indices.filter { r.answers[it] != 0 }

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        QuietButton("Exam centre", { ctl.goHome() })
        Spacer(Modifier.weight(1f))
        Body(r.date, muted = true)
    }
    RiCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Kicker(ExamCentre.label(r))
            Heading("${total.yes} / ${total.n} correct", style = MaterialTheme.typography.headlineMedium)
            Body(
                "${r.answers.count { it == -1 }} unanswered" + (if (r.revealed.isNotEmpty()) " · ${r.revealed.size} with help" else "") +
                    " · Raw practice results only. JLPT scores use a different scale.",
            )
            c.diagnosticAdvice(r)?.let { Body(it) }
            ExamCentre.SKILLS.forEach { k ->
                val s = c.score(r, k)
                if (s.n > 0) Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth()) {
                        Text(k, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = t.text)
                        Body("${s.yes} / ${s.n}")
                    }
                    Meter((s.ratio ?: 0.0).toFloat(), label = "$k: ${s.yes} of ${s.n} correct")
                }
            }
        }
    }

    KanjiReview(ctl, e, r)

    if (errors.isNotEmpty() && weak != null) RiCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Heading("Focus on ${weak.lowercase()}")
            Body(errors.map { c.item(r, it) }.filter { it.kind == weak }.map { it.type }.distinct().joinToString(" · "))
            if (e.active == null) PrimaryButton("Retry ${errors.size} missed", { ctl.start { s, now, d, rnd -> c.retry(s, index, now, d, rnd) } })
            // exam.js:212 `course.suggest(level, passages + first options of the weak skill's misses, weak)`.
            val links = remember(r, weak) {
                val text = errors.map { c.item(r, it) }.filter { it.kind == weak }.joinToString(" ") { it.passage + " " + (it.options.firstOrNull() ?: "") }
                com.elgansayer.renshuuislands.ui.course.courseSuggestions(ctl.model, r.level, text, weak)
            }
            links.forEach { (id, name) -> SecondaryButton(name, { ctl.openIsland(id) }) }
        }
    } else Body("Try a different form to check how well this carries over to new questions.")

    if (ctl.warning.isNotEmpty()) Warning(ctl.warning)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Heading("Review answers", Modifier.weight(1f))
        if (errors.isNotEmpty()) QuietButton(if (ctl.showAll) "Missed only" else "All questions", { ctl.showAll = !ctl.showAll })
    }
    r.ids.indices.forEach { i ->
        if (errors.isNotEmpty() && !ctl.showAll && r.answers[i] == 0) return@forEach
        val q = c.item(r, i)
        val a = r.answers[i]
        val status = if (a == 0) "Correct" else if (a < 0) "Unanswered" else "Review"
        Fold("${i + 1} · ${q.type} · $status", id = "review-$index-$i") {
            ExamJp(q.passage + "\n" + q.ask)
            SecondaryButton(
                if (ctl.audio == "replay-$i") "Playing…" else if (q.listening) "Listen again" else "Read aloud",
                { ctl.speak("replay-$i", listOf(q.script to Lang.JA)) }, icon = Icons.AutoMirrored.Filled.VolumeUp,
            )
            if (a > 0) Text(ja("Your answer · ${q.options[a]}"), style = MaterialTheme.typography.bodyLarge, color = t.text)
            Text(ja("Answer · ${q.options[0]}"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = t.accent)
            Body(q.why)
            if (e.active?.timed != true) SecondaryButton(
                if (ctl.audio == "explain-$i") "Playing…" else "Hear explanation",
                { ctl.speak("explain-$i", ExamCentre.explanation(q)) }, icon = Icons.AutoMirrored.Filled.VolumeUp,
            )
        }
    }
}

/**
 * exam.js `kanjiReview(r)` and `studyLinks`: characters from this run's missed questions, tested
 * ones first, each list opening the kanji journey in sets of at most 200. Hidden during a timed run.
 */
@Composable
private fun KanjiReview(ctl: ExamController, e: ExamsState, r: com.elgansayer.renshuuislands.core.exams.ExamRun) {
    if (e.active?.mode == "timed") return
    val words = com.elgansayer.renshuuislands.ui.words.rememberWordsData(ctl.model) ?: return
    val (direct, others) = remember(words, r) { words.kanji.review(r.level, r.form, r.ids, r.answers) }
    if (direct.isEmpty() && others.isEmpty()) return
    RiCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Heading("Kanji from missed questions")
            if (direct.isNotEmpty()) {
                Body("Start with the characters the questions tested directly.")
                ExamJp(direct.take(12).joinToString(" ") + if (direct.size > 12) " …" else "")
            }
            if (others.isNotEmpty()) Body("Check which characters you recognise from the surrounding text.")
            StudyLinks(ctl, direct, "Study tested kanji · ${direct.size}")
            StudyLinks(ctl, others, "Review in context · ${others.size}")
        }
    }
}

@Composable
private fun StudyLinks(ctl: ExamController, chars: List<String>, label: String) {
    val sets = chars.chunked(200)
    sets.forEachIndexed { i, set ->
        val name = label + if (sets.size > 1) " · Set ${i + 1}" else ""
        SecondaryButton(name, { ctl.studyKanji(set, name, null) })
    }
}
