package com.elgansayer.shimasanpo.ui.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.elgansayer.shimasanpo.core.ai.AiIslands
import com.elgansayer.shimasanpo.core.ai.AiPrompts
import com.elgansayer.shimasanpo.core.ai.AiReport
import com.elgansayer.shimasanpo.core.backup.UserState
import com.elgansayer.shimasanpo.core.content.Sentence
import com.elgansayer.shimasanpo.core.content.Token
import com.elgansayer.shimasanpo.core.walk.Lang
import com.elgansayer.shimasanpo.data.ContentStore
import com.elgansayer.shimasanpo.ui.AppModel
import com.elgansayer.shimasanpo.ui.Choices
import com.elgansayer.shimasanpo.ui.Heading
import com.elgansayer.shimasanpo.ui.Kicker
import com.elgansayer.shimasanpo.ui.PreviewPlayer
import com.elgansayer.shimasanpo.ui.PrimaryButton
import com.elgansayer.shimasanpo.ui.QuietButton
import com.elgansayer.shimasanpo.ui.SecondaryButton
import com.elgansayer.shimasanpo.ui.androidSelectable
import com.elgansayer.shimasanpo.ui.islandOf
import com.elgansayer.shimasanpo.ui.theme.Ri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The Lab (app.js 602 `labView`, 634 topic form, 601 sound hooks): build a kana-only listening
 * island from a pasted transcript or a topic, and keep sound hooks (`mnemonics`) for the active
 * island's words. Every AI request needs the learner's consent and key.
 */
@Composable
fun LabScreen(model: AppModel, onBack: () -> Unit) {
    val session: AiSession = viewModel()
    val conn = rememberAiConnection(model)
    val s by model.learner.collectAsStateWithLifecycle()
    val t = Ri.c

    AiPage(onBack) {
        Kicker("Lab")
        Heading("Make your next listen feel familiar.", style = MaterialTheme.typography.headlineMedium)
        Text("Bring a Japanese podcast or video transcript, or a topic. Get a kana-only island of useful sentences and vocabulary before you listen.", color = t.muted)
        GeminiConnection(model, conn)
        StatusLine(session.error, color = t.gold)
        TranscriptPanel(model, session)
        HowTo()
        TopicPanel(model, session, s)
        NewIsland(model, session, s)
        SoundHooks(model, session, s)
    }
}

@Composable
private fun TranscriptPanel(model: AppModel, session: AiSession) {
    val t = Ri.c
    AiPanel {
        Heading("A listening island from a transcript")
        Text(
            if (session.transcript.isEmpty()) "Paste a Japanese transcript" else "Transcript ready · ${session.transcript.length} characters",
            style = MaterialTheme.typography.titleSmall, color = t.text,
        )
        Muted("The original text stays hidden; only kana is shown in your island.")
        // Hidden like a password, as on the web: the transcript's kanji is never shown.
        OutlinedTextField(
            session.transcript, { session.transcript = it }, Modifier.fillMaxWidth(),
            label = { Text("Paste the Japanese transcript here; original text is hidden") },
            maxLines = 4,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryButton(
                if (session.busy) "Building your island…" else "Build a listening island", { session.primeTranscript(model) },
                icon = Icons.Filled.AutoAwesome, enabled = session.transcript.isNotEmpty() && !session.busy,
            )
            if (session.transcript.isNotEmpty()) SecondaryButton("Clear", { session.clearTranscript() })
        }
        Muted("When you choose Build, the transcript is sent to Gemini using your key. Nothing is sent while you paste.")
    }
}

@Composable
private fun HowTo() {
    AiPanel {
        Kicker("A softer way into real Japanese")
        Heading("Before you press play")
        listOf(
            "Get a foothold." to "Prime useful words with the sound hooks below.",
            "Find the rhythm." to "Shadow the new sentences a few times.",
            "Listen for familiar shapes." to "Return to the original audio with more to recognise.",
        ).forEachIndexed { i, (title, body) ->
            Column(Modifier.semantics(mergeDescendants = true) { }) {
                Text("${i + 1}. $title", style = MaterialTheme.typography.titleSmall, color = Ri.c.text)
                Muted(body)
            }
        }
    }
}

@Composable
private fun TopicPanel(model: AppModel, session: AiSession, s: UserState) {
    AiPanel {
        Heading("Make an island of your own.")
        Muted("Describe a topic, a situation, or paste the English sentences you wish you could say.")
        OutlinedTextField(
            session.topic, { session.topic = it.take(AiPrompts.TOPIC_MAX) }, Modifier.fillMaxWidth(),
            label = { Text("What would you like to talk about?") },
            placeholder = { Text("Ordering breakfast at a small café, asking about the menu, and paying by card…") },
            minLines = 3,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AiPrompts.TOPIC_EXAMPLES.forEach { example ->
                SecondaryButton(example, { session.topic = example }, Modifier.semantics { contentDescription = "Use the topic: $example" })
            }
        }
        Text("Challenge level", style = MaterialTheme.typography.titleSmall, color = Ri.c.text)
        val level = session.topicLevel ?: s.courseLevel.takeIf { it in AiPrompts.LEVELS } ?: "N4"
        Choices(AiPrompts.LEVEL_CHOICES, level, { session.topicLevel = it })
        PrimaryButton(
            if (session.busy) "Building your island…" else "Generate my island", { session.generate(model) },
            icon = Icons.Filled.AutoAwesome, enabled = session.topic.isNotBlank() && !session.busy,
        )
        Muted("Uses your Gemini connection. AI suggestions can make mistakes; review new sentences as you learn.")
    }
}

