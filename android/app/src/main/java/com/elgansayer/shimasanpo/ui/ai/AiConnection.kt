package com.elgansayer.shimasanpo.ui.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elgansayer.shimasanpo.ai.AiPrefs
import com.elgansayer.shimasanpo.ai.AiPrefsState
import com.elgansayer.shimasanpo.core.ai.AiTerms
import com.elgansayer.shimasanpo.core.ai.ConsentRecord
import com.elgansayer.shimasanpo.core.ai.ConsentTerms
import com.elgansayer.shimasanpo.ui.AppModel
import com.elgansayer.shimasanpo.ui.ConfirmDialog
import com.elgansayer.shimasanpo.ui.DangerButton
import com.elgansayer.shimasanpo.ui.Heading
import com.elgansayer.shimasanpo.ui.PrimaryButton
import com.elgansayer.shimasanpo.ui.QuietButton
import com.elgansayer.shimasanpo.ui.Tag
import com.elgansayer.shimasanpo.ui.TonalButton
import com.elgansayer.shimasanpo.ui.theme.Ri
import com.elgansayer.shimasanpo.ui.theme.Space
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

/** The learner's AI connection: consent state and whether a Gemini key is saved. */
internal class AiConnectionState(val prefs: AiPrefs, val state: AiPrefsState, val keySaved: Boolean, val refreshKey: () -> Unit) {
    val ready: Boolean get() = state.accepts(AiTerms.gemini) && keySaved
}

@Composable
internal fun rememberAiConnection(model: AppModel): AiConnectionState {
    val context = LocalContext.current
    val prefs = remember { AiPrefs(context) }
    val state by prefs.state.collectAsStateWithLifecycle(initialValue = AiPrefsState())
    var keysChanged by remember { mutableIntStateOf(0) }
    val keySaved by produceState(false, keysChanged) {
        value = withContext(Dispatchers.IO) { model.graph.secrets.has(AiPrefs.GEMINI_KEY) }
    }
    return AiConnectionState(prefs, state, keySaved) { keysChanged++ }
}

/**
 * The optional Gemini helper. Until the learner opens it, it is one short card: its state and one
 * action. Opening it shows the full terms (what is sent, where, cost and privacy) above the consent
 * switch and the learner's own key, so every word of the terms is in view before they can agree.
 */
@Composable
internal fun GeminiConnection(model: AppModel, c: AiConnectionState) {
    SetupCard(
        title = AiTerms.gemini.title, on = c.ready, onTag = "On · your key",
        summary = "Optional. Nothing is sent until you agree and add your own key.",
        setUp = "Set up the AI helper", manage = "Manage the AI helper",
    ) {
        Muted(
            if (c.ready) "Uses Google's Gemini with your own key. Only the text you send with a button leaves this phone."
            else "Optional. It stays off until you agree below and add your own Gemini key; until then nothing is sent.",
        )
        ConsentBlock(c.prefs, AiTerms.gemini, c.state.record(AiTerms.gemini))
        KeyEditor(model, c.keySaved, c.refreshKey)
    }
}

/** Consent for the phone's online speech recogniser, shown only when no on-device recogniser can be used. */
@Composable
internal fun OnlineSpeechConsent(c: AiConnectionState) {
    val terms = AiTerms.onlineSpeech
    val why = "This phone has no on-device Japanese speech recognition, so the microphone would use an online service. It stays off until you agree."
    SetupCard(
        title = terms.title, on = c.state.accepts(terms), onTag = "On",
        summary = why, setUp = "Review and turn on", manage = "Manage online speech recognition",
    ) {
        Muted(why)
        ConsentBlock(c.prefs, terms, c.state.record(terms))
    }
}

/**
 * A consent card that stays short until the learner opens it: the title and an On/Off tag, then
 * either one line and the action that opens it (off) or a Manage action (on). [details] hold the
 * full terms and controls, and close again with Hide details.
 */
@Composable
private fun SetupCard(
    title: String,
    on: Boolean,
    onTag: String,
    summary: String,
    setUp: String,
    manage: String,
    details: @Composable ColumnScope.() -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    AiPanel {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            FlowRow(
                Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(Space.sm),
                verticalArrangement = Arrangement.spacedBy(Space.xs), itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Heading(title)
                Tag(if (on) onTag else "Off", accent = on)
            }
            if (on && !open) QuietButton("Manage", { open = true }, Modifier.semantics { contentDescription = manage })
        }
        when {
            open -> {
                details()
                QuietButton("Hide details", { open = false })
            }
            !on -> {
                Muted(summary)
                TonalButton(setUp, { open = true })
            }
        }
    }
}

@Composable
private fun ConsentBlock(prefs: AiPrefs, terms: ConsentTerms, record: ConsentRecord?) {
    val t = Ri.c
    val scope = rememberCoroutineScope()
    val consented = terms.accepts(record)
    AiNote("What is sent", terms.sends)
    AiNote("Where it goes", terms.where)
    AiNote("Cost", terms.cost)
    AiNote("Privacy", terms.privacy)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(value = consented, role = Role.Switch) { on -> scope.launch { prefs.setConsent(terms, on) } }
            .padding(vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(terms.agreement, Modifier.weight(1f), color = t.textPrimary, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.width(Space.md))
        Switch(checked = consented, onCheckedChange = null)
    }
    record?.let { r ->
        val date = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(r.atMs))
        terms.status(r, date)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = if (r.granted && !consented) t.warning else t.textSecondary) }
    }
}

@Composable
private fun KeyEditor(model: AppModel, saved: Boolean, onChanged: () -> Unit) {
    val t = Ri.c
    val scope = rememberCoroutineScope()
    if (saved) {
        var confirming by rememberSaveable { mutableStateOf(false) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.CheckCircle, null, Modifier.size(24.dp), tint = t.primary)
            Spacer(Modifier.width(Space.sm))
            Text("Gemini key saved. The Gemini voice in Voice providers uses the same key.", color = t.textPrimary, style = MaterialTheme.typography.titleSmall)
        }
        DangerButton("Delete key", { confirming = true })
        if (confirming) ConfirmDialog(
            title = "Delete your Gemini key?",
            body = "Your key is removed from this phone. The AI helper and the Gemini voice can't be used until you add a key again.",
            confirm = "Delete key",
            onConfirm = {
                scope.launch {
                    withContext(Dispatchers.IO) { model.graph.secrets.put(AiPrefs.GEMINI_KEY, null) }
                    onChanged()
                    model.toast("Gemini key deleted.")
                }
            },
            onDismiss = { confirming = false },
        )
    } else {
        // Plain remember (not rememberSaveable): a typed key never goes into saved instance state.
        var entry by remember { mutableStateOf("") }
        val focus = LocalFocusManager.current
        val save = {
            val value = entry.trim()
            if (value.isNotEmpty()) {
                entry = ""
                focus.clearFocus()
                scope.launch {
                    withContext(Dispatchers.IO) { model.graph.secrets.put(AiPrefs.GEMINI_KEY, value) }
                    onChanged()
                    model.toast("Gemini key saved.")
                }
            }
        }
        OutlinedTextField(
            entry, { entry = it }, Modifier.fillMaxWidth(),
            label = { Text("Gemini API key") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { save() }),
            supportingText = { Text("Stored encrypted on this phone and never shown again. The Gemini voice uses the same key.") },
        )
        PrimaryButton("Save key", { save() }, enabled = entry.isNotBlank())
    }
}
