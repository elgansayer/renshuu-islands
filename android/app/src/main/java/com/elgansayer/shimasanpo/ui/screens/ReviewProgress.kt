package com.elgansayer.shimasanpo.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elgansayer.shimasanpo.core.progress.Progress
import com.elgansayer.shimasanpo.core.walk.Lang
import com.elgansayer.shimasanpo.ui.AppModel
import com.elgansayer.shimasanpo.ui.Choices
import com.elgansayer.shimasanpo.ui.Heading
import com.elgansayer.shimasanpo.ui.Kicker
import com.elgansayer.shimasanpo.ui.Meter
import com.elgansayer.shimasanpo.ui.PrimaryButton
import com.elgansayer.shimasanpo.ui.QuietButton
import com.elgansayer.shimasanpo.ui.RiCard
import com.elgansayer.shimasanpo.ui.SecondaryButton
import com.elgansayer.shimasanpo.ui.line
import com.elgansayer.shimasanpo.ui.theme.Ri
import com.elgansayer.shimasanpo.ui.withSetting
import com.elgansayer.shimasanpo.ui.words.plural
import com.elgansayer.shimasanpo.ui.theme.Space

@Composable
fun ReviewScreen(model: AppModel, openIsland: (String) -> Unit) {
    val ready by model.ready.collectAsStateWithLifecycle()
    val s by model.learner.collectAsStateWithLifecycle()
    val content = ready?.content ?: return
    val t = Ri.c
    val day = model.today()
    val due = remember(s.progress, day) {
        val ids = s.progress.records.keys.filter { Progress.due(s.progress, it, day) }
        Progress.rank(s.progress, ids, day).mapNotNull { content.line(s, it) }
    }
    var reviewing by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Space.gutter), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = 860.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Kicker("Review")
            Heading(if (due.isEmpty()) "No reviews due" else if (due.size == 1) "1 sentence is due" else "${due.size} sentences are due", style = MaterialTheme.typography.headlineMedium)
            Text("Reviews come back after a day, then a week when you get them right. Listening alone never marks a line as known.", color = t.textSecondary)
            if (reviewing && due.isNotEmpty()) {
                // Practice questions (blank, builder) need word tokens: load full lines, as the island screen does.
                val round = remember(due) { due.take(5).map { l -> if (l.tokens.isEmpty()) content.fullSentence(l.id) ?: l else l } }
                PracticePanel(model, s, round, due + content.courseIslands.take(20).flatMap { content.builtinLines(it.id) })
                SecondaryButton("Finish review", { reviewing = false })
            } else if (due.isNotEmpty()) {
                PrimaryButton(if (due.size == 1) "Review 1 due sentence" else "Review ${minOf(5, due.size)} of ${due.size}", { reviewing = true })
                due.take(30).forEach { l ->
                    RiCard(padding = 14.dp, onClick = { openIsland(l.islandId) }) {
                        Text(l.kana, color = t.textPrimary)
                        Text(l.english, color = t.textSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            val favs = s.favorites.mapNotNull { content.line(s, it) }
            Spacer(Modifier.height(8.dp))
            Heading("Favourites")
            if (favs.isEmpty()) Text("Tap the star on any line to keep it here.", color = t.textSecondary)
            favs.forEach { l ->
                RiCard(padding = 14.dp) {
                    Text(l.kana, color = t.textPrimary)
                    Text(l.english, color = t.textSecondary, style = MaterialTheme.typography.bodySmall)
                    Row {
                        QuietButton("Japanese", { model.preview.line(l, Lang.JA) }, icon = Icons.AutoMirrored.Filled.VolumeUp)
                        QuietButton("Open island", { openIsland(l.islandId) })
                    }
                }
            }
        }
    }
}

/** Native: the outside-listening log at a glance. */
@Composable
private fun ListeningSummary(s: com.elgansayer.shimasanpo.core.backup.UserState, day: String, open: () -> Unit) {
    val t = Ri.c
    val trend = remember(s.listening, day) { com.elgansayer.shimasanpo.core.progress.ListeningLog.trend(s.listening, day) }
    RiCard(onClick = open) {
        Text("Native listening", style = MaterialTheme.typography.titleSmall, color = t.textPrimary)
        Text(
            if (s.listening.isEmpty()) "Time a few minutes of real Japanese and note how much you understood."
            else "${trend.sessionsThisWeek} ${plural(trend.sessionsThisWeek, "session", "sessions")}, ${trend.minutesThisWeek} ${plural(trend.minutesThisWeek, "minute", "minutes")} this week." +
                (trend.recent?.let { " Lately: " + com.elgansayer.shimasanpo.core.progress.ListeningLog.label(it).lowercase() + "." } ?: ""),
            color = t.textSecondary,
        )
    }
}

@Composable
fun ProgressScreen(model: AppModel, onOpen: (route: String) -> Unit = {}) {
    val ready by model.ready.collectAsStateWithLifecycle()
    val s by model.learner.collectAsStateWithLifecycle()
    val content = ready?.content ?: return
    val t = Ri.c
    val day = model.today()
    val goal = s.settingNumber("dailyGoal").toInt()
    val ids = remember(content) { content.contentIds.coreSentenceIds }
    val o = remember(s.progress, s.activity, day, goal) { Progress.overview(s.progress, s.activity, ids + s.sentences.map { it.id }, day, goal) }
    val levels = remember(s.passes, s.progress) {
        listOf("N5", "N4", "N3", "N2").map { lv ->
            val lines = content.courseIslands.filter { it.level == lv }.flatMap { content.builtinLines(it.id) }
            val heard = lines.count { (s.passes[it.id] ?: 0) > 0 || (s.progress.records[it.id]?.listens ?: 0) > 0 }
            Triple(lv, heard, lines.size)
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Space.gutter), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = 860.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Kicker("Progress")
            Heading("${o.today} / ${o.goal} sentences today", style = MaterialTheme.typography.headlineMedium)
            Meter(o.today.toFloat() / o.goal, label = "${o.today} of ${o.goal} sentences today")
            Text(
                if (o.today >= o.goal) "Your small goal is complete. You can stop here or enjoy some more."
                else "Island study, listening, practice and story check-ins count. Repeated sentences count once towards this goal.",
                color = t.textSecondary,
            )
            Text("Daily goal", style = MaterialTheme.typography.titleSmall, color = t.textPrimary)
            Choices(listOf(2 to "2", 5 to "5", 10 to "10"), goal, { g -> model.update { it.withSetting("dailyGoal", g) } })
            Text("No streak is lost when you take a day off. The player never stops because you reached a goal.", style = MaterialTheme.typography.bodySmall, color = t.textSecondary)

            // Native: practice time from the player, study screens and logged outside listening.
            RiCard {
                val minutesGoal = s.settingString("minutesGoal").toIntOrNull() ?: 0
                Text("Practice time", style = MaterialTheme.typography.titleSmall, color = t.textPrimary)
                Text(
                    if (minutesGoal > 0) "${o.minutesToday} of $minutesGoal minutes today" else "${o.minutesToday} ${plural(o.minutesToday, "minute", "minutes")} today",
                    style = MaterialTheme.typography.titleMedium, color = t.textPrimary,
                )
                if (minutesGoal > 0) Meter(o.minutesToday.toFloat() / minutesGoal, label = "${o.minutesToday} of $minutesGoal minutes today")
                Text("Daily time goal", color = t.textPrimary)
                Choices(listOf("0" to "Off", "10" to "10 min", "15" to "15 min", "30" to "30 min", "45" to "45 min", "60" to "60 min"), minutesGoal.toString(), { g -> model.update { it.withSetting("minutesGoal", g) } })
                Text(
                    "Counts time while the player plays and while you work on a study screen, plus outside listening you log. 15 to 30 focused minutes every day beats a long session once a week.",
                    style = MaterialTheme.typography.bodySmall, color = t.textSecondary,
                )
            }

            RiCard {
                Text("Last 7 days", style = MaterialTheme.typography.titleSmall, color = t.textPrimary)
                Spacer(Modifier.height(6.dp))
                val max = (o.last7.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
                o.last7.forEach { (d, n) ->
                    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = "$d, $n sentences" }, verticalAlignment = Alignment.CenterVertically) {
                        Text(d.takeLast(5), Modifier.widthIn(min = 56.dp), color = t.textSecondary, style = MaterialTheme.typography.bodySmall)
                        Meter(n.toFloat() / max, Modifier.weight(1f).padding(horizontal = 8.dp))
                        Text("$n", color = t.textPrimary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Stat("${o.known}", "known lines")
                Stat("${o.checkedKnown}", "known from checks")
                Stat("${o.parked}", "set aside")
                Stat("${o.listens}", "listens")
                Stat(if (o.attempts > 0) "${Math.round(o.correct * 100.0 / o.attempts)}%" else "–", "check accuracy")
                Stat("${o.activeDays}", "active days")
                Stat("${o.automatic}", "said at once")
            }
            Text(
                "Said at once: in Recall you rated it Easy without a hint and revealed the answer within three seconds, on two separate days.",
                style = MaterialTheme.typography.bodySmall, color = t.textSecondary,
            )
            ListeningSummary(s, day) { onOpen("listening") }
            com.elgansayer.shimasanpo.ui.course.CourseSummary(model) { onOpen("course") }
            FeatureSummaries(model, s, day, onOpen)
            Heading("Course coverage")
            Text("Levels are practice bands for this course, not exam grades.", style = MaterialTheme.typography.bodySmall, color = t.textSecondary)
            levels.forEach { (lv, heard, total) ->
                Column {
                    Row { Text(lv, Modifier.weight(1f), color = t.textPrimary); Text("$heard / $total heard", color = t.textSecondary) }
                    Meter(heard.toFloat() / total.coerceAtLeast(1), label = "$lv: $heard of $total lines heard")
                }
            }
        }
    }
}

@Composable
private fun Stat(value: String, label: String) {
    val t = Ri.c
    RiCard(Modifier.widthIn(min = 140.dp, max = 200.dp), padding = 14.dp) {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = t.textPrimary)
        Text(label, style = MaterialTheme.typography.bodySmall, color = t.textSecondary)
    }
}


/**
 * app.js progress view: `kanji.summary()`, `exam.summary()` and `dictionary.summary()` cards, each
 * with its way in.
 */
@Composable
private fun FeatureSummaries(model: AppModel, s: com.elgansayer.shimasanpo.core.backup.UserState, day: String, onOpen: (String) -> Unit) {
    val t = Ri.c
    val ready by model.ready.collectAsStateWithLifecycle()
    val content = ready?.content ?: return
    val words = com.elgansayer.shimasanpo.ui.words.rememberWordsData(model)
    val kanji = remember(s.kanji, day) { com.elgansayer.shimasanpo.core.words.KanjiBank.from(s.kanji).summary(day) }
    val centre = remember(content) { com.elgansayer.shimasanpo.core.exams.ExamCentre(com.elgansayer.shimasanpo.core.exams.PaperBank.of(content.papers)) }
    val exams = remember(s.exams, day) { centre.load(s.exams, model.graph.clock.nowMs(), day) }
    RiCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Heading("Kanji", Modifier.weight(1f))
            QuietButton("Study kanji", { onOpen("kanji") })
        }
        Text("${kanji.unlocked} unlocked · ${kanji.marked} marked by you · ${kanji.retained} checked on separate days · ${kanji.due} due", color = t.textSecondary)
    }
    RiCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Heading("Exam history", Modifier.weight(1f))
            QuietButton("Exam centre", { onOpen("exams") })
        }
        exams.active?.let { Text("${com.elgansayer.shimasanpo.core.exams.ExamCentre.label(it)} · In progress", color = t.textSecondary) }
        if (exams.history.isEmpty()) Text("Try a short diagnostic to find your weakest skill.", color = t.textSecondary)
        exams.history.take(4).forEach { h ->
            val sc = centre.score(h)
            Text(com.elgansayer.shimasanpo.core.exams.ExamCentre.label(h), color = t.textPrimary, style = MaterialTheme.typography.titleSmall)
            Text("${h.date} · ${sc.yes} / ${h.ids.size} correct", color = t.textSecondary, style = MaterialTheme.typography.bodySmall)
        }
    }
    if (words != null) {
        val bank = remember(s.dictionary) { com.elgansayer.shimasanpo.core.words.WordBank.from(s.dictionary) }
        val v = remember(words, bank) { words.vocab.summary(bank) }
        RiCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Heading("Vocabulary", Modifier.weight(1f))
                QuietButton("Study words", { onOpen("dictionary") })
            }
            Text("${"%,d".format(v.entries)} entries · ${v.setAside} set aside", color = t.textSecondary)
            v.checked.forEach { (skill, n) -> Text("${skill.title} · $n checked on separate days", color = t.textSecondary) }
        }
    }
}
