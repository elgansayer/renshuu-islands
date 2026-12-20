package com.elgansayer.shimasanpo.ui.ai

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.elgansayer.shimasanpo.ai.AiPrefs
import com.elgansayer.shimasanpo.core.ai.AiAccess
import com.elgansayer.shimasanpo.core.ai.AiFailure
import com.elgansayer.shimasanpo.core.ai.AiIslands
import com.elgansayer.shimasanpo.core.ai.AiPrompts
import com.elgansayer.shimasanpo.core.ai.AiTerms
import com.elgansayer.shimasanpo.core.ai.ChatTurn
import com.elgansayer.shimasanpo.core.ai.CoachLine
import com.elgansayer.shimasanpo.core.ai.GeminiText
import com.elgansayer.shimasanpo.core.ai.GeneratedIsland
import com.elgansayer.shimasanpo.core.ai.SpeechRules
import com.elgansayer.shimasanpo.core.backup.UserState
import com.elgansayer.shimasanpo.core.walk.Lang
import com.elgansayer.shimasanpo.ui.AppModel
import com.elgansayer.shimasanpo.ui.PreviewPlayer
import com.elgansayer.shimasanpo.ui.islandOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * One chat turn as shown: [kana] is never kanji; [ttsText] is the hidden speech text. A [hidden]
 * coach reply was reported: it is no longer shown, played or sent back to the AI.
 */
data class ChatEntry(val role: String, val kana: String, val english: String, val ttsText: String, val hidden: Boolean = false)

/**
 * Coach and Lab state for one visit (survives rotation, not process death, like the web's `ui`).
 * Port of app.js 655 `withAI`: one request at a time; leaving the screen cancels it.
 */
class AiSession(app: Application) : AndroidViewModel(app) {
    private val prefs = AiPrefs(app)
    private var job: Job? = null

    var busy by mutableStateOf(false); private set
    /** The last AI or input problem, shown inline and announced politely. */
    var error by mutableStateOf<String?>(null)

    // Coach (app.js 603)
    var chatMode by mutableStateOf(false)
    val chat = mutableStateListOf<ChatEntry>()
    var coachText by mutableStateOf("")
    /** The recogniser's text when it contains kanji; the box shows a placeholder instead. */
    var spoken by mutableStateOf("")
    val coachResults = mutableStateListOf<CoachLine>()

    // Lab (app.js 601, 602, 634)
    /** Pasted transcript, held only in memory and never shown (app.js 602 `transcriptBuffer`). */
    var transcript by mutableStateOf("")
    var topic by mutableStateOf("")
    var topicLevel by mutableStateOf<String?>(null)
    var wordKana by mutableStateOf<String?>(null)
    val noteDrafts = mutableStateMapOf<String, String>()
    var lastIslandId by mutableStateOf<String?>(null)

    // Native additions to the Lab: the learner's own list, and questions about a topic
    var ownList by mutableStateOf("")
    var questionTopic by mutableStateOf("")
    val questions = mutableStateListOf<CoachLine>()
    /** The learner's English answer for each question, by index in [questions]. */
    val answers = mutableStateMapOf<Int, String>()

    // Native addition to the Coach: hands-free turns
    var handsFree by mutableStateOf(false)

