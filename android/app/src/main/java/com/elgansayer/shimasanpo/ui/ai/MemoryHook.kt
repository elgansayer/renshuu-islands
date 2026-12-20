package com.elgansayer.shimasanpo.ui.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elgansayer.shimasanpo.core.ai.AiReport
import com.elgansayer.shimasanpo.ui.AppModel
import com.elgansayer.shimasanpo.ui.PrimaryButton
import com.elgansayer.shimasanpo.ui.SecondaryButton
import com.elgansayer.shimasanpo.ui.theme.Ri
import com.elgansayer.shimasanpo.ui.theme.Space

/**
 * A memory hook (`mnemonics`, keyed by kana) for one word: write your own, or ask the AI for a
 * sound association. Shared by the Lab and by word drills when a word keeps slipping.
 */
@Composable
internal fun MemoryHookEditor(model: AppModel, session: AiSession, kana: String, meaning: String) {
    val s by model.learner.collectAsStateWithLifecycle()
    val draft = session.noteDrafts[kana] ?: s.mnemonics[kana].orEmpty()
    OutlinedTextField(
        draft, { session.noteDrafts[kana] = it.take(2999) }, Modifier.fillMaxWidth(),
        label = { Text("Your memory hook") },
        placeholder = { Text("A familiar sound, a funny image…") },
        minLines = 2,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        SecondaryButton("Save hook", { session.saveNote(model, kana, draft) }, enabled = draft.isNotBlank())
        PrimaryButton(
            if (session.busy) "Thinking…" else "Ask the AI for a hook", { session.aiMnemonic(model, kana, meaning) },
            icon = Icons.Filled.AutoAwesome, enabled = !session.busy,
        )
        // Any saved hook can be reported: an AI hook stays reportable after edits and restarts.
        val saved = s.mnemonics[kana].orEmpty()
        if (saved.isNotBlank()) {
            ReportAiButton(model, AiReport.Feature.SOUND_HOOK, { "$kana ($meaning): $saved" }, "the memory hook for $kana", { session.clearHook(model, kana) })
        }
    }
    StatusLine(session.error, color = Ri.c.warning)
    Muted("The more vivid or absurd the picture, the better it sticks. Keep practising the word in its sentences afterwards. AI hooks need the Gemini helper in the Lab.")
}
