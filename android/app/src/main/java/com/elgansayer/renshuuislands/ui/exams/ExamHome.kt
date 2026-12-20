package com.elgansayer.renshuuislands.ui.exams

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.elgansayer.renshuuislands.core.exams.ExamCentre
import com.elgansayer.renshuuislands.core.exams.ExamsState
import com.elgansayer.renshuuislands.ui.Heading
import com.elgansayer.renshuuislands.ui.Kicker
import com.elgansayer.renshuuislands.ui.PrimaryButton
import com.elgansayer.renshuuislands.ui.QuietButton
import com.elgansayer.renshuuislands.ui.RiCard
import com.elgansayer.renshuuislands.ui.SecondaryButton
import com.elgansayer.renshuuislands.ui.theme.Ri

/** exam.js `home()`. */
@Composable
internal fun ExamHome(ctl: ExamController, e: ExamsState) {
    val c = ctl.centre
    val l = e.level
    val r = e.active
    val t = Ri.c
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Kicker("JLPT practice · N5 to N2")
        Heading("Exam centre", style = MaterialTheme.typography.headlineMedium)
        if (r == null) PrimaryButton("Quick diagnostic", { ctl.start(c::diagnostic) })
        else PrimaryButton("Resume ${r.level}", { ctl.resume() })
    }

    FlowRow(
        Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ExamCentre.LEVELS.forEachIndexed { i, k ->
            val on = k == l
            Column(
                Modifier.weight(1f).widthIn(min = 150.dp).heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (on) t.panelSoft else t.panel)
                    .border(1.dp, if (on) t.accent else t.border, RoundedCornerShape(14.dp))
                    .selectable(on, role = Role.RadioButton) { ctl.act { c.setLevel(it, k) } }
                    .padding(14.dp),
            ) {
                Text(k, style = MaterialTheme.typography.titleMedium, color = if (on) t.accent else t.text)
                Text("${ExamCentre.times(k).sum()} min", style = MaterialTheme.typography.bodySmall, color = t.muted)
                Text(ExamCentre.SUBTITLES[i], style = MaterialTheme.typography.bodyMedium, color = t.text)
            }
        }
    }

    if (r != null) RiCard(highlighted = true) {
        Heading(ExamCentre.label(r))
        Body("${r.answers.count { it >= 0 }} of ${r.ids.size} answered" + if (r.timed && !r.pause) " · Timer continues even if you leave this screen." else "", Modifier.padding(vertical = 8.dp))
        Actions {
            PrimaryButton("Resume", { ctl.resume() })
            if (ctl.discard) {
                SecondaryButton("Discard this attempt", { if (ctl.discard) ctl.act(c::discard); ctl.discard = false })
                SecondaryButton("Keep attempt", { ctl.discard = false })
            } else SecondaryButton("End attempt", { ctl.discard = true })
        }
    }

    RiCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Heading("$l · ${c.bank.paper(l, 0).size} questions · ${ExamCentre.times(l).sum()} minutes")
            Body(sectionsLine(l))
            Body("Even JLPT N5 tests how to read kanji and choose a word’s spelling. Exam papers keep the original Japanese even when you study with kana.")
            Body("Practice gives immediate feedback. For kanji questions, answer before using read-aloud help. In a timed mock, you get one play per listening question and results at the end. Submit each section before taking a break.")
            // exam.js:187: offered outside timed runs when recent mistakes at this level involve kanji.
            val words = com.elgansayer.renshuuislands.ui.words.rememberWordsData(ctl.model)
            val learner by ctl.model.learner.collectAsState()
            val missed = remember(words, learner.exams, l) { words?.kanji?.missed(learner.exams, l).orEmpty() }
            if (r?.mode != "timed" && missed.isNotEmpty()) SecondaryButton("Study kanji from recent $l mistakes", { ctl.studyKanji(emptyList(), "", l) })
            Fold("How the papers work") {
                Body("These independent papers use Japanese choices, generated variations of shared question patterns and your selected speech voice. Listening is self-paced within its time limit. Some formats use text in place of pictures. You may see familiar material across forms, practice and diagnostics. Check your Japanese audio before starting.")
                Body("Results show raw accuracy. Official JLPT scores use scaling and separate passing requirements. Compare your progress with the official JLPT practice workbooks and recordings.")
            }
            Actions {
                SecondaryButton(if (ctl.audio == "test") "Playing…" else "Check audio", { ctl.checkAudio() }, icon = Icons.AutoMirrored.Filled.VolumeUp)
                if (r == null) SecondaryButton("Practise one skill", { ctl.drills = !ctl.drills }, selected = ctl.drills)
            }
            if (ctl.warning.isNotEmpty()) Warning(ctl.warning)
            if (ctl.drills && r == null) {
                Body("Choose a section from Paper 1 for untimed practice.")
                Actions { ExamCentre.SKILLS.forEach { k -> SecondaryButton(k, { ctl.start { s, n, d, rnd -> c.drill(s, k, n, d, rnd) } }) } }
            }
        }
    }

    RiCard {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            for (n in 0 until c.bank.forms(l)) {
                val done = e.history.filter { it.level == l && it.form == n }
                val mock = done.firstOrNull { it.timed }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Heading("Paper ${n + 1}", style = MaterialTheme.typography.titleMedium)
                    Body(
                        when {
                            mock != null -> "Last timed result · ${c.score(mock).yes} / ${mock.ids.size}"
                            done.isNotEmpty() -> "Previously practised"
                            else -> "No previous attempt"
                        },
                        muted = true,
                    )
                    if (r == null) Actions {
                        SecondaryButton("Practice", { ctl.start { s, now, d, rnd -> c.practice(s, n, now, d, rnd) } })
                        SecondaryButton("Timed mock", { ctl.stopAudio(); ctl.preview = n })
                    }
                }
            }
        }
    }

    if (e.history.isNotEmpty()) Fold("Attempt history · ${e.history.size}", id = "history") { HistoryRows(ctl, e) }
}

