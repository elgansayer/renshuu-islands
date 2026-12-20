package com.elgansayer.shimasanpo.tts.providers

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elgansayer.shimasanpo.core.backup.UserState
import com.elgansayer.shimasanpo.core.backup.WebNormaliser
import com.elgansayer.shimasanpo.core.playback.SpeechFailure
import com.elgansayer.shimasanpo.core.providers.LocalEndpoint
import com.elgansayer.shimasanpo.core.providers.LocalSpeaker
import com.elgansayer.shimasanpo.core.providers.ProviderId
import com.elgansayer.shimasanpo.core.providers.ProviderSettings
import com.elgansayer.shimasanpo.core.providers.SpeechProviders
import com.elgansayer.shimasanpo.core.walk.Lang
import com.elgansayer.shimasanpo.ui.AppModel
import com.elgansayer.shimasanpo.ui.Choices
import com.elgansayer.shimasanpo.ui.Heading
import com.elgansayer.shimasanpo.ui.Kicker
import com.elgansayer.shimasanpo.ui.PreviewPlayer
import com.elgansayer.shimasanpo.ui.PrimaryButton
import com.elgansayer.shimasanpo.ui.QuietButton
import com.elgansayer.shimasanpo.ui.SecondaryButton
import com.elgansayer.shimasanpo.ui.Tag
import com.elgansayer.shimasanpo.ui.theme.Ri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.text.DateFormat
import java.util.Date
import com.elgansayer.shimasanpo.ui.theme.Space

private const val SAMPLE_JA = "こんにちは。きょうも いっしょに れんしゅう しましょう。"
private const val SAMPLE_EN = "Hello. Let's practise together today."
private val GEMINI_VOICES = listOf("Kore", "Zephyr", "Puck", "Charon", "Fenrir", "Aoede", "Leda", "Orus")
private val OPENAI_VOICES = listOf("coral", "nova", "alloy", "ash", "sage", "shimmer")
private val AZURE_JA_VOICES = listOf("ja-JP-NanamiNeural" to "Nanami", "ja-JP-KeitaNeural" to "Keita")
private val MODEL_NAME = Regex("^[A-Za-z0-9][A-Za-z0-9._:-]{0,99}$")
private val AZURE_REGION = Regex("^[a-z0-9-]+$")
private val AZURE_EN_VOICE = Regex("^en-[A-Za-z]{2}-[A-Za-z0-9:-]+$")
private val DIGITS = Regex("^\\d+$")

/**
 * Optional connected voices: for each provider, what is sent and where, cost and privacy notes,
 * consent, key entry, voice settings and a test. Nothing is sent before consent.
 */
@Composable
fun ProvidersScreen(model: AppModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { ProviderPrefs(context) }
    val providers = remember { SpeechProviders() }
    val state by prefs.state.collectAsStateWithLifecycle(initialValue = null)
    val learner by model.learner.collectAsStateWithLifecycle()
    val playing by model.preview.playing.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var keysChanged by remember { mutableIntStateOf(0) }
    val savedKeys by produceState(emptySet<ProviderId>(), keysChanged) {
        value = withContext(Dispatchers.IO) {
            ProviderId.entries.filter { p -> p.keyName?.let { model.graph.secrets.has(it) } == true }.toSet()
        }
    }
    val t = Ri.c

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Space.gutter), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = 720.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            IconButton(onBack, Modifier.semantics { contentDescription = "Back" }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
            Kicker("Voice providers")
            Heading("Connected voices", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Lessons use the voice on this phone unless you choose another. Choose a voice below and its setup opens: " +
                    "agree to its terms, add your key if it needs one, and it is used from then on. It receives only the text of the lines you play. " +
                    "Your voice choice is saved with your progress; keys and agreements stay on this phone.",
                color = t.textSecondary,
            )
            val s = state ?: return@Column
            val selected = ProviderId.fromWeb(learner.settingString("provider"))
            // The provider whose setup is open, and one the learner chose before it was ready.
            var shownWeb by rememberSaveable { mutableStateOf(selected?.web) }
            var pendingWeb by rememberSaveable { mutableStateOf<String?>(null) }
            val shown = shownWeb?.let { ProviderId.fromWeb(it) }
            val pending = pendingWeb?.let { ProviderId.fromWeb(it) }
            val ready = { p: ProviderId -> s.consented(p) && (!p.needsKey || p in savedKeys) }

            // Finishing the setup of a chosen voice switches lessons to it.
            val pendingReady = pending != null && ready(pending)
            LaunchedEffect(pendingReady) {
                if (pending != null && pendingReady) {
                    pendingWeb = null
                    if (saveWebSetting(model, "provider", pending.web) == null) model.toast("Lessons now use ${pending.label}.")
                }
            }

            LessonVoicePanel(selected, pending, savedKeys, s) { p ->
                shownWeb = p?.web
                pendingWeb = null
                when {
                    p == null -> saveWebSetting(model, "provider", "browser")
                    ready(p) -> saveWebSetting(model, "provider", p.web)
                    else -> { pendingWeb = p.web }
                }
            }

            shown?.let { p ->
                val info = ProviderCatalog.of(p)
                ProviderPanel(
                    model = model, info = info, prefs = prefs, state = s, learner = learner, selected = selected,
                    keySaved = p in savedKeys, playing = playing, providers = providers, scope = scope,
                    onKeysChanged = { keysChanged++ },
                )
            }
        }
    }
}

