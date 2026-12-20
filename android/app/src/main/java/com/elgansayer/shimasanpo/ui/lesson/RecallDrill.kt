package com.elgansayer.shimasanpo.ui.lesson

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.elgansayer.shimasanpo.core.backup.UserState
import com.elgansayer.shimasanpo.core.content.Sentence
import com.elgansayer.shimasanpo.core.lesson.LessonRules
import com.elgansayer.shimasanpo.core.session.RecallRounds
import com.elgansayer.shimasanpo.core.session.Study
import com.elgansayer.shimasanpo.core.walk.Lang
import com.elgansayer.shimasanpo.ui.AppModel
import com.elgansayer.shimasanpo.ui.Choices
import com.elgansayer.shimasanpo.ui.EmptyState
import com.elgansayer.shimasanpo.ui.Heading
import com.elgansayer.shimasanpo.ui.Kicker
import com.elgansayer.shimasanpo.ui.PreviewPlayer
import com.elgansayer.shimasanpo.ui.PrimaryButton
import com.elgansayer.shimasanpo.ui.QuietButton
import com.elgansayer.shimasanpo.ui.RiCard
import com.elgansayer.shimasanpo.ui.SecondaryButton
import com.elgansayer.shimasanpo.ui.screens.Toggle
import com.elgansayer.shimasanpo.ui.screens.kanaOnly
import com.elgansayer.shimasanpo.ui.theme.Ri
import com.elgansayer.shimasanpo.ui.theme.Space
import com.elgansayer.shimasanpo.ui.words.Jp
import kotlinx.coroutines.delay

/**
 * The Recall tab (app.js 537-541): see the English, say the Japanese, reveal, rate yourself.
 * Native additions: an answer timer, "Answer the questions" for islands with question-and-answer
 * lines, and rounds that repeat until every card comes out cleanly.
 */
@Composable
fun RecallTab(model: AppModel, s: UserState, lines: List<Sentence>, studyDeck: List<Sentence>) {
    val pairs = remember(lines) { RecallRounds.pairs(lines) }
    var answerMode by rememberSaveable { mutableStateOf(false) }
    var untilClean by rememberSaveable { mutableStateOf(false) }
    val questions = answerMode && pairs.isNotEmpty()
    // Scrolls like the Study and Patterns tabs, so a revealed answer and its grades are never cut off at a large text size.
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Space.gutter),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.widthIn(max = 860.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.md)) {
            if (pairs.isNotEmpty()) {
                Choices(listOf(false to "Say it in Japanese", true to "Answer the questions"), questions, { answerMode = it })
            }
            Toggle("Repeat until every card is clean", untilClean) { untilClean = it }
            key(questions, untilClean) { RecallCards(model, s, lines, studyDeck, if (questions) pairs else null, untilClean) }
            Spacer(Modifier.height(Space.xl))
        }
    }
}