@Composable
internal fun HistoryRows(ctl: ExamController, e: ExamsState) {
    e.history.forEachIndexed { i, h ->
        Column(Modifier.fillMaxWidth()) {
            Text(ExamCentre.label(h), style = MaterialTheme.typography.titleSmall, color = Ri.c.text, fontWeight = FontWeight.SemiBold)
            Body("${h.date} · ${ctl.centre.score(h).yes} / ${h.ids.size} correct", muted = true)
            QuietButton("View results", { ctl.showResult(i) })
        }
    }
}

/** exam.js `preview()`: the timed mock's briefing. */
@Composable
internal fun ExamPreview(ctl: ExamController, l: String, n: Int) {
    QuietButton("Exam centre", { ctl.goHome() })
    RiCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Kicker("$l · Paper ${n + 1}")
            Heading("Ready for the timed mock?", style = MaterialTheme.typography.headlineSmall)
            Body(sectionsLine(l))
            Body("Each clock keeps running if you leave. You can review and change answers within a section. Listening plays once per question. A failed clip can be retried. Unanswered questions count as incorrect.")
            Body("Use the button below to check that you hear Japanese clearly.")
            if (ctl.warning.isNotEmpty()) Warning(ctl.warning)
            Actions {
                SecondaryButton(if (ctl.audio == "test") "Playing…" else "Check audio", { ctl.checkAudio() }, icon = Icons.AutoMirrored.Filled.VolumeUp)
                PrimaryButton("Start ${ExamCentre.times(l)[0]} minute section", { ctl.start { s, now, d, rnd -> ctl.centre.timed(s, n, now, d, rnd) } })
            }
        }
    }
}

@Composable
internal fun Warning(text: String) {
    Text(
        text,
        Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyMedium, color = Ri.c.red,
    )
}