/** The voice choice. Every option can be chosen; [onChoose] gets null for the device voice. */
@Composable
private fun LessonVoicePanel(
    selected: ProviderId?,
    pending: ProviderId?,
    savedKeys: Set<ProviderId>,
    s: ProviderPrefsState,
    onChoose: (ProviderId?) -> Unit,
) {
    val t = Ri.c
    Panel {
        Heading("Voice for lessons", style = MaterialTheme.typography.titleMedium)
        Column(Modifier.selectableGroup()) {
            VoiceOption("Device voice", "Works offline on this phone. No key, no cost, nothing is sent.", selected == null && pending == null, true) {
                onChoose(null)
            }
            ProviderCatalog.all.forEach { info ->
                val p = info.id
                val consented = s.consented(p)
                val keyOk = !p.needsKey || p in savedKeys
                val note = when {
                    consented && keyOk && p.cloud -> "Ready. Sends line text to ${info.title}."
                    consented && keyOk -> "Ready. Uses the server on this phone; English uses the device voice."
                    p.needsKey -> "Choose to set up: agree to its terms and add your ${info.title} key."
                    else -> "Choose to set up: agree to its terms and connect to its server."
                }
                VoiceOption(info.title, note, selected == p || pending == p, true) { onChoose(p) }
            }
        }
        if (pending != null && pending != selected) {
            Text(
                "Finish setting up ${pending.label} below. Lessons keep using ${selected?.label ?: "the device voice"} until it is ready.",
                color = t.warning, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        if (selected != null) {
            val warning = when {
                !s.consented(selected) -> "${selected.label} is chosen, but you have not agreed to send it text, so lessons use the device voice."
                selected.needsKey && selected !in savedKeys -> "${selected.label} has no key, so its lines will stop with an error. Add a key below or choose the device voice."
                else -> null
            }
            warning?.let { Text(it, color = t.warning, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
            Text(
                "If ${selected.label} cannot speak a line, playback stops and says why. It never switches to another service on its own.",
                style = MaterialTheme.typography.bodySmall, color = t.textSecondary,
            )
        }
    }
}

@Composable
private fun ProviderPanel(
    model: AppModel,
    info: ProviderInfo,
    prefs: ProviderPrefs,
    state: ProviderPrefsState,
    learner: UserState,
    selected: ProviderId?,
    keySaved: Boolean,
    playing: String?,
    providers: SpeechProviders,
    scope: CoroutineScope,
    onKeysChanged: () -> Unit,
) {
    val t = Ri.c
    val p = info.id
    val consent = state.consents[p]
    val consented = state.consented(p)
    Panel {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            Heading(info.title)
            Tag(if (p.cloud) "Cloud" else "On this phone", accent = selected == p)
        }
        Note("What is sent", info.sends)
        Note("Where it goes", info.where)
        Note("Cost", info.cost)
        Note("Privacy", info.privacy)

        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .toggleable(value = consented, role = Role.Switch) { on -> scope.launch { prefs.setConsent(p, on, info.consentVersion) } }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(info.consentText, Modifier.weight(1f), color = t.textPrimary, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.width(12.dp))
            Switch(checked = consented, onCheckedChange = null)
        }
        consent?.let { c ->
            val date = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(c.changedAtMs))
            val line = when {
                c.granted && c.textVersion != info.consentVersion -> "These terms changed after you agreed on $date. Please read them and agree again."
                c.granted -> "You agreed on $date."
                else -> "You withdrew your agreement on $date."
            }
            Text(line, style = MaterialTheme.typography.bodySmall, color = if (c.granted && !consented) t.warning else t.textSecondary)
        }

        if (p.needsKey) KeyEditor(model, info, keySaved, scope, onKeysChanged)

        when (p) {
            ProviderId.GEMINI -> {
                VoiceChoice("Voice", GEMINI_VOICES.map { it to it }, learner.settingString("geminiVoice").ifEmpty { "Kore" }) { saveWebSetting(model, "geminiVoice", it) }
                SettingField("Speech model", state.geminiModel.ifEmpty { ProviderSettings.DEFAULT_GEMINI_MODEL }, "Leave as ${ProviderSettings.DEFAULT_GEMINI_MODEL} unless you know you need another model.") { v ->
                    if (!MODEL_NAME.matches(v)) "Enter a model name, such as ${ProviderSettings.DEFAULT_GEMINI_MODEL}."
                    else { scope.launch { prefs.setGeminiModel(if (v == ProviderSettings.DEFAULT_GEMINI_MODEL) "" else v) }; null }
                }
            }
            ProviderId.OPENAI -> {
                VoiceChoice("Voice", OPENAI_VOICES.map { it to it }, learner.settingString("openaiVoice").ifEmpty { "nova" }) { saveWebSetting(model, "openaiVoice", it) }
                SettingField("Speech model", learner.settingString("openaiModel").ifEmpty { ProviderSettings.DEFAULT_OPENAI_MODEL }, "For example ${ProviderSettings.DEFAULT_OPENAI_MODEL} or tts-1.") { v ->
                    if (!MODEL_NAME.matches(v)) "Enter a model name, such as ${ProviderSettings.DEFAULT_OPENAI_MODEL}." else saveWebSetting(model, "openaiModel", v)
                }
            }
            ProviderId.AZURE -> {
                SettingField("Azure region", learner.settingString("azureRegion").ifEmpty { "japaneast" }, "The region of your Speech resource, such as japaneast or uksouth.") { v ->
                    if (!AZURE_REGION.matches(v)) "Enter a valid Azure region, such as japaneast." else saveWebSetting(model, "azureRegion", v)
                }
                VoiceChoice("Japanese voice", AZURE_JA_VOICES, learner.settingString("azureVoice").ifEmpty { "ja-JP-NanamiNeural" }) { saveWebSetting(model, "azureVoice", it) }
                SettingField("English voice", state.azureEnglishVoice.ifEmpty { "en-GB-SoniaNeural" }, "Used only for English lines.") { v ->
                    if (!AZURE_EN_VOICE.matches(v)) "Enter an English Azure voice, such as en-GB-SoniaNeural."
                    else { scope.launch { prefs.setAzureEnglishVoice(if (v == "en-GB-SoniaNeural") "" else v) }; null }
                }
            }
            ProviderId.ELEVEN -> {
                SettingField("Voice ID", learner.settingString("elevenVoiceId"), "From your ElevenLabs voice library. Japanese uses Multilingual v2; English uses Flash v2.5.") { v ->
                    if (v.isEmpty()) "Enter a voice ID." else saveWebSetting(model, "elevenVoiceId", v)
                }
            }
            ProviderId.VOICEVOX, ProviderId.AIVIS -> LocalServerFields(model, p, consented, learner, providers, scope)
        }

        TestRow(model, info, selected, consented, keySaved, playing)
    }
}

@Composable
private fun KeyEditor(model: AppModel, info: ProviderInfo, saved: Boolean, scope: CoroutineScope, onChanged: () -> Unit) {
    val t = Ri.c
    val name = info.id.keyName ?: return
    if (saved) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            Text("Key saved", color = t.primary, style = MaterialTheme.typography.titleSmall)
            QuietButton("Delete key", {
                scope.launch {
                    withContext(Dispatchers.IO) { model.graph.secrets.put(name, null) }
                    onChanged()
                    model.toast("${info.title} key deleted.")
                }
            }, color = t.danger)
        }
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
                    withContext(Dispatchers.IO) { model.graph.secrets.put(name, value) }
                    onChanged()
                    model.toast("${info.title} key saved.")
                }
            }
        }
        OutlinedTextField(
            entry, { entry = it }, Modifier.fillMaxWidth(),
            label = { Text(info.keyLabel ?: "API key") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { save() }),
            supportingText = { Text("Stored encrypted on this phone. It is not shown again.") },
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            PrimaryButton("Save key", { save() }, enabled = entry.isNotBlank())
            info.keyUrl?.let { url ->
                val uri = LocalUriHandler.current
                QuietButton("Get a ${info.title} key", { runCatching { uri.openUri(url) } })
            }
        }
    }
}

