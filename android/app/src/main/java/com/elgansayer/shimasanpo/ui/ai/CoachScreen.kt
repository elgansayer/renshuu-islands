package com.elgansayer.shimasanpo.ui.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.elgansayer.shimasanpo.core.ai.AiReport
import com.elgansayer.shimasanpo.core.ai.RecognizerChoice
import com.elgansayer.shimasanpo.core.ai.SpeechRules
import com.elgansayer.shimasanpo.ui.AppModel
import com.elgansayer.shimasanpo.ui.Choices
import com.elgansayer.shimasanpo.ui.Heading
import com.elgansayer.shimasanpo.ui.Kicker
import com.elgansayer.shimasanpo.ui.PrimaryButton
import com.elgansayer.shimasanpo.ui.QuietButton
import com.elgansayer.shimasanpo.ui.SecondaryButton
import com.elgansayer.shimasanpo.ui.Page
import com.elgansayer.shimasanpo.ui.theme.JA
import com.elgansayer.shimasanpo.ui.theme.Ri
import com.elgansayer.shimasanpo.ui.theme.Space

/**
 * The kana coach (app.js 603 `coachView`): a one-minute monologue reviewed by the AI, or a relaxed
 * conversation reviewed at the end. Speech is transcribed by the phone's recogniser (on-device
 * when possible); the AI receives text only, and only after the learner presses a button.
 */
@Composable
fun CoachScreen(model: AppModel, onBack: () -> Unit) {
    val session: AiSession = viewModel()
    val conn = rememberAiConnection(model)
    val playing by model.preview.playing.collectAsStateWithLifecycle()
    val capture = rememberSpeechCapture(model, CaptureMode.TRANSCRIBE) { text -> session.spokenText(text); null }
    val t = Ri.c
    val chatMode = session.chatMode

    Page("Kana coach", onBack, context = if (chatMode) "Keep the conversation going." else "A minute in your own words.") {
        Choices(listOf(false to "One-minute speak", true to "Conversation"), chatMode, { mode ->
            capture.cancel()
            model.preview.stop()
            session.setMode(mode)
        })
        Text(
            if (chatMode) "Speak or type in kana. The coach replies when you finish, so take your time."
            else "Talk about your day or your plans. Speak or type, then ask for corrections.",
            style = MaterialTheme.typography.bodyLarge, color = t.textSecondary,
        )

        GeminiConnection(model, conn)
        if (capture.probed && (capture.choice == RecognizerChoice.NEEDS_CONSENT || capture.choice == RecognizerChoice.ONLINE)) OnlineSpeechConsent(conn)

        if (chatMode) HandsFree(model, session, capture)
        if (chatMode) ChatLog(model, session, playing)

        AiPanel {
            OutlinedTextField(
                session.coachText, { session.coachText = it }, Modifier.fillMaxWidth(),
                label = { Text("Your Japanese in kana") },
                placeholder = { Text("Type in kana, or use the microphone to capture your words…") },
                minLines = 3,
                textStyle = MaterialTheme.typography.bodyLarge.copy(localeList = JA),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm), itemVerticalAlignment = Alignment.CenterVertically) {
                // The ticking timer is hidden from TalkBack so it is not read every second.
                if (capture.listening) Text(SpeechRules.timer(capture.seconds), Modifier.clearAndSetSemantics { }, style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
                SecondaryButton(
                    if (capture.busy) "Finish speaking" else "Record & transcribe", { capture.toggle() },
                    icon = if (capture.busy) Icons.Filled.Stop else Icons.Filled.Mic, selected = capture.busy,
                )
                if (capture.canDownloadJapanese) SecondaryButton("Get Japanese recognition", { capture.downloadJapanese() })
            }
            StatusLine(capture.status ?: if (session.coachText == SpeechRules.SPOKEN_PLACEHOLDER) SpeechRules.READY_FOR_COACH else null)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                PrimaryButton(
                    when {
                        session.busy -> "Coach is thinking…"
                        chatMode -> "Send my turn"
                        else -> "Get kana feedback"
                    },
                    { if (chatMode) session.send(model) else session.review(model) },
                    icon = Icons.Filled.AutoAwesome,
                    enabled = !session.busy && !capture.busy && !session.handsFree,
                )
                if (chatMode && session.chat.isNotEmpty()) SecondaryButton("Finish & review", { session.endChat(model) }, enabled = !session.busy && !capture.busy)
            }
            StatusLine(session.error, color = t.warning)
            Muted(
                (if (chatMode) "AI replies use Gemini. " else "Feedback uses Gemini. ") +
                    "Microphone access is requested when you record. " + recogniserNote(capture),
            )
        }

        Feedback(model, session, playing)
    }
}

/**
 * Native hands-free turns: the coach's reply plays, the microphone opens, the turn is sent when
 * you pause, and so on. The screen stays on while it runs because the microphone stops whenever
 * the app is hidden.
 */
