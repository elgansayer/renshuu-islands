package com.elgansayer.renshuuislands.ui.exams

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.elgansayer.renshuuislands.core.exams.ExamCentre
import com.elgansayer.renshuuislands.core.exams.ExamRun
import com.elgansayer.renshuuislands.core.walk.Lang
import com.elgansayer.renshuuislands.ui.Heading
import com.elgansayer.renshuuislands.ui.Kicker
import com.elgansayer.renshuuislands.ui.Meter
import com.elgansayer.renshuuislands.ui.PrimaryButton
import com.elgansayer.renshuuislands.ui.QuietButton
import com.elgansayer.renshuuislands.ui.RiCard
import com.elgansayer.renshuuislands.ui.SecondaryButton
import com.elgansayer.renshuuislands.ui.theme.Ri

/** The break between timed sections: the next clock starts only when the learner is ready. */
@Composable
internal fun ExamBreak(ctl: ExamController, r: ExamRun) {
    val c = ctl.centre
    val section = c.currentSection(r)
    RiCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Kicker("${ExamCentre.label(r)} · Break")
            Heading("Next up · ${ExamCentre.sectionTitle(r.level, section)}", style = MaterialTheme.typography.headlineSmall)
            Body("Take a break. Your next timer starts when you’re ready.")
            if (ctl.warning.isNotEmpty()) Warning(ctl.warning)
            Actions {
                if (c.item(r).listening) SecondaryButton(if (ctl.audio == "test") "Playing…" else "Check audio", { ctl.checkAudio() }, icon = Icons.AutoMirrored.Filled.VolumeUp)
                PrimaryButton("Start ${ExamCentre.minutes(r.level, section)} minutes", { ctl.act { s -> c.continueSection(s, ctl.now()) } })
            }
        }
    }
}

/** exam.js `running()`. Nothing here exposes which option is correct before an answer is given. */
@Composable
internal fun ExamRunner(ctl: ExamController, r: ExamRun, now: () -> Long) {
    val c = ctl.centre
    val t = Ri.c
    val i = r.at
    val q = c.item(r)
    val timed = r.timed
    val a = r.answers[i]
    val heard = i in r.played
    val audio = q.listening
    val assessed = q.testsKanji && a == -1
    val help = !timed && (i in r.revealed || a != -1)
    val range = c.bounds(r)
    val first = range.first()
    val last = range.last()
    val close = if (last == r.ids.size - 1) "Finish paper" else "Submit section"
    val title = if (timed) ExamCentre.sectionTitle(r.level, c.currentSection(r)) else ExamCentre.LABELS[r.mode] ?: ""
    val answeredInSection = range.count { r.answers[it] >= 0 }

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        QuietButton("Exam centre", { ctl.goHome() })
        Spacer(Modifier.weight(1f))
        if (timed) ExamClock { c.remainingSeconds(r, now()) }
    }
    Text("${r.level} · $title · ${i + 1 - first} / ${range.size}", style = MaterialTheme.typography.titleSmall, color = t.text)
    Meter(answeredInSection.toFloat() / range.size, label = "$answeredInSection of ${range.size} answered in this section")

    RiCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Kicker("${i + 1} · ${q.type}", Modifier.weight(1f))
                val flagged = i in r.flag
                SecondaryButton(
                    if (flagged) "Flagged" else "Flag", { ctl.act(c::flag) },
                    icon = if (flagged) Icons.Filled.Flag else Icons.Outlined.Flag, selected = flagged,
                )
            }
            if (audio) Actions {
                val label = if (heard) (if (timed) "Played once" else "Replay") else "Listen"
                PrimaryButton(
                    if (ctl.audio == "listen") "Playing…" else label,
                    { if (ctl.audio != "listen" && c.canListen(r)) ctl.speak("listen", listOf(q.script to Lang.JA)) { ctl.act { s -> c.markPlayed(s, i) } } },
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    enabled = !(heard && timed) && ctl.audio != "listen",
                )
                if (!timed && !help) SecondaryButton("Show script", { ctl.act(c::reveal) })
            }
            if (ctl.warning.isNotEmpty()) Warning(ctl.warning)
            if (!timed && assessed) Body("Choose your answer first. You can hear the word and study the kanji afterwards.", muted = true)
            if (!audio && !timed && !assessed) Actions {
                SecondaryButton("Read aloud", { ctl.speak("read", ExamCentre.readAloud(q).map { it to Lang.JA }) { ctl.act { s -> c.markHelped(s, i) } } }, icon = Icons.AutoMirrored.Filled.VolumeUp)
                SecondaryButton("Hear options", { ctl.speak("options", ExamCentre.optionsAloud(q, r.order!![i]).map { it to Lang.JA }) { ctl.act { s -> c.markHelped(s, i) } } })
            }
            if (audio && !timed) SecondaryButton("Hear options", { ctl.speak("options", ExamCentre.optionsAloud(q, r.order!![i]).map { it to Lang.JA }) })
            if (!audio || help) ExamJp(q.passage)
            ExamJp(q.ask, bold = true)
            if (audio && timed) Body("Listen once. You can change your answer until the end of this section.", muted = true)

            val open = c.canAnswer(r)
            Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                r.order!![i].forEachIndexed { j, k ->
                    // Feedback only after an untimed answer; a timed mock shows just the selection.
                    val mark = when {
                        timed || a < 0 -> if (a == k) OptionMark.Selected else OptionMark.None
                        k == 0 -> OptionMark.Correct
                        a == k -> OptionMark.Wrong
                        else -> OptionMark.None
                    }
                    OptionButton(j + 1, q.options[k], selected = a == k, mark = mark, enabled = open) { ctl.act { s -> c.answer(s, k) } }
                }
            }

            if (!timed && a >= 0) Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(t.panelSoft).padding(14.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (a == 0) Heading("Correct", style = MaterialTheme.typography.titleMedium)
                else Text(ja("Answer · ${q.options[0]}"), style = MaterialTheme.typography.titleMedium, color = t.text)
                Body(q.why)
                SecondaryButton(if (ctl.audio == "explain") "Playing…" else "Hear explanation", { ctl.speak("explain", ExamCentre.explanation(q)) }, icon = Icons.AutoMirrored.Filled.VolumeUp)
            }
        }
    }

    // Buttons may wrap their text rather than overflow at large font sizes.
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (i > first) SecondaryButton("Previous", { ctl.act { s -> c.go(s, i - 1) }; ctl.confirm = false }, Modifier.weight(1f, fill = false))
        Spacer(Modifier.weight(0.01f))
        if (i < last) PrimaryButton("Next question", { ctl.act { s -> c.go(s, i + 1) }; ctl.confirm = false }, Modifier.weight(1f, fill = false))
        else PrimaryButton(close, { ctl.stopAudio(); ctl.confirm = true }, Modifier.weight(1f, fill = false))
    }

    if (ctl.confirm) RiCard(highlighted = true, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Heading("$close?")
            Body("${range.count { r.answers[it] == -1 }} unanswered · ${range.count { it in r.flag }} flagged. Submitted answers are final.")
            Actions {
                SecondaryButton("Keep working", { ctl.confirm = false; ctl.discard = false })
                PrimaryButton("$close now", { if (ctl.confirm) ctl.act { s -> c.submitSection(s, ctl.today()) } })
            }
        }
    }

    Fold("Question list · ${range.count { r.answers[it] < 0 }} unanswered", id = "questions") {
        Actions {
            range.forEach { j ->
                val label = "${j + 1}" + (if (j in r.flag) " ⚑" else "") + (if (r.answers[j] >= 0) " ✓" else "")
                val spoken = "Question ${j + 1}" + (if (j in r.flag) ", flagged" else "") + (if (r.answers[j] >= 0) ", answered" else ", unanswered")
                SecondaryButton(
                    label, { ctl.act { s -> c.go(s, j) }; ctl.confirm = false },
                    Modifier.semantics { contentDescription = spoken }, selected = j == i,
                )
            }
        }
        SecondaryButton(close, { ctl.stopAudio(); ctl.confirm = true })
    }
}