    private fun <T> withAI(model: AppModel, work: suspend (GeminiText, AiAccess, String) -> T, onFailure: () -> Unit = {}, onSuccess: (T) -> Unit) {
        if (busy) { onFailure(); return }
        busy = true
        error = null
        job = viewModelScope.launch {
            try {
                val record = prefs.current().record(AiTerms.gemini)
                val key = withContext(Dispatchers.IO) { model.graph.secrets.get(AiPrefs.GEMINI_KEY) }
                val result = work(model.graph.ai, AiAccess(record, key), model.learner.value.courseLevel)
                busy = false
                onSuccess(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: AiFailure) {
                error = e.message
                onFailure()
            } catch (_: Exception) {
                error = "The AI service is unavailable. Check your connection and the AI helper settings."
                onFailure()
            } finally {
                busy = false
            }
        }
    }

    fun cancel() { job?.cancel(); busy = false }

    override fun onCleared() { job?.cancel() }

    // ---- Coach ----

    /** `coach-mode`. */
    fun setMode(chat: Boolean) { chatMode = chat; error = null }

    private fun currentText(): String = SpeechRules.coachText(coachText, spoken)

    /** Recognised speech arrives: kana is shown; kanji stays hidden behind the placeholder (app.js 640). */
    fun spokenText(text: String) {
        spoken = text
        coachText = SpeechRules.boxText(text)
    }

    /** `coach-review` (app.js 659). */
    fun review(model: AppModel) {
        val text = currentText()
        if (text.isEmpty()) { model.toast("Record a short take or type your words in kana first."); return }
        withAI(model, { c, a, _ -> c.coach(text, a) }) { coachResults.clear(); coachResults.addAll(it) }
    }

    /**
     * `send-chat` (app.js 660). [onReplyDone] runs once however the turn ends: true when the
     * reply played to the end, false when it was stopped or nothing was sent (hands-free turns
     * listen again only after a completed reply).
     */
    fun send(model: AppModel, onReplyDone: ((played: Boolean) -> Unit)? = null) {
        val text = currentText()
        if (text.isEmpty()) { model.toast("Say or type a turn first."); onReplyDone?.invoke(false); return }
        val history = chat.filterNot { it.hidden }.map { ChatTurn(it.role, it.ttsText) } + ChatTurn("user", text)
        withAI(model, { c, a, level -> c.chat(history, level, a) }, { onReplyDone?.invoke(false) }) { r ->
            chat += ChatEntry("user", SpeechRules.visibleTurn(text), "", text)
            chat += ChatEntry("assistant", r.kana, r.english, r.ttsText)
            coachText = ""
            spoken = ""
            play(model, "chat/${chat.lastIndex}", r.ttsText, onReplyDone)
        }
    }

    /** Native: hands-free starts with the coach's greeting when the conversation is empty. */
    fun greet(model: AppModel, onReplyDone: ((played: Boolean) -> Unit)? = null) {
        if (chat.isNotEmpty()) { onReplyDone?.invoke(true); return }
        withAI(model, { c, a, level -> c.chat(emptyList(), level, a) }, { onReplyDone?.invoke(false) }) { r ->
            chat += ChatEntry("assistant", r.kana, r.english, r.ttsText)
            play(model, "chat/${chat.lastIndex}", r.ttsText, onReplyDone)
        }
    }

    /** `end-chat` (app.js 785): review every learner turn, then show the corrections. */
    fun endChat(model: AppModel) {
        val text = chat.filter { it.role == "user" }.joinToString("\n") { it.ttsText }
        if (text.isEmpty()) return
        withAI(model, { c, a, _ -> c.coach(text, a, AiPrompts.CONVERSATION_CORRECTIONS) }) { coachResults.clear(); coachResults.addAll(it); chatMode = false; handsFree = false }
    }

    /** A reported coach reply stays in place as a placeholder, so the turn order still reads. */
    fun hideReply(model: AppModel, index: Int) {
        val entry = chat.getOrNull(index) ?: return
        if (model.preview.playing.value == "chat/$index") model.preview.stop()
        chat[index] = entry.copy(hidden = true)
    }

    /** A reported suggestion is removed from the list. */
    fun removeCoachResult(model: AppModel, line: CoachLine) {
        val i = coachResults.indexOf(line)
        if (i < 0) return
        if (model.preview.playing.value == "coach/$i") model.preview.stop()
        coachResults.removeAt(i)
    }

    /** `chat-play` and `coach-audio`: the learner's chosen voice, no listening credit. */
    fun play(model: AppModel, key: String, ttsText: String, onDone: ((completed: Boolean) -> Unit)? = null) =
        model.preview.play(key, listOf(PreviewPlayer.Part(ttsText, Lang.JA, null)), onDone)

    /** Native: every suggestion becomes one new personal island, so a whole conversation can be practised. */
    fun addAllCorrections(model: AppModel) {
        if (model.ready.value == null) return
        val now = model.learner.value
        val lines = coachResults.toList()
        if (lines.isEmpty()) return
        val name = "Conversation " + model.today()
        val level = now.courseLevel
        val seed = AiIslands.idSeed(System.currentTimeMillis())
        val added = try { AiIslands.addLines(now, name, lines, level, seed) } catch (e: AiFailure) { model.toast(e.message ?: "These sentences could not be added."); return }
        model.update { s -> runCatching { AiIslands.addLines(s, name, lines, level, seed).state }.getOrDefault(s) }
        lastIslandId = added.islandId
        model.toast("Added ${added.count} ${if (added.count == 1) "sentence" else "sentences"} to $name.")
    }

    /** `coach-add` (app.js 788): the correction becomes a sentence on the active island. */
    fun addCorrection(model: AppModel, line: CoachLine) {
        val ready = model.ready.value ?: return
        val now = model.learner.value
        val level = ready.content.islandOf(now, now.activeIslandId)?.level
        val seed = AiIslands.idSeed(System.currentTimeMillis())
        val added = try {
            AiIslands.addManual(now, line.english, line.kana, "", line.note, line.ttsText, level, seed)
        } catch (e: AiFailure) { model.toast(e.message ?: "This sentence could not be added."); return }
        model.update { s -> runCatching { AiIslands.addManual(s, line.english, line.kana, "", line.note, line.ttsText, level, seed).state }.getOrDefault(s) }
        val name = if (added.islandId == "my-words") "My own words" else ready.content.islandOf(now, added.islandId)?.name ?: "your island"
        model.toast("Added to $name.")
    }

    // ---- Lab ----

    /** `ai-mnemonic` (app.js 784). */
    fun aiMnemonic(model: AppModel, kana: String, meaning: String) {
        withAI(model, { c, a, _ -> c.mnemonic(kana, meaning, a) }) { text ->
            noteDrafts[kana] = text
            saveNote(model, kana, text, announce = false)
        }
    }

    /** A reported sound hook is cleared from the draft and the saved note. */
    fun clearHook(model: AppModel, kana: String) {
        noteDrafts[kana] = ""
        saveNote(model, kana, "", announce = false)
    }

    /** `save-mnemonic` (app.js 783). */
    fun saveNote(model: AppModel, kana: String, text: String, announce: Boolean = true) {
        try { AiIslands.saveMnemonic(model.learner.value, kana, text) } catch (e: AiFailure) { error = e.message; return }
        error = null
        model.update { s -> runCatching { AiIslands.saveMnemonic(s, kana, text) }.getOrDefault(s) }
        if (announce) model.toast("Your memory hook is saved.")
    }

    /** `prime-transcript` (app.js 782). */
    fun primeTranscript(model: AppModel) {
        val source = transcript
        if (source.isEmpty()) return
        withAI(model, { c, a, level -> c.primeTranscript(source, level, a) }) { addIsland(model, it) }
    }

    /** `clear-transcript` (app.js 781). */
    fun clearTranscript() { transcript = "" }

    /** The topic form (app.js 864). */
    fun generate(model: AppModel) {
        val request = AiPrompts.topicRequest(topic, topicLevel ?: model.learner.value.courseLevel) ?: run {
            error = "Describe a topic first."
            return
        }
        withAI(model, { c, a, _ -> c.generateIsland(request, a) }) { addIsland(model, it) }
    }

    /** A reported question is removed; the answers after it move up with their questions. */
    fun removeQuestion(model: AppModel, index: Int) {
        if (index !in questions.indices) return
        if (model.preview.playing.value == "question/$index") model.preview.stop()
        val kept = questions.indices.filter { it != index }.mapNotNull { i -> answers[i]?.let { a -> i to a } }
        questions.removeAt(index)
        answers.clear()
        kept.forEach { (i, a) -> answers[if (i > index) i - 1 else i] = a }
    }

    /** A reported generated island is removed with its sentences, as the island screen's delete does. */
    fun removeIsland(model: AppModel, islandId: String) {
        if (lastIslandId == islandId) lastIslandId = null
        model.update { s -> AiIslands.removeIsland(s, islandId) }
    }

    /** Native: the learner's own list, translated line for line into one island. */
    fun translateOwnList(model: AppModel) {
        val lines = AiPrompts.listLines(ownList)
        try { AiPrompts.checkList(lines) } catch (e: AiFailure) { error = e.message; return }
        withAI(model, { c, a, level -> c.translateList(lines, topicLevel ?: level, a) }) { addIsland(model, it); ownList = "" }
    }

    /** Native: questions a Japanese speaker might ask about [questionTopic]. */
    fun askQuestions(model: AppModel) {
        val topic = questionTopic.trim()
        if (topic.isEmpty()) { error = "Describe a topic first."; return }
        withAI(model, { c, a, level -> c.questions(topic, topicLevel ?: level, a) }) { qs ->
            questions.clear(); questions.addAll(qs); answers.clear()
        }
    }

    /** Native: the answered questions become a question-and-answer island. */
    fun buildAnswers(model: AppModel) {
        val lines = AiPrompts.qaLines(questions.mapIndexed { i, q -> q.english to (answers[i] ?: "") })
        if (lines.isEmpty()) { error = "Answer at least one question in English first."; return }
        try { AiPrompts.checkList(lines) } catch (e: AiFailure) { error = e.message; return }
        withAI(model, { c, a, level -> c.translateList(lines, topicLevel ?: level, a) }) { island ->
            addIsland(model, island)
            questions.clear(); answers.clear(); questionTopic = ""
        }
    }

    /** app.js 656 `addGenerated`. */
    private fun addIsland(model: AppModel, island: GeneratedIsland) {
        val seed = AiIslands.idSeed(System.currentTimeMillis())
        val now: UserState = model.learner.value
        val added = try { AiIslands.addGenerated(now, island, seed) } catch (e: AiFailure) { error = e.message; return }
        model.update { s -> runCatching { AiIslands.addGenerated(s, island, seed).state }.getOrDefault(s) }
        lastIslandId = added.islandId
        topic = ""
        transcript = ""
        model.toast(AiIslands.readyMessage(added.count))
    }
}