@Composable
private fun HandsFree(model: AppModel, session: AiSession, capture: SpeechCapture) {
    val view = androidx.compose.ui.platform.LocalView.current
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    fun stop(message: String? = null) {
        if (!session.handsFree) return
        session.handsFree = false
        capture.cancel()
        message?.let(model::toast)
    }
    // Every turn ends here exactly once. The microphone opens again only after the coach's reply
    // played to the end while the app is in view; anything else ends hands-free, so it never
    // waits silently or picks up the coach's own voice.
    fun next(replyPlayed: Boolean) {
        if (!session.handsFree) return
        if (replyPlayed && lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) capture.start() else stop()
    }
    androidx.compose.runtime.SideEffect {
        capture.singleTurn = session.handsFree
        capture.onTurnEnd = { turn ->
            when {
                !session.handsFree -> Unit
                turn == null -> stop("Hands-free paused after a silence. Turn it on again to carry on.")
                else -> session.send(model, ::next)
            }
        }
    }
    androidx.compose.runtime.DisposableEffect(session.handsFree) {
        view.keepScreenOn = session.handsFree
        onDispose { view.keepScreenOn = false }
    }
    // Hidden app: the microphone has stopped, so end hands-free and drop a reply still on its way.
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_STOP) {
        if (session.handsFree) { stop(); session.cancel() }
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            session.handsFree = false
            capture.singleTurn = false
            capture.onTurnEnd = {}
        }
    }
    AiPanel {
        com.elgansayer.shimasanpo.ui.screens.Toggle("Hands-free conversation", session.handsFree) { on ->
            if (on) { session.handsFree = true; session.greet(model, ::next) } else { stop(); model.preview.stop() }
        }
        Muted(
            if (session.handsFree) "Speak when the coach has finished. A pause sends your turn, and the coach replies aloud. The screen stays on; hold the phone as if you were recording a voice message. Leaving the app ends hands-free."
            else "Talk while you walk: the coach replies aloud and listens again after each reply. Finish & review turns your turns into corrected sentences.",
        )
    }
}

private fun recogniserNote(capture: SpeechCapture): String = when (capture.choice) {
    RecognizerChoice.ON_DEVICE -> "Your speech is recognised on this phone; no audio leaves it."
    RecognizerChoice.ONLINE -> "Your speech is recognised by this phone's online service, which you agreed to."
    RecognizerChoice.NEEDS_CONSENT -> "Speech recognition here needs an online service; it stays off until you agree."
    RecognizerChoice.NONE -> if (capture.probed) "This phone has no speech recognition, so type in kana." else ""
}

/** The conversation so far: one row per turn with its speaker, divided by a thin rule. */
@Composable
private fun ChatLog(model: AppModel, session: AiSession, playing: String?) {
    val t = Ri.c
    AiPanel {
        Heading("Conversation")
        if (session.chat.isEmpty()) Muted("Try introducing yourself, or asking about the weekend.")
        session.chat.forEachIndexed { i, m ->
            val coach = m.role == "assistant"
            if (i > 0) HorizontalDivider(color = t.borderSubtle)
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) { }, verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                    Text(
                        if (coach) "Kana coach" else "You", style = MaterialTheme.typography.titleSmall,
                        color = if (coach) t.textPrimary else t.textSecondary,
                    )
                    if (m.hidden) Muted("Reply hidden after your report.")
                    else {
                        JaText(m.kana.ifEmpty { SpeechRules.SPOKEN_TURN }, style = Ri.jp.body)
                        if (m.english.isNotEmpty()) Muted(m.english)
                    }
                }
                if (coach && !m.hidden) {
                    val key = "chat/$i"
                    IconButton({ session.play(model, key, m.ttsText) }, Modifier.semantics { contentDescription = if (playing == key) "Playing coach reply" else "Play coach reply" }) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, null, Modifier.size(24.dp), tint = t.primary)
                    }
                }
            }
            if (coach && !m.hidden) {
                ReportAiButton(model, AiReport.Feature.COACH_REPLY, { "${m.ttsText}\n${m.kana}\n${m.english}" }, "this coach reply", { session.hideReply(model, i) })
            }
        }
        // One polite announcement per reply; the log itself is not a live region, so it is never re-read.
        val replies = session.chat.count { it.role == "assistant" }
        StatusLine(if (replies > 0) "The coach replied to turn $replies. The reply plays aloud." else null)
    }
}

@Composable
private fun Feedback(model: AppModel, session: AiSession, playing: String?) {
    val t = Ri.c
    AiPanel {
        Kicker("Words to take with you")
        Heading("A little clearer each time.")
        if (session.coachResults.isEmpty()) {
            Muted("Your coach will suggest useful, natural sentences here. Keep any you want to practise again.")
            Column(Modifier.semantics(mergeDescendants = true) { }, verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Text("Something to talk about", style = MaterialTheme.typography.titleSmall, color = t.textPrimary)
                Text("What does a good weekend look like for you?", style = MaterialTheme.typography.bodyLarge, color = t.textSecondary)
            }
        } else {
            if (session.coachResults.size > 1) {
                SecondaryButton("Add all ${session.coachResults.size} to a new island", { session.addAllCorrections(model) }, icon = Icons.Filled.Add)
            }
            session.coachResults.forEachIndexed { i, r ->
                HorizontalDivider(color = t.borderSubtle)
                Column(Modifier.semantics(mergeDescendants = true) { }, verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                    JaText(r.kana, style = Ri.jp.body)
                    Text(r.english, color = t.textPrimary, style = MaterialTheme.typography.bodyLarge)
                    if (r.note.isNotEmpty()) Muted(r.note)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    val key = "coach/$i"
                    QuietButton(if (playing == key) "Playing…" else "Listen", { session.play(model, key, r.ttsText) }, Modifier.semantics { contentDescription = "Listen to suggestion ${i + 1}" }, icon = Icons.AutoMirrored.Filled.VolumeUp)
                    SecondaryButton("Add to my island", { session.addCorrection(model, r) }, Modifier.semantics { contentDescription = "Add suggestion ${i + 1} to my island" }, icon = Icons.Filled.Add)
                    ReportAiButton(model, AiReport.Feature.COACH_FEEDBACK, { listOf(r.ttsText, r.kana, r.english, r.note).filter { it.isNotEmpty() }.joinToString("\n") }, "suggestion ${i + 1}", { session.removeCoachResult(model, r) })
                }
            }
        }
    }
}