@Composable
private fun LocalServerFields(model: AppModel, p: ProviderId, consented: Boolean, learner: UserState, providers: SpeechProviders, scope: CoroutineScope) {
    val t = Ri.c
    val urlKey = p.web + "Url"
    val speakerKey = p.web + "Speaker"
    val defaultUrl = if (p == ProviderId.AIVIS) ProviderSettings.DEFAULT_AIVIS_URL else ProviderSettings.DEFAULT_VOICEVOX_URL
    val url = learner.settingString(urlKey).ifEmpty { defaultUrl }
    var speakers by remember { mutableStateOf<List<LocalSpeaker>>(emptyList()) }
    var message by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }

    SettingField("Server address", url, "Must be on this phone, for example $defaultUrl.", KeyboardType.Uri) { v ->
        if (LocalEndpoint.normalise(v) == null) "Enter an address on this phone, such as $defaultUrl." else saveWebSetting(model, urlKey, v)
    }
    SettingField(
        "Speaker ID", learner.settingString(speakerKey),
        if (p == ProviderId.AIVIS) "Leave empty to use the server's first speaker." else "A number. Load the speakers to choose one.",
        KeyboardType.Number,
    ) { v ->
        if (v.isNotEmpty() && !DIGITS.matches(v)) "Enter a number." else saveWebSetting(model, speakerKey, v)
    }
    SecondaryButton(if (loading) "Loading speakers…" else "Load speakers", {
        loading = true
        message = null
        scope.launch {
            try {
                speakers = withContext(Dispatchers.IO) { providers.localSpeakers(p, url) }
                if (speakers.isEmpty()) message = "The server has no voices installed."
            } catch (e: SpeechFailure) {
                message = e.message
            } finally {
                loading = false
            }
        }
    }, enabled = consented && !loading)
    if (!consented) Text("Agree above before the app contacts the server.", style = MaterialTheme.typography.bodySmall, color = t.textSecondary)
    message?.let { Text(it, color = t.warning, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
    if (speakers.isNotEmpty()) {
        // Speaker names can contain kanji, so they are listed by number and ID, as on the web.
        VoiceChoice("Speaker", speakers.mapIndexed { i, s -> s.id to "Speaker ${i + 1} · ID ${s.id}" }, learner.settingString(speakerKey)) {
            saveWebSetting(model, speakerKey, it)
        }
    }
}

@Composable
private fun TestRow(model: AppModel, info: ProviderInfo, selected: ProviderId?, consented: Boolean, keySaved: Boolean, playing: String?) {
    val t = Ri.c
    val p = info.id
    val ready = consented && (!p.needsKey || keySaved)
    val isSelected = selected == p
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SecondaryButton(if (isSelected) "Used for lessons" else "Use for lessons", { saveWebSetting(model, "provider", p.web) }, enabled = ready || isSelected, selected = isSelected)
        TestButton(model, "providers/${p.web}/ja", "Test Japanese voice", SAMPLE_JA, Lang.JA, ready && isSelected, playing)
        if (p.speaksEnglish) TestButton(model, "providers/${p.web}/en", "Test English voice", SAMPLE_EN, Lang.EN, ready && isSelected, playing)
    }
    if (ready && !isSelected) Text("Choose “Use for lessons” to test this voice.", style = MaterialTheme.typography.bodySmall, color = t.textSecondary)
}