@Composable
private fun RecallCards(
    model: AppModel,
    s: UserState,
    lines: List<Sentence>,
    studyDeck: List<Sentence>,
    pairs: List<RecallRounds.QuestionPair>?,
    untilClean: Boolean,
) {
    val t = Ri.c
    val byQuestion = remember(pairs) { pairs?.associateBy { it.question.id } ?: emptyMap() }
    fun freshQueue(st: UserState): List<String> =
        if (pairs != null) pairs.map { it.question.id }.shuffled().let { q -> LessonRules.sessionLimit(st)?.let { q.take(it) } ?: q }
        else LessonRules.recallQueue(studyDeck, st, kotlin.random.Random.Default)
    // app.js:537 `recallDeck`: the study deck (sentence set, level), shuffled, cut to the session size.
    var queue by rememberSaveable { mutableStateOf(freshQueue(s)) }
    var at by rememberSaveable { mutableIntStateOf(0) }
    var round by rememberSaveable { mutableIntStateOf(1) }
    var reveal by remember { mutableStateOf(false) }
    var hint by remember { mutableStateOf(false) }
    // This round's grades, kept across rotation: one "GRADE<tab>clean<tab>lineId" entry per line.
    var log by rememberSaveable { mutableStateOf("") }
    val entries = remember(log) { log.lineSequence().filter { it.isNotEmpty() }.map { it.split('\t', limit = 3) }.toList() }
    val grades = entries.map { Study.Grade.valueOf(it[0]) }
    val results = entries.map { RecallRounds.Result(it[2], it[1] == "1") }
    // The answer clock: started when the prompt is ready, stopped at the reveal.
    var startedAt by remember { mutableLongStateOf(0L) }
    var elapsed by remember { mutableStateOf<Long?>(null) }
    var now by remember { mutableLongStateOf(0L) }

    if (queue.isEmpty() || (pairs == null && studyDeck.isEmpty())) { EmptyState(Icons.Filled.RecordVoiceOver, "Start with a few sentences."); return }

    fun restart(next: List<String>, nextRound: Int) {
        queue = next; at = 0; round = nextRound; log = ""; reveal = false; hint = false
    }

    if (at >= queue.size) {
        val e = grades.count { it == Study.Grade.EASY }; val h = grades.count { it == Study.Grade.HARD }; val m = grades.count { it == Study.Grade.MISSED }
        val again = RecallRounds.nextRound(results)
        if (untilClean && again.isNotEmpty()) {
            Heading("Round $round done. ${again.size} to go again.")
            Text("$e easy · $h hard · $m missed. A card is clean when you rate it Easy without a hint.", color = t.textSecondary)
            PrimaryButton("Start round ${round + 1}", { restart(again, round + 1) })
        } else {
            Heading(if (untilClean) "Every card came out cleanly." else "You showed up. That counts.")
            Text(
                "$e easy · $h hard · $m missed" + if (untilClean && round > 1) " · $round rounds" else "",
                color = t.textSecondary,
            )
            PrimaryButton("Practise again", { restart(freshQueue(model.learner.value), 1) })
        }
        return
    }

    val id = queue[at]
    val pair = byQuestion[id]
    val target: Sentence = pair?.answer ?: lines.firstOrNull { it.id == id } ?: studyDeck.firstOrNull { it.id == id } ?: run {
        LaunchedEffect(id) { at++ }
        return
    }
    val last = s.progress.records[target.id]?.recallMs

    // Start the clock: at once for English prompts, after the spoken question in answer mode.
    LaunchedEffect(id, at, round) {
        reveal = false; hint = false; elapsed = null; startedAt = 0L
        if (pair != null) {
            model.preview.play("${pair.question.id}/ja-JP", listOf(PreviewPlayer.Part(pair.question.ttsText, Lang.JA, null))) {
                if (!reveal) startedAt = SystemClock.elapsedRealtime()
            }
        } else startedAt = SystemClock.elapsedRealtime()
    }
    LaunchedEffect(id, at, round, reveal, startedAt) {
        while (!reveal && startedAt > 0) { now = SystemClock.elapsedRealtime(); delay(100) }
    }

    Kicker((if (untilClean) "Round $round · " else "") + "Card ${at + 1} of ${queue.size}")
    RiCard {
        if (pair != null) {
            Text("Answer the question", style = MaterialTheme.typography.labelLarge, color = t.textSecondary)
            Text(shown(pair.question, s), style = Ri.jp.hero, color = t.textPrimary)
            Text(pair.question.english, color = t.textSecondary)
        } else {
            Text(target.english, style = MaterialTheme.typography.titleLarge, color = t.textPrimary)
        }
        Spacer(Modifier.height(Space.sm))
        if (reveal) {
            Text(shown(target, s), style = Ri.jp.hero, color = t.textPrimary)
            if (!s.kanaOnly()) Jp(LessonRules.kana(target, LessonRules.spacing(s)), color = t.textSecondary, style = Ri.jp.inline)
            if (s.settingBool("romaji")) Text(target.romaji, color = t.textSecondary)
            if (pair != null) Text(target.english, color = t.textSecondary)
        } else if (hint) Jp((target.tokens.firstOrNull()?.kana ?: "") + "…", style = Ri.jp.body)
        else Text(if (pair != null) "Answer aloud in Japanese, then reveal a model answer." else "Say it in Japanese, then reveal the answer.", color = t.textSecondary)
        // The ticking clock is hidden from TalkBack so it is not read every 100 ms.
        if (!reveal && startedAt > 0) {
            Text(RecallRounds.seconds((now - startedAt).coerceAtLeast(0)), Modifier.clearAndSetSemantics { }, style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
        }
    }
    // Two helpers side by side, then the one step every card needs, full width.
    if (!reveal) {
        EqualButtons {
            SecondaryButton("First-word hint", { hint = true }, enabled = !hint)
            if (pair != null) SecondaryButton("Hear the question", { model.preview.line(pair.question, Lang.JA) }, icon = Icons.AutoMirrored.Filled.VolumeUp)
            else SecondaryButton("Hear English", { model.preview.line(target, Lang.EN) }, icon = Icons.AutoMirrored.Filled.VolumeUp)
        }
        PrimaryButton("Reveal answer", {
            elapsed = if (startedAt > 0 && !hint) SystemClock.elapsedRealtime() - startedAt else null
            reveal = true
            if (s.settingBool("autoAudio")) model.preview.line(target, Lang.JA)
        }, Modifier.fillMaxWidth())
    }
    // app.js:539 recall tools: the mic check sits beside the hint and reveal, before the answer shows.
    if (!reveal) com.elgansayer.shimasanpo.ui.ai.SpeakingCheck(model, target.ttsText)
    else {
        elapsed?.let { ms ->
            Text(
                "Answered in ${RecallRounds.seconds(ms)}" + (last?.let { " · last time ${RecallRounds.seconds(it)}" } ?: "") + ". " + RecallRounds.timeNote(ms),
                color = t.textSecondary, style = MaterialTheme.typography.bodyMedium,
            )
        }
        Text("How did that feel?", color = t.textPrimary)
        EqualButtons {
            for (g in Study.Grade.entries) {
                SecondaryButton(when (g) { Study.Grade.MISSED -> "Missed"; Study.Grade.HARD -> "Hard"; Study.Grade.EASY -> "Easy" }, {
                    val usedHint = hint
                    val ms = elapsed
                    model.update { st -> Study.gradeRecall(st, target.id, g, usedHint, model.today(), ms) }
                    if (g == Study.Grade.EASY && usedHint) model.toast("Saved as supported practice. Try without a hint when you are ready.")
                    if (g == Study.Grade.MISSED) queue = queue.toMutableList().also { it.add(minOf(at + 3, it.size), id) }
                    log += "${g.name}\t${if (RecallRounds.clean(g, usedHint)) 1 else 0}\t$id\n"
                    at++; reveal = false; hint = false
                })
            }
        }
        QuietButton("Listen again", { model.preview.line(target, Lang.JA) }, icon = Icons.AutoMirrored.Filled.VolumeUp)
    }
}
