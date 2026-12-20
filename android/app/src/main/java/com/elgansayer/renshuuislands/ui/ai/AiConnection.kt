package com.elgansayer.renshuuislands.ui.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elgansayer.renshuuislands.ai.AiPrefs
import com.elgansayer.renshuuislands.ai.AiPrefsState
import com.elgansayer.renshuuislands.core.ai.AiTerms
import com.elgansayer.renshuuislands.core.ai.ConsentRecord
import com.elgansayer.renshuuislands.core.ai.ConsentTerms
import com.elgansayer.renshuuislands.ui.AppModel
import com.elgansayer.renshuuislands.ui.Heading
import com.elgansayer.renshuuislands.ui.PrimaryButton
import com.elgansayer.renshuuislands.ui.QuietButton
import com.elgansayer.renshuuislands.ui.Tag
import com.elgansayer.renshuuislands.ui.theme.Ri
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
 * The optional Gemini helper: what is sent, where, cost and privacy, the consent switch and the
 * learner's own key. Collapsed to one line once it is ready.
 */
@Composable
internal fun GeminiConnection(model: AppModel, c: AiConnectionState) {
    var open by rememberSaveable { mutableStateOf(false) }
    AiPanel {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            Heading(AiTerms.gemini.title)
            Tag(if (c.ready) "On · your key" else "Off", accent = c.ready)
        }
        if (c.ready && !open) {
            Muted("Uses Google's Gemini with your own key. Only the text you send with a button leaves this phone.")
            QuietButton("Manage the AI helper", { open = true })
        } else {
            if (!c.ready) Muted("Optional. It stays off until you agree below and add your own Gemini key; until then nothing is sent.")
            ConsentBlock(c.prefs, AiTerms.gemini, c.state.record(AiTerms.gemini))
            KeyEditor(model, c.keySaved, c.refreshKey)
            if (c.ready) QuietButton("Hide details", { open = false })
        }
    }
}

/** Consent for the phone's online speech recogniser, shown only when no on-device recogniser can be used. */
@Composable
internal fun OnlineSpeechConsent(c: AiConnectionState) {
    AiPanel {
        Heading(AiTerms.onlineSpeech.title)
        Muted("This phone has no on-device Japanese speech recognition, so the microphone would use an online service. It stays off until you agree.")
        ConsentBlock(c.prefs, AiTerms.onlineSpeech, c.state.record(AiTerms.onlineSpeech))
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
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(terms.agreement, Modifier.weight(1f), color = t.text, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.width(12.dp))
        Switch(checked = consented, onCheckedChange = null)
    }
    record?.let { r ->
        val date = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(r.atMs))
        terms.status(r, date)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = if (r.granted && !consented) t.gold else t.muted) }
    }
}

@Composable
private fun KeyEditor(model: AppModel, saved: Boolean, onChanged: () -> Unit) {
    val t = Ri.c
    val scope = rememberCoroutineScope()
    if (saved) {
        Text("Gemini key saved. The Gemini voice in Voice providers uses the same key.", color = t.accent, style = MaterialTheme.typography.titleSmall)
        QuietButton("Delete key", {
            scope.launch {
                withContext(Dispatchers.IO) { model.graph.secrets.put(AiPrefs.GEMINI_KEY, null) }
                onChanged()
                model.toast("Gemini key deleted.")
            }
        }, color = t.red)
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
