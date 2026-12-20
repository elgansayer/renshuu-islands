package com.elgansayer.shimasanpo.ui.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.elgansayer.shimasanpo.ui.Page
import com.elgansayer.shimasanpo.ui.theme.Radius
import com.elgansayer.shimasanpo.ui.theme.Ri
import com.elgansayer.shimasanpo.ui.theme.Space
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

    Page("Lab", onBack) {
        Text(
            "Turn a transcript or a topic into a kana-only island to study before you listen.",
            style = MaterialTheme.typography.bodyLarge, color = t.textSecondary,
        )
        GeminiConnection(model, conn)
        StatusLine(session.error, color = t.warning)
        TranscriptPanel(model, session)
        TopicPanel(model, session, s)
        OwnListPanel(model, session, s)
        QuestionsPanel(model, session, s)
        NewIsland(model, session, s)
        StickyWords(model, session, s)
        HowTo()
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
            style = MaterialTheme.typography.titleSmall, color = t.textPrimary,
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
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            PrimaryButton(
                if (session.busy) "Building your island…" else "Build a listening island", { session.primeTranscript(model) },
                icon = Icons.Filled.AutoAwesome, enabled = session.transcript.isNotEmpty() && !session.busy,
            )
            if (session.transcript.isNotEmpty()) QuietButton("Clear", { session.clearTranscript() })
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
            Column(Modifier.semantics(mergeDescendants = true) { }, verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Text("${i + 1}. $title", style = MaterialTheme.typography.titleSmall, color = Ri.c.textPrimary)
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
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            AiPrompts.TOPIC_EXAMPLES.forEach { example ->
                SecondaryButton(example, { session.topic = example }, Modifier.semantics { contentDescription = "Use the topic: $example" })
            }
        }
        LevelChoice(session, s)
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

@Composable
private fun LevelChoice(session: AiSession, s: UserState) {
    Text("Challenge level", style = MaterialTheme.typography.titleSmall, color = Ri.c.textPrimary)
    val level = session.topicLevel ?: s.courseLevel.takeIf { it in AiPrompts.LEVELS } ?: "N4"
    Choices(AiPrompts.LEVEL_CHOICES, level, { session.topicLevel = it })
}

/** Native: the learner's own sentences, translated one for one (the core of a personal island). */
@Composable
private fun OwnListPanel(model: AppModel, session: AiSession, s: UserState) {
    val lines = AiPrompts.listLines(session.ownList).size
    AiPanel {
        Heading("Translate my own sentences.")
        Muted("Write the things you want to say about your life, work and plans, one sentence per line, in English. Each line becomes one Japanese sentence to listen to, repeat and say from memory.")
        OutlinedTextField(
            session.ownList, { session.ownList = it.take(AiPrompts.LIST_MAX * (AiPrompts.LIST_LINE_MAX + 1)) }, Modifier.fillMaxWidth(),
            label = { Text("One sentence per line (up to ${AiPrompts.LIST_MAX})") },
            placeholder = { Text("I work as a nurse in Leeds.\nI usually start at seven.\nOn my days off I go hiking.") },
            minLines = 5,
        )
        Muted(if (lines == 0) "About 20 to 30 sentences a day works well." else "$lines ${if (lines == 1) "line" else "lines"}" + if (lines > AiPrompts.LIST_MAX) " · too many, use up to ${AiPrompts.LIST_MAX}" else "")
        LevelChoice(session, s)
        PrimaryButton(
            if (session.busy) "Translating…" else "Make my island", { session.translateOwnList(model) },
            icon = Icons.Filled.AutoAwesome, enabled = lines in 1..AiPrompts.LIST_MAX && !session.busy,
        )
        Muted("Lists longer than ${AiPrompts.LIST_BATCH} lines are sent in parts. Uses your Gemini connection; check the translations as you learn.")
    }
}

/** Native: questions people will ask about a topic, answered in the learner's own words. */
@Composable
private fun QuestionsPanel(model: AppModel, session: AiSession, s: UserState) {
    val t = Ri.c
    val playing by model.preview.playing.collectAsStateWithLifecycle()
    AiPanel {
        Heading("Questions people will ask you.")
        Muted("Get the questions a Japanese speaker might ask about a topic, answer them in English in your own words, and turn them into a question-and-answer island. Practise it in Recall with Answer the questions.")
        OutlinedTextField(
            session.questionTopic, { session.questionTopic = it.take(AiPrompts.TOPIC_MAX) }, Modifier.fillMaxWidth(),
            label = { Text("Topic") },
            placeholder = { Text("My job, my hometown, why I am learning Japanese…") },
            minLines = 1,
        )
        LevelChoice(session, s)
        SecondaryButton(
            if (session.busy && session.questions.isEmpty()) "Finding questions…" else "Get questions", { session.askQuestions(model) },
            enabled = session.questionTopic.isNotBlank() && !session.busy,
        )
        session.questions.forEachIndexed { i, q ->
            HorizontalDivider(color = t.borderSubtle)
            Column(Modifier.semantics(mergeDescendants = true) { }, verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                JaText(q.kana, style = Ri.jp.body)
                Text(q.english, style = MaterialTheme.typography.bodyLarge, color = t.textSecondary)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                val key = "question/$i"
                QuietButton(if (playing == key) "Playing…" else "Listen", { session.play(model, key, q.ttsText) },
                    Modifier.semantics { contentDescription = "Listen to question ${i + 1}" }, icon = Icons.AutoMirrored.Filled.VolumeUp)
                ReportAiButton(model, AiReport.Feature.QUESTION, { listOf(q.ttsText, q.kana, q.english).filter { it.isNotEmpty() }.joinToString("\n") }, "question ${i + 1}", { session.removeQuestion(model, i) })
            }
            OutlinedTextField(
                session.answers[i].orEmpty(), { session.answers[i] = it.take(AiPrompts.LIST_LINE_MAX) }, Modifier.fillMaxWidth(),
                label = { Text("Your answer in English") },
            )
        }
        if (session.questions.isNotEmpty()) {
            HorizontalDivider(color = t.borderSubtle)
            val answered = session.questions.indices.count { !session.answers[it].isNullOrBlank() }
            PrimaryButton(
                if (session.busy) "Building your island…" else "Make my Q&A island ($answered answered)", { session.buildAnswers(model) },
                icon = Icons.Filled.AutoAwesome, enabled = answered > 0 && !session.busy,
            )
            Muted("Questions you leave blank are skipped.")
        }
    }
}

/** Native: words missed again and again in Vocabulary drills, without a memory hook yet. */
@Composable
private fun StickyWords(model: AppModel, session: AiSession, s: UserState) {
    val data = com.elgansayer.shimasanpo.ui.words.rememberWordsData(model) ?: return
    val bank = com.elgansayer.shimasanpo.core.words.WordBank.from(s.dictionary)
    val words = remember(s.dictionary, s.mnemonics) { data.vocab.sticky(bank, s.mnemonics) }
    if (words.isEmpty()) return
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    val word = words.firstOrNull { it.id == chosen } ?: words.first()
    AiPanel {
        Kicker("Words that keep slipping")
        Heading("Give them a hook.")
        Muted("Missed ${com.elgansayer.shimasanpo.core.words.WordBank.STICKY_MISSES} or more times in Vocabulary drills. A vivid picture linking the sound to the meaning helps them stick.")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            words.forEach { w -> SecondaryButton(w.k, { chosen = w.id }, selected = w.id == word.id) }
        }
        Column(Modifier.semantics(mergeDescendants = true) { }, verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            JaText(word.k, style = Ri.jp.hero)
            Text(word.meaning + " · missed ${bank.misses(word.id)} times", style = MaterialTheme.typography.bodyLarge, color = Ri.c.textPrimary)
        }
        MemoryHookEditor(model, session, word.k, word.meaning)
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
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            words.forEach { w ->
                val on = w.kana == word.kana
                val missed = s.vocabMissed[w.kana] != null
                // The chosen word carries a tick as well as its colour, like the app's other chips.
                Row(
                    Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp).clip(Radius.md)
                        .background(if (on) t.primaryContainer else t.surface2)
                        .border(1.dp, if (on) t.primary else t.borderStrong, Radius.md)
                        .androidSelectable(on) { session.wordKana = w.kana }
                        .semantics { if (missed) contentDescription = "${w.kana}, to review" }
                        .padding(horizontal = Space.md, vertical = Space.sm),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (on) {
                        Icon(Icons.Filled.Check, null, Modifier.size(20.dp), tint = t.onPrimaryContainer)
                        Spacer(Modifier.width(Space.xs))
                    }
                    JaText(w.kana + if (missed) " ·" else "", style = MaterialTheme.typography.bodyLarge, color = if (on) t.onPrimaryContainer else t.textPrimary)
                }
            }
        }
        Column(Modifier.semantics(mergeDescendants = true) { }, verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            JaText(word.kana, style = Ri.jp.hero)
            Text(listOf(word.romaji, word.pos).filter { it.isNotEmpty() }.joinToString(" · "), style = MaterialTheme.typography.bodyLarge, color = t.textSecondary)
            Text(word.meaning, style = MaterialTheme.typography.bodyLarge, color = t.textPrimary)
        }
        val key = "hook/${word.kana}"
        QuietButton(if (playing == key) "Playing…" else "Listen", {
            model.preview.play(key, listOf(PreviewPlayer.Part(word.tts.ifEmpty { word.kana }, Lang.JA, null)))
        }, Modifier.semantics { contentDescription = "Listen to ${word.kana}" }, icon = Icons.AutoMirrored.Filled.VolumeUp)
        MemoryHookEditor(model, session, word.kana, word.meaning)
        Muted("AI sound hooks need the Gemini AI helper above. They are memory cues, not pronunciation guides.")
    }
}
