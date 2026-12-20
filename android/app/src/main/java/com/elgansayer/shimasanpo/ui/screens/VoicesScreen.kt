package com.elgansayer.shimasanpo.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elgansayer.shimasanpo.core.walk.Lang
import com.elgansayer.shimasanpo.playback.Cmd
import com.elgansayer.shimasanpo.tts.VoiceRules
import com.elgansayer.shimasanpo.ui.AppModel
import com.elgansayer.shimasanpo.ui.Heading
import com.elgansayer.shimasanpo.ui.Kicker
import com.elgansayer.shimasanpo.ui.PreviewPlayer
import com.elgansayer.shimasanpo.ui.PrimaryButton
import com.elgansayer.shimasanpo.ui.QuietButton
import com.elgansayer.shimasanpo.ui.RiCard
import com.elgansayer.shimasanpo.ui.SecondaryButton
import com.elgansayer.shimasanpo.ui.theme.Ri
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import com.elgansayer.shimasanpo.ui.theme.Space

/** What the device offers for one language. */
data class VoiceStatus(val engine: String, val engineLabel: String, val voices: List<Voice>, val chosen: Voice?)

/** Lists offline voices per language on the default (or chosen) engine. */
suspend fun checkVoices(context: Context, engine: String): Pair<VoiceStatus?, String?> {
    val done = CompletableDeferred<Int>()
    val tts = if (engine.isNotEmpty()) TextToSpeech(context, { done.complete(it) }, engine) else TextToSpeech(context) { done.complete(it) }
    try {
        val status = withTimeoutOrNull(12_000) { done.await() }
        if (status != TextToSpeech.SUCCESS) return null to "No text-to-speech engine answered. Install Speech Services by Google or another engine, then tap Check again."
        val voices = runCatching { tts.voices?.toList() }.getOrNull().orEmpty()
        val name = tts.defaultEngine ?: engine
        val label = tts.engines.firstOrNull { it.name == name }?.label ?: name
        return VoiceStatus(name, label, voices, null) to null
    } finally {
        tts.shutdown()
    }
}

@Composable
fun VoicesScreen(model: AppModel, onboarding: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    val native by model.native.collectAsStateWithLifecycle()
    val t = Ri.c
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf<VoiceStatus?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(true) }
    var tick by remember { mutableIntStateOf(0) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    // Re-check when the learner comes back from installing a voice.
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) tick++ }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }
    LaunchedEffect(tick, native.jaEngine) {
        checking = true
        val (st, err) = checkVoices(context, native.jaEngine)
        status = st; error = err; checking = false
        model.graph.renderer.reset()
    }
    val ja = status?.let { VoiceRules.choose(it.voices, Lang.JA, native.jaVoice) }
    val en = status?.let { VoiceRules.choose(it.voices, Lang.EN, native.enVoice) }
    val bothReady = ja != null && en != null

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Space.gutter), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = 720.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (!onboarding) IconButton(onBack, Modifier.semantics { contentDescription = "Back" }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
            Kicker(if (onboarding) "Welcome to Shima Sanpo" else "Voices")
            Heading(if (onboarding) "Check your voices" else "Offline voices", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Lessons are spoken on this phone with offline voices: a Japanese voice for Japanese and a UK English voice for meanings. Nothing is sent anywhere and no account is needed.",
                color = t.textSecondary,
            )
            if (checking) Text("Checking voices…", color = t.textSecondary)
            error?.let { Text(it, color = t.danger) }
            status?.let { st ->
                Text("Speech engine: ${st.engineLabel}", color = t.textSecondary, style = MaterialTheme.typography.bodySmall)
                LanguageCard(model, "Japanese (ja-JP)", Lang.JA, st, ja)
                LanguageCard(model, "English (en-GB)", Lang.EN, st, en)
            }
            RiCard {
                Text("Hear a bilingual sample", style = MaterialTheme.typography.titleSmall, color = t.textPrimary)
                Text("おはようございます。 · Good morning.", color = t.textSecondary)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton("Play sample", {
                        model.preview.play("sample", listOf(PreviewPlayer.Part("おはようございます。", Lang.JA, null, 700), PreviewPlayer.Part("Good morning.", Lang.EN, null)))
                    }, icon = Icons.AutoMirrored.Filled.VolumeUp, enabled = bothReady)
                    SecondaryButton("Check again", { tick++ })
                }
            }
            if (!bothReady && !checking) {
                RiCard(highlighted = true) {
                    Text("How to install a voice", style = MaterialTheme.typography.titleSmall, color = t.textPrimary)
                    Text(
                        "1. Tap Install voice data. 2. In your speech engine, download Japanese and English (United Kingdom). 3. Come back here; the check runs again by itself. Your place in the course is kept.",
                        color = t.textSecondary,
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrimaryButton("Install voice data", { open(context, Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)) })
                        SecondaryButton("Text-to-speech settings", { open(context, Intent("com.android.settings.TTS_SETTINGS")) })
                    }
                }
            }
            if (onboarding) {
                PrimaryButton(if (bothReady) "Start learning" else "Continue without both voices", {
                    scope.launch { model.graph.prefs.update { it.copy(onboardingDone = true) } }
                }, Modifier.fillMaxWidth())
                if (!bothReady) Text("You can study and read straight away. The player will explain what is missing and let you retry without losing your place.", style = MaterialTheme.typography.bodySmall, color = t.textSecondary)
            } else {
                SecondaryButton("Retry playback with these voices", { model.player.send(Cmd.RETRY) })
            }
        }
    }
}

@Composable
private fun LanguageCard(model: AppModel, title: String, lang: Lang, st: VoiceStatus, chosen: Voice?) {
    val t = Ri.c
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }
    val options = st.voices.filter { VoiceRules.matches(it, lang) && VoiceRules.isLocal(it) }.sortedBy { it.name }
    RiCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(if (chosen != null) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline, null, tint = if (chosen != null) t.primary else t.danger)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = t.textPrimary)
                Text(
                    chosen?.let { "Offline voice ready · ${it.name}" } ?: "No offline voice installed",
                    style = MaterialTheme.typography.bodySmall, color = if (chosen != null) t.textSecondary else t.danger,
                )
                // The course is written for British English; another English accent still works, so say so plainly.
                if (lang == Lang.EN && chosen != null && chosen.locale.country != "GB") Text(
                    "No British English voice installed, so ${chosen.locale.displayName} is used. Install English (United Kingdom) voice data for en-GB.",
                    style = MaterialTheme.typography.bodySmall, color = t.textSecondary,
                )
            }
        }
        if (options.size > 1) {
            Column {
                QuietButton("Choose a different voice", { menu = true })
                DropdownMenu(menu, { menu = false }) {
                    options.forEach { v ->
                        DropdownMenuItem({ Text(v.name + " · " + v.locale.displayName) }, {
                            menu = false
                            scope.launch {
                                model.graph.prefs.update { if (lang == Lang.JA) it.copy(jaVoice = v.name, jaEngine = st.engine) else it.copy(enVoice = v.name, enEngine = st.engine) }
                                model.graph.renderer.reset()
                            }
                        })
                    }
                }
            }
        }
        if (chosen != null) QuietButton("Hear this voice", {
            model.preview.play("voice-${lang.tag}", listOf(PreviewPlayer.Part(if (lang == Lang.JA) "これは日本語の声です。" else "This is the English voice.", lang, null)))
        }, icon = Icons.AutoMirrored.Filled.VolumeUp)
    }
}

private fun open(context: Context, intent: Intent) {
    try { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: ActivityNotFoundException) {
        runCatching { context.startActivity(Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}