@Composable
private fun TestButton(model: AppModel, key: String, label: String, text: String, lang: Lang, enabled: Boolean, playing: String?) {
    val on = playing == key
    SecondaryButton(
        if (on) "Stop" else label,
        { if (on) model.preview.stop() else model.preview.play(key, listOf(PreviewPlayer.Part(text, lang, null))) },
        icon = if (on) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
        enabled = enabled || on,
    )
}

@Composable
private fun <T> VoiceChoice(label: String, options: List<Pair<T, String>>, current: T, onSelect: (T) -> Unit) {
    // Keep a custom value from a backup visible even if it is not one of the suggestions.
    val all = if (options.any { it.first == current } || current == "") options else options + (current to current.toString())
    Text(label, style = MaterialTheme.typography.titleSmall, color = Ri.c.textPrimary)
    Choices(all, current, onSelect)
}

/** A labelled single-line field that saves on Done or when focus leaves; [commit] returns an error or null. */
@Composable
private fun SettingField(label: String, saved: String, hint: String?, keyboard: KeyboardType = KeyboardType.Text, commit: (String) -> String?) {
    var text by remember(saved) { mutableStateOf(saved) }
    var error by remember(saved) { mutableStateOf<String?>(null) }
    var focused by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    fun save() {
        val v = text.trim()
        error = if (v == saved) null else commit(v)
    }
    OutlinedTextField(
        text, { text = it; error = null },
        Modifier.fillMaxWidth().onFocusChanged { f -> if (focused && !f.isFocused) save(); focused = f.isFocused },
        label = { Text(label) },
        singleLine = true,
        isError = error != null,
        supportingText = (error ?: hint)?.let { msg -> { Text(msg) } },
        keyboardOptions = KeyboardOptions(keyboardType = keyboard, autoCorrectEnabled = false, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { save(); focus.clearFocus() }),
    )
}