/** The island the AI just made, with a way to report it (it is then removed). */
@Composable
private fun NewIsland(model: AppModel, session: AiSession, s: UserState) {
    val id = session.lastIslandId ?: return
    val text = AiIslands.reportText(s, id) ?: return
    AiPanel {
        Kicker("Your new island")
        Heading(text.lines().first())
        Muted("It is on your island map now. If anything in it is offensive, harmful or wrong, report it here.")
        ReportAiButton(model, AiReport.Feature.ISLAND, { text }, "the new island", { session.removeIsland(model, id) }, removes = true)
    }
}

/** Lines of the active island with their tokens (the web's `deck()`), loaded off the main thread. */
private fun deck(content: ContentStore, s: UserState): List<Sentence> =
    if (s.activeIslandId == "saved") s.favorites.mapNotNull { id -> content.fullSentence(id) ?: s.sentences.firstOrNull { it.id == id } }
    else content.fullLines(s.activeIslandId) + s.sentences.filter { it.islandId == s.activeIslandId }

@Composable
private fun SoundHooks(model: AppModel, session: AiSession, s: UserState) {
    val t = Ri.c
    val ready by model.ready.collectAsStateWithLifecycle()
    val playing by model.preview.playing.collectAsStateWithLifecycle()
    val content = ready?.content
    val words by produceState(emptyList<Token>(), content, s.activeIslandId, s.customSentences, s.favorites, s.vocabMissed) {
        value = if (content == null) emptyList() else withContext(Dispatchers.IO) {
            runCatching { AiIslands.vocab(deck(content, s), s.vocabMissed, model.today()) }.getOrDefault(emptyList())
        }
    }
    val islandName = content?.islandOf(s, s.activeIslandId)?.name ?: if (s.activeIslandId == "saved") "Saved lines" else "your island"
    AiPanel {
        Kicker("A little hook for your memory")
        Heading("Make it memorable.")
        Muted("Write a sound association that works for you, or ask the AI for an idea. Words from $islandName.")
        if (words.isEmpty()) {
            Muted("Words will appear here. Choose an island with sentences to begin.")
            return@AiPanel
        }
        val word = words.firstOrNull { it.kana == session.wordKana } ?: words.first()
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            words.forEach { w ->
                val on = w.kana == word.kana
                val missed = s.vocabMissed[w.kana] != null
                Box(
                    Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp).clip(RoundedCornerShape(10.dp))
                        .background(if (on) t.accentSoft else t.panelSoft)
                        .border(1.dp, if (on) t.accent else t.border, RoundedCornerShape(10.dp))
                        .androidSelectable(on) { session.wordKana = w.kana }
                        .semantics { if (missed) contentDescription = "${w.kana}, to review" }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) { JaText(w.kana + if (missed) " ·" else "", style = MaterialTheme.typography.bodyLarge, color = if (on) t.accent else t.text) }
            }
        }
        Column(Modifier.semantics(mergeDescendants = true) { }) {
            JaText(word.kana, style = MaterialTheme.typography.headlineSmall)
            Text(listOf(word.romaji, word.pos).filter { it.isNotEmpty() }.joinToString(" · "), color = t.muted)
            Text(word.meaning, color = t.text)
        }
        val key = "hook/${word.kana}"
        QuietButton(if (playing == key) "Playing…" else "Listen", {
            model.preview.play(key, listOf(PreviewPlayer.Part(word.tts.ifEmpty { word.kana }, Lang.JA, null)))
        }, Modifier.semantics { contentDescription = "Listen to ${word.kana}" }, icon = Icons.AutoMirrored.Filled.VolumeUp)
        val draft = session.noteDrafts[word.kana] ?: s.mnemonics[word.kana].orEmpty()
        OutlinedTextField(
            draft, { session.noteDrafts[word.kana] = it.take(2999) }, Modifier.fillMaxWidth(),
            label = { Text("Your mnemonic") },
            placeholder = { Text("A familiar sound, a funny image…") },
            minLines = 3,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton("Save note", { session.saveNote(model, word.kana, draft) })
            PrimaryButton(
                if (session.busy) "Thinking…" else "Find a sound hook", { session.aiMnemonic(model, word.kana, word.meaning) },
                icon = Icons.Filled.AutoAwesome, enabled = !session.busy,
            )
            // Any saved note can be reported: an AI hook stays reportable after edits and restarts.
            val saved = s.mnemonics[word.kana].orEmpty()
            if (saved.isNotBlank()) {
                ReportAiButton(model, AiReport.Feature.SOUND_HOOK, { "${word.kana} (${word.meaning}): $saved" }, "the sound hook for ${word.kana}", { session.clearHook(model, word.kana) })
            }
        }
        Muted("AI sound hooks need the Gemini AI helper above. They are memory cues, not pronunciation guides.")
    }
}
