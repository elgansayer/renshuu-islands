package com.elgansayer.renshuuislands.ui.lesson

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.content.Sentence
import com.elgansayer.renshuuislands.core.lesson.LessonRules
import com.elgansayer.renshuuislands.core.session.RecallRounds
import com.elgansayer.renshuuislands.core.session.Study
import com.elgansayer.renshuuislands.core.walk.Lang
import com.elgansayer.renshuuislands.ui.AppModel
import com.elgansayer.renshuuislands.ui.Choices
import com.elgansayer.renshuuislands.ui.EmptyNote
import com.elgansayer.renshuuislands.ui.Heading
import com.elgansayer.renshuuislands.ui.Kicker
import com.elgansayer.renshuuislands.ui.PreviewPlayer
import com.elgansayer.renshuuislands.ui.PrimaryButton
import com.elgansayer.renshuuislands.ui.QuietButton
import com.elgansayer.renshuuislands.ui.RiCard
import com.elgansayer.renshuuislands.ui.SecondaryButton
import com.elgansayer.renshuuislands.ui.screens.Toggle
import com.elgansayer.renshuuislands.ui.screens.jaSize
import com.elgansayer.renshuuislands.ui.screens.kanaOnly
import com.elgansayer.renshuuislands.ui.theme.Ri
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
    Column(Modifier.padding(16.dp).widthIn(max = 860.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (pairs.isNotEmpty()) {
            Choices(listOf(false to "Say it in Japanese", true to "Answer the questions"), questions, { answerMode = it })
        }
        Toggle("Repeat until every card is clean", untilClean) { untilClean = it }
        key(questions, untilClean) { RecallCards(model, s, lines, studyDeck, if (questions) pairs else null, untilClean) }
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

    if (queue.isEmpty() || (pairs == null && studyDeck.isEmpty())) { EmptyNote("Start with a few sentences."); return }

    fun restart(next: List<String>, nextRound: Int) {
        queue = next; at = 0; round = nextRound; log = ""; reveal = false; hint = false
    }

    if (at >= queue.size) {
        val e = grades.count { it == Study.Grade.EASY }; val h = grades.count { it == Study.Grade.HARD }; val m = grades.count { it == Study.Grade.MISSED }
        val again = RecallRounds.nextRound(results)
        if (untilClean && again.isNotEmpty()) {
            Heading("Round $round done. ${again.size} to go again.")
            Text("$e easy · $h hard · $m missed. A card is clean when you rate it Easy without a hint.", color = t.muted)
            PrimaryButton("Start round ${round + 1}", { restart(again, round + 1) })
        } else {
            Heading(if (untilClean) "Every card came out cleanly." else "You showed up. That counts.")
            Text(
                "$e easy · $h hard · $m missed" + if (untilClean && round > 1) " · $round rounds" else "",
                color = t.muted,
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
            Text("Answer the question", style = MaterialTheme.typography.labelLarge, color = t.muted)
            Text(shown(pair.question, s), fontSize = jaSize(s.settingNumber("fontSize")).sp, lineHeight = (jaSize(s.settingNumber("fontSize")) * 1.5f).sp, color = t.text)
            Text(pair.question.english, color = t.muted)
        } else {
            Text(target.english, style = MaterialTheme.typography.titleLarge, color = t.text)
        }
        Spacer(Modifier.height(8.dp))
        if (reveal) {
            Text(shown(target, s), fontSize = jaSize(s.settingNumber("fontSize")).sp, lineHeight = (jaSize(s.settingNumber("fontSize")) * 1.5f).sp, color = t.text)
            if (!s.kanaOnly()) Text(LessonRules.kana(target, LessonRules.spacing(s)), color = t.accent)
            if (s.settingBool("romaji")) Text(target.romaji, color = t.muted)
            if (pair != null) Text(target.english, color = t.muted)
        } else if (hint) Text((target.tokens.firstOrNull()?.kana ?: "") + "…", color = t.accent)
        else Text(if (pair != null) "Answer aloud in Japanese, then reveal a model answer." else "Say it in Japanese, then reveal the answer.", color = t.faint)
        // The ticking clock is hidden from TalkBack so it is not read every 100 ms.
        if (!reveal && startedAt > 0) {
            Text(RecallRounds.seconds((now - startedAt).coerceAtLeast(0)), Modifier.clearAndSetSemantics { }, style = MaterialTheme.typography.titleMedium, color = t.accent)
        }
    }
    if (!reveal) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SecondaryButton("First-word hint", { hint = true }, enabled = !hint)
        PrimaryButton("Reveal answer", {
            elapsed = if (startedAt > 0 && !hint) SystemClock.elapsedRealtime() - startedAt else null
            reveal = true
            if (s.settingBool("autoAudio")) model.preview.line(target, Lang.JA)
        })
        if (pair != null) QuietButton("Hear the question", { model.preview.line(pair.question, Lang.JA) })
        else QuietButton("Hear English", { model.preview.line(target, Lang.EN) })
    }
    // app.js:539 recall tools: the mic check sits beside the hint and reveal, before the answer shows.
    if (!reveal) com.elgansayer.renshuuislands.ui.ai.SpeakingCheck(model, target.ttsText)
    else {
        elapsed?.let { ms ->
            Text(
                "Answered in ${RecallRounds.seconds(ms)}" + (last?.let { " · last time ${RecallRounds.seconds(it)}" } ?: "") + ". " + RecallRounds.timeNote(ms),
                color = t.muted, style = MaterialTheme.typography.bodySmall,
            )
        }
        Text("How did that feel?", color = t.text)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
            QuietButton("Listen again", { model.preview.line(target, Lang.JA) })
        }
    }
}