private enum class OptionMark { None, Selected, Correct, Wrong }

/**
 * An answer choice. TalkBack hears "Option 2, <text>" and the selection; correctness is announced
 * only once an untimed answer has been given.
 */
@Composable
private fun OptionButton(number: Int, text: String, selected: Boolean, mark: OptionMark, enabled: Boolean, onClick: () -> Unit) {
    val t = Ri.c
    val border = when (mark) { OptionMark.Correct -> t.accent; OptionMark.Wrong -> t.red; OptionMark.Selected -> t.accent; OptionMark.None -> t.border }
    val state = when (mark) { OptionMark.Correct -> "Correct answer"; OptionMark.Wrong -> "Your answer, incorrect"; else -> null }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (mark == OptionMark.None) t.panelSoft else t.accentSoft)
            .border(if (mark == OptionMark.None) 1.dp else 2.dp, border, RoundedCornerShape(12.dp))
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .semantics(mergeDescendants = true) { if (state != null) stateDescription = state }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("$number", Modifier.semantics { contentDescription = "Option $number" }, style = MaterialTheme.typography.titleMedium, color = t.muted)
        Spacer(Modifier.width(14.dp))
        Text(
            ja(text), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
            color = if (enabled || mark != OptionMark.None) t.text else t.muted,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
        when (mark) {
            OptionMark.Correct -> Text("✓", Modifier.clearAndSetSemantics { }, color = t.accent, style = MaterialTheme.typography.titleMedium)
            OptionMark.Wrong -> Text("✗", Modifier.clearAndSetSemantics { }, color = t.red, style = MaterialTheme.typography.titleMedium)
            else -> {}
        }
    }
}

/**
 * The section clock. It shows m:ss but tells TalkBack only whole minutes and is not a live region,
 * so screen readers are never interrupted every second.
 */
@Composable
private fun ExamClock(remaining: () -> Long) {
    val seconds = remaining()
    val minutesLeft = (seconds + 59) / 60
    val spoken = when {
        seconds <= 0 -> "Time is up"
        seconds < 60 -> "Time left: less than a minute"
        else -> "Time left: about $minutesLeft minute" + if (minutesLeft == 1L) "" else "s"
    }
    Text(
        "${seconds / 60}:${"%02d".format(seconds % 60)}",
        Modifier.clearAndSetSemantics { contentDescription = spoken },
        style = MaterialTheme.typography.titleLarge, color = if (seconds < 60) Ri.c.red else Ri.c.accent,
    )
}
