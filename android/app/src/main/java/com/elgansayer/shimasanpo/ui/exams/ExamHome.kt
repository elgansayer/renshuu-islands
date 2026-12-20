package com.elgansayer.shimasanpo.ui.exams

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.elgansayer.shimasanpo.core.exams.ExamCentre
import com.elgansayer.shimasanpo.core.exams.ExamsState
import com.elgansayer.shimasanpo.ui.DangerButton
import com.elgansayer.shimasanpo.ui.Heading
import com.elgansayer.shimasanpo.ui.Kicker
import com.elgansayer.shimasanpo.ui.PrimaryButton
import com.elgansayer.shimasanpo.ui.QuietButton
import com.elgansayer.shimasanpo.ui.RiCard
import com.elgansayer.shimasanpo.ui.SecondaryButton
import com.elgansayer.shimasanpo.ui.theme.Ri
import com.elgansayer.shimasanpo.ui.theme.Radius
import com.elgansayer.shimasanpo.ui.theme.Space
import com.elgansayer.shimasanpo.ui.words.Expandable

/** exam.js `home()`. */
@Composable
internal fun ExamHome(ctl: ExamController, e: ExamsState) {
    val c = ctl.centre
    val l = e.level
    val r = e.active
    val t = Ri.c
    if (r == null) PrimaryButton("Quick diagnostic", { ctl.start(c::diagnostic) })
    else PrimaryButton("Resume ${r.level}", { ctl.resume() })

    // The level choice, each in its level's colour: the selected tile is filled, has a thicker edge and a tick.
    FlowRow(
        Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        ExamCentre.LEVELS.forEachIndexed { i, k ->
            val on = k == l
            val accent = t.level(k)
            Column(
                Modifier.weight(1f).widthIn(min = 150.dp * Ri.fontScale).heightIn(min = 48.dp)
                    .clip(Radius.md)
                    .background(if (on) accent.container else t.surface1)
                    .border(if (on) 2.dp else 1.dp, if (on) accent.fg else t.borderStrong, Radius.md)
                    .selectable(on, role = Role.RadioButton) { ctl.act { c.setLevel(it, k) } }
                    .padding(Space.md),
                verticalArrangement = Arrangement.spacedBy(Space.xs),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(k, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, color = accent.fg)
                    if (on) Icon(Icons.Filled.CheckCircle, null, Modifier.size(24.dp), tint = accent.fg)
                }
                Text("${ExamCentre.times(k).sum()} min", style = MaterialTheme.typography.bodyMedium, color = if (on) t.textPrimary else t.textSecondary)
                Text(ExamCentre.SUBTITLES[i], style = MaterialTheme.typography.bodyMedium, color = t.textPrimary)
            }
        }
    }

    if (r != null) RiCard(highlighted = true) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            Heading(ExamCentre.label(r))
            Body("${r.answers.count { it >= 0 }} of ${r.ids.size} answered" + if (r.timed && !r.pause) " · Timer continues even if you leave this screen." else "")
            Actions {
                PrimaryButton("Resume", { ctl.resume() })
                if (ctl.discard) {
                    DangerButton("Discard this attempt", { if (ctl.discard) ctl.act(c::discard); ctl.discard = false })
                    SecondaryButton("Keep attempt", { ctl.discard = false })
                } else SecondaryButton("End attempt", { ctl.discard = true })
            }
        }
    }

    // The chosen level: its size and section timings up front, the explanations folded away.
    RiCard {
        Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            Heading("$l · ${c.bank.paper(l, 0).size} questions · ${ExamCentre.times(l).sum()} minutes")
            SectionTimes(l)
            Expandable("About this paper", initiallyOpen = false) {
                Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    Body("Even JLPT N5 tests how to read kanji and choose a word’s spelling. Exam papers keep the original Japanese even when you study with kana.")
                    Body("Practice gives immediate feedback. For kanji questions, answer before using read-aloud help. In a timed mock, you get one play per listening question and results at the end. Submit each section before taking a break.")
                    Text("How the papers work", Modifier.padding(top = Space.sm).semantics { heading() }, style = MaterialTheme.typography.titleSmall, color = t.textPrimary)
                    Body("These independent papers use Japanese choices, generated variations of shared question patterns and your selected speech voice. Listening is self-paced within its time limit. Some formats use text in place of pictures. You may see familiar material across forms, practice and diagnostics. Check your Japanese audio before starting.")
                    Body("Results show raw accuracy. Official JLPT scores use scaling and separate passing requirements. Compare your progress with the official JLPT practice workbooks and recordings.")
                }
            }
            // exam.js:187: offered outside timed runs when recent mistakes at this level involve kanji.
            val words = com.elgansayer.shimasanpo.ui.words.rememberWordsData(ctl.model)
            val learner by ctl.model.learner.collectAsState()
            val missed = remember(words, learner.exams, l) { words?.kanji?.missed(learner.exams, l).orEmpty() }
            if (r?.mode != "timed" && missed.isNotEmpty()) SecondaryButton("Study kanji from recent $l mistakes", { ctl.studyKanji(emptyList(), "", l) })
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

    // One row per paper: its last result, then its two ways in side by side.
    RiCard {
        val forms = c.bank.forms(l)
        for (n in 0 until forms) {
            val done = e.history.filter { it.level == l && it.form == n }
            val mock = done.firstOrNull { it.timed }
            if (n > 0) HorizontalDivider(color = t.borderSubtle)
            Column(
                Modifier.fillMaxWidth().padding(top = if (n > 0) Space.md else 0.dp, bottom = if (n < forms - 1) Space.md else 0.dp),
                verticalArrangement = Arrangement.spacedBy(Space.sm),
            ) {
                Column {
                    Heading("Paper ${n + 1}", style = MaterialTheme.typography.titleMedium)
                    Body(
                        when {
                            mock != null -> "Last timed result · ${c.score(mock).yes} / ${mock.ids.size}"
                            done.isNotEmpty() -> "Previously practised"
                            else -> "No previous attempt"
                        },
                        muted = true,
                    )
                }
                if (r == null) Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    SecondaryButton("Practice", { ctl.start { s, now, d, rnd -> c.practice(s, n, now, d, rnd) } }, Modifier.weight(1f).fillMaxHeight())
                    SecondaryButton("Timed mock", { ctl.stopAudio(); ctl.preview = n }, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }

    if (e.history.isNotEmpty()) Fold("Attempt history · ${e.history.size}", id = "history") { HistoryRows(ctl, e) }
}

@Composable
internal fun HistoryRows(ctl: ExamController, e: ExamsState) {
    e.history.forEachIndexed { i, h ->
        if (i > 0) HorizontalDivider(color = Ri.c.borderSubtle)
        Column(Modifier.fillMaxWidth()) {
            Text(ExamCentre.label(h), style = MaterialTheme.typography.titleSmall, color = Ri.c.textPrimary, fontWeight = FontWeight.SemiBold)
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
        Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            Kicker("$l · Paper ${n + 1}")
            Heading("Ready for the timed mock?", style = MaterialTheme.typography.headlineSmall)
            SectionTimes(l)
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
        style = MaterialTheme.typography.bodyMedium, color = Ri.c.danger,
    )
}