@Composable
private fun VoiceOption(title: String, note: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val t = Ri.c
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = if (enabled) t.textPrimary else t.textSecondary)
            Text(note, style = MaterialTheme.typography.bodySmall, color = t.textSecondary)
        }
    }
}

@Composable
private fun Note(label: String, body: String) {
    Column {
        Text(label, style = MaterialTheme.typography.titleSmall, color = Ri.c.textPrimary)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = Ri.c.textSecondary)
    }
}

/** A non-clickable card, so headings and controls inside keep their own accessibility nodes. */
@Composable
private fun Panel(content: @Composable ColumnScope.() -> Unit) {
    val t = Ri.c
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = t.surface1, border = BorderStroke(1.dp, t.borderSubtle)) {
        Column(Modifier.padding(Space.card), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

/**
 * Saves one web setting after the same check the backup importer applies, so the value
 * round-trips through web backups. Returns an error message, or null when saved.
 */
private fun saveWebSetting(model: AppModel, key: String, value: String): String? {
    val probe = WebNormaliser.normaliseSettings(JsonObject(mapOf(key to JsonPrimitive(value))))[key] as? JsonPrimitive
        ?: return "This value cannot be saved."
    val ok = if (key.endsWith("Url")) LocalEndpoint.normalise(value) != null else probe.content == value
    if (!ok) return "Use up to 200 characters, without kanji, angle brackets or line breaks."
    model.update { s -> s.copy(settings = JsonObject(s.settings + (key to probe))) }
    return null
}
