package com.elgansayer.shimasanpo.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import com.elgansayer.shimasanpo.ui.theme.Radius
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elgansayer.shimasanpo.core.walk.ListenOrder
import com.elgansayer.shimasanpo.core.walk.WalkMode
import com.elgansayer.shimasanpo.core.walk.WalkScope
import com.elgansayer.shimasanpo.core.walk.WalkSettings
import com.elgansayer.shimasanpo.playback.Cmd
import com.elgansayer.shimasanpo.playback.PlayerView
import com.elgansayer.shimasanpo.ui.AppModel
import com.elgansayer.shimasanpo.ui.Choices
import com.elgansayer.shimasanpo.ui.Heading
import com.elgansayer.shimasanpo.ui.IslandArtwork
import com.elgansayer.shimasanpo.ui.EmptyState
import com.elgansayer.shimasanpo.ui.Page
import com.elgansayer.shimasanpo.ui.PrimaryButton
import com.elgansayer.shimasanpo.ui.RiCard
import com.elgansayer.shimasanpo.ui.SecondaryButton
import com.elgansayer.shimasanpo.ui.display
import com.elgansayer.shimasanpo.ui.islandColor
import com.elgansayer.shimasanpo.ui.line
import com.elgansayer.shimasanpo.ui.theme.Ri
import com.elgansayer.shimasanpo.ui.withSetting
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.booleanOrNull
import com.elgansayer.shimasanpo.ui.theme.Space

/** Guided routines as one choice; the web `walk` fields they map to. */
enum class Routine(val label: String) {
    GUIDED("Guided bilingual"), JA_EN("Japanese → English"), EN_JA("English → Japanese"),
    JA("Japanese only"), EN("English only"), REPEAT("Repeat"), SHADOW("Shadow"), RECALL("Recall");

    fun apply(w: WalkSettings): WalkSettings = when (this) {
        GUIDED -> w.copy(mode = WalkMode.LISTEN, bilingual = true, order = ListenOrder.GUIDED, englishOnly = false)
        JA_EN -> w.copy(mode = WalkMode.LISTEN, bilingual = true, order = ListenOrder.JA_EN, englishOnly = false)
        EN_JA -> w.copy(mode = WalkMode.LISTEN, bilingual = true, order = null, englishOnly = false)
        JA -> w.copy(mode = WalkMode.LISTEN, bilingual = false, englishOnly = false)
        EN -> w.copy(mode = WalkMode.LISTEN, englishOnly = true)
        REPEAT -> w.copy(mode = WalkMode.REPEAT)
        SHADOW -> w.copy(mode = WalkMode.SHADOW)
        RECALL -> w.copy(mode = WalkMode.RECALL)
    }

    companion object {
        fun of(w: WalkSettings): Routine = when (w.mode) {
            WalkMode.REPEAT -> REPEAT
            WalkMode.SHADOW -> SHADOW
            WalkMode.RECALL -> RECALL
            WalkMode.LISTEN -> when {
                w.englishOnly -> EN
                !w.bilingual -> JA
                w.order == ListenOrder.GUIDED -> GUIDED
                w.order == ListenOrder.JA_EN -> JA_EN
                else -> EN_JA
            }
        }
    }
}

private fun secs(ms: Int) = if (ms % 1000 == 0) "${ms / 1000} s" else "%.1f s".format(ms / 1000.0)

@Composable
fun PlayerScreen(model: AppModel, onBack: () -> Unit, openIsland: (String) -> Unit, openVoices: () -> Unit) {
    val v by model.player.view.collectAsStateWithLifecycle()
    val s by model.learner.collectAsStateWithLifecycle()
    val native by model.native.collectAsStateWithLifecycle()
    val ready by model.ready.collectAsStateWithLifecycle()
    val content = ready?.content
    val t = Ri.c
    val line = content?.line(s, v.lineId ?: s.walk.id)
    val kanaOnly = (s.course["kanji"] as? kotlinx.serialization.json.JsonPrimitive)?.booleanOrNull != true
    val romaji = s.settingBool("romaji")
    var showRoutine by rememberSaveable { mutableStateOf(false) }
    val playing = v.ready && line != null

    Page("Player", onBack = onBack, actions = {
        if (playing) IconButton({ model.player.stop() }) { Icon(Icons.Filled.Stop, contentDescription = "Stop", tint = t.textPrimary) }
    }) {
        if (!playing) {
            EmptyState(
                Icons.Filled.Headphones, "Nothing is playing",
                body = if (s.walk.id != null) "Continue from your bookmark, or open an island and press Play." else "Open an island and press Play to start a listening route.",
                action = if (s.walk.id != null) "Continue from my bookmark" else null,
                onAction = { s.walk.id?.let(model::playFrom) },
            )
            return@Page
        }
        // Now playing: the island, where the learner is in it, and a way into it.
        Row(
            Modifier.fillMaxWidth().clip(Radius.md).clickable(role = Role.Button, onClickLabel = "Open this island") { v.islandId?.let(openIsland) }
                .padding(vertical = Space.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IslandArtwork(islandColor(null, v.level), v.level, Modifier.size(80.dp))
            Column(Modifier.weight(1f).padding(start = Space.md)) {
                Heading(v.islandName, style = MaterialTheme.typography.headlineSmall)
                Text(
                    listOfNotNull(v.level.takeIf { it.isNotEmpty() }, v.islandNumber.takeIf { it > 0 }?.let { "Island $it" }, "Line ${v.lineInIsland} of ${v.islandLineCount}").joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium, color = t.textSecondary,
                )
                if (v.islandCount > 1) Text("Island ${v.islandIndex + 1} of ${v.islandCount} on this route", style = MaterialTheme.typography.bodyMedium, color = t.textSecondary)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = t.textSecondary)
        }

        if (v.error != null) {
            RiCard(highlighted = true) {
                Text("Audio stopped", style = MaterialTheme.typography.titleMedium, color = t.danger)
                Text(v.error ?: "", color = t.textPrimary, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                Text("Your place is saved.", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(Space.sm))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    PrimaryButton("Retry", { model.player.send(Cmd.RETRY) })
                    SecondaryButton("Choose a voice", openVoices)
                }
            }
        }

        if (v.done) {
            RiCard(highlighted = true) {
                Text("End of playlist", style = MaterialTheme.typography.titleMedium, color = t.primary)
                Text("You reached the end of this route. Nothing was marked as known just for listening.", color = t.textSecondary)
                Spacer(Modifier.height(Space.sm))
                PrimaryButton("Play again from the start", { model.player.send(Cmd.RESTART_ROUTE) })
            }
        }

        // The line, with the answer hidden while the learner is meant to recall it.
        RiCard {
            PhaseLine(v, native.announcePhases)
            Spacer(Modifier.height(Space.md))
            val reveal = v.revealJapanese
            Box(Modifier.fillMaxWidth().heightIn(min = 96.dp), contentAlignment = Alignment.Center) {
                if (reveal && !(v.englishOnly && v.mode == "listen")) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(line!!.display(kanaOnly), textAlign = TextAlign.Center, color = t.textPrimary, style = Ri.jp.hero)
                        if (!kanaOnly) Text(line.kana, color = t.reading, textAlign = TextAlign.Center, style = Ri.jp.inline)
                        if (romaji) Text(line.romaji, color = t.textSecondary, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                    }
                } else {
                    Text("Say it in Japanese…", color = t.textSecondary, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { contentDescription = "Japanese hidden until the answer" })
                }
            }
            Spacer(Modifier.height(Space.sm))
            Text(line!!.english, color = t.textSecondary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyLarge)
        }

        Transport(model, v)

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            SecondaryButton("Replay line", { model.player.send(Cmd.REPLAY) }, Modifier.weight(1f), icon = Icons.Filled.Replay)
            SecondaryButton("Skip pause", { model.player.send(Cmd.SKIP_GAP) }, Modifier.weight(1f), enabled = v.inGap)
        }

        SleepTimer(model, v)

        RiCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Routine", style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
                    Text(Routine.of(s.walk).label + " · " + scopeLabel(s.walk.scope), color = t.textSecondary, style = MaterialTheme.typography.bodyMedium)
                }
                SecondaryButton(if (showRoutine) "Done" else "Change", { showRoutine = !showRoutine })
            }
            if (showRoutine) {
                Spacer(Modifier.height(Space.md))
                RoutineEditor(model)
            }
        }
    }
}


private fun scopeLabel(s: WalkScope) = when (s) { WalkScope.ALL -> "All islands"; WalkScope.LEVEL -> "This level"; WalkScope.ISLAND -> "This island" }

@Composable
private fun PhaseLine(v: PlayerView, announce: Boolean) {
    val t = Ri.c
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(v.inGap, v.snapshotElapsedMs, v.playWhenReady) {
        while (v.inGap && v.playWhenReady) { now = SystemClock.elapsedRealtime(); delay(100) }
        now = SystemClock.elapsedRealtime()
    }
    val label = when {
        v.status == "PREPARING" -> "Preparing audio…"
        v.status == "WAITING_FOR_VOICE" -> "Waiting for the voice…"
        v.status == "PAUSED" || (!v.playWhenReady && v.status != "IDLE") -> if (v.pauseReason == "NOISY") "Paused · headphones disconnected" else if (v.pauseReason.startsWith("FOCUS")) "Paused · another app is using audio" else "Paused"
        v.inGap -> v.clipLabel ?: "Pause"
        v.clipPhase == "title" -> "Island"
        v.clipLang == "ja-JP" -> "Japanese"
        v.clipLang == "en-GB" -> "English"
        else -> "Ready"
    }
    Text(
        label, color = t.primary, style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.semantics { if (announce) liveRegion = LiveRegionMode.Polite },
    )
    if (v.inGap && v.gapMs > 0) {
        val remaining = v.gapRemainingMs(now)
        Spacer(Modifier.height(Space.sm))
        // Visual countdown only: TalkBack hears the label once, not every tick.
        Row(Modifier.clearAndSetSemantics { stateDescription = "${secs(v.gapMs.toInt())} pause" }, verticalAlignment = Alignment.CenterVertically) {
            LinearProgressIndicator(progress = { 1f - remaining.toFloat() / v.gapMs }, modifier = Modifier.weight(1f), color = t.primary, trackColor = t.borderSubtle)
            Text("  %.1f s".format(remaining / 1000.0), color = t.textSecondary, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun Transport(model: AppModel, v: PlayerView) {
    val t = Ri.c
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        IconButton({ model.player.send(Cmd.PREVIOUS_ISLAND) }, Modifier.size(56.dp).semantics { contentDescription = "Previous island" }) { Icon(Icons.Filled.FastRewind, null, tint = t.textPrimary) }
        IconButton({ model.player.previousLine() }, Modifier.size(56.dp).semantics { contentDescription = "Previous line" }) { Icon(Icons.Filled.SkipPrevious, null, tint = t.textPrimary) }
        FilledIconButton(
            { model.player.playPause() },
            Modifier.size(76.dp).semantics { contentDescription = if (v.playWhenReady) "Pause" else if (v.done) "Play again from the start" else "Play" },
            shape = CircleShape, colors = IconButtonDefaults.filledIconButtonColors(containerColor = t.primary, contentColor = t.onPrimary),
        ) { Icon(if (v.playWhenReady) Icons.Filled.Pause else Icons.Filled.PlayArrow, null, Modifier.size(40.dp)) }
        IconButton({ model.player.nextLine() }, Modifier.size(56.dp).semantics { contentDescription = "Next line" }, enabled = !v.done) { Icon(Icons.Filled.SkipNext, null, tint = t.textPrimary) }
        IconButton({ model.player.send(Cmd.NEXT_ISLAND) }, Modifier.size(56.dp).semantics { contentDescription = "Next island" }) { Icon(Icons.Filled.FastForward, null, tint = t.textPrimary) }
    }
}

@Composable
private fun SleepTimer(model: AppModel, v: PlayerView) {
    val t = Ri.c
    val active = v.sleepEndOfIsland || v.sleepDeadlineMs > 0
    val current = when {
        v.sleepEndOfIsland -> -1
        v.sleepDeadlineMs > 0 -> 1
        else -> 0
    }
    RiCard {
        Text("Sleep timer", style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
        Text(
            when {
                v.sleepEndOfIsland -> "Stops at the end of this island."
                v.sleepDeadlineMs > 0 -> "Stops after the line playing at " + java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(java.util.Date(v.sleepDeadlineMs)) + "."
                else -> "Off. Playback continues across islands until you stop it."
            },
            style = MaterialTheme.typography.bodySmall, color = t.textSecondary,
        )
        Spacer(Modifier.height(Space.sm))
        Choices(
            listOf(0 to "Off", 10 to "10 min", 20 to "20 min", 30 to "30 min", 60 to "60 min", -1 to "End of island"),
            if (active) (if (current == -1) -1 else 1000) else 0,
            { m -> model.player.sleep(if (m > 0) m else 0, m == -1) },
        )
    }
}

@Composable
fun RoutineEditor(model: AppModel) {
    val s by model.learner.collectAsStateWithLifecycle()
    val native by model.native.collectAsStateWithLifecycle()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val w = s.walk
    val routine = Routine.of(w)
    val t = Ri.c
    fun walk(f: (WalkSettings) -> WalkSettings) = model.update { it.copy(walk = f(it.walk)) }
    Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
        Text("How each line plays", style = MaterialTheme.typography.titleSmall, color = t.textPrimary)
        Choices(Routine.entries.map { it to it.label }, routine, { r -> walk { r.apply(it) } })
        Text(routineHelp(routine), style = MaterialTheme.typography.bodySmall, color = t.textSecondary)

        when (routine) {
            Routine.GUIDED -> {
                Label("Answer time")
                Choices(WalkSettings.ANSWER_CHOICES.map { it to secs(it) }, w.answer, { v -> walk { it.copy(answer = v) } })
                Label("Pause after each clip")
                Choices(WalkSettings.GAP_CHOICES.map { it to secs(it) }, w.gap, { v -> walk { it.copy(gap = v) } })
            }
            Routine.JA_EN, Routine.EN_JA, Routine.JA -> {
                Label("Japanese plays")
                Choices(listOf(1 to "Once", 2 to "Twice"), w.listenCount, { v -> walk { it.copy(listenCount = v) } })
                Label("Pause after each clip")
                Choices(WalkSettings.GAP_CHOICES.map { it to secs(it) }, w.gap, { v -> walk { it.copy(gap = v) } })
            }
            Routine.EN -> {
                Label("Pause after each line")
                Choices(WalkSettings.GAP_CHOICES.map { it to secs(it) }, w.gap, { v -> walk { it.copy(gap = v) } })
            }
            Routine.REPEAT -> {
                Label("Japanese plays")
                Choices((1..5).map { it to "$it" }, s.settingNumber("shadowReps").toInt(), { v -> model.update { it.withSetting("shadowReps", v) } })
                Label("Your turn after each play")
                Choices(listOf(0, 1000, 1500, 2000, 2500, 3000, 4000).map { it to secs(it) }, s.settingNumber("shadowGap").toInt(), { v -> model.update { it.withSetting("shadowGap", v) } })
                Toggle("English first", w.meaning) { on -> walk { it.copy(meaning = on) } }
            }
            Routine.SHADOW -> {
                Label("Japanese plays")
                Choices((2..5).map { it to "$it" }, maxOf(2, s.settingNumber("shadowReps").toInt()), { v -> model.update { it.withSetting("shadowReps", v) } })
                Label("Pause between plays")
                Choices(WalkSettings.GAP_CHOICES.map { it to secs(it) }, w.gap, { v -> walk { it.copy(gap = v) } })
                Toggle("English first", w.meaning) { on -> walk { it.copy(meaning = on) } }
            }
            Routine.RECALL -> {
                Label("Time to answer")
                Choices(listOf(1500, 2000, 2500, 3000, 3500, 4000).map { it to secs(it) }, s.settingNumber("handsFreeGap").toInt(), { v -> model.update { it.withSetting("handsFreeGap", v) } })
                Label("Answer plays")
                Choices(listOf(1 to "Once", 2 to "Twice"), s.settingNumber("handsFreeJpReps").toInt(), { v -> model.update { it.withSetting("handsFreeJpReps", v) } })
            }
        }

        Label("Route")
        Choices(listOf(WalkScope.ALL to "All islands", WalkScope.LEVEL to "This level", WalkScope.ISLAND to "This island"), w.scope, { v -> walk { it.copy(scope = v) } })
        Toggle("Mix my personal islands into the course", w.mix) { on -> walk { it.copy(mix = on) } }
        Toggle("Announce each island's name in English", w.announce) { on -> walk { it.copy(announce = on) } }
        Label("Speaking breaks")
        Choices(WalkSettings.TALK_EVERY_CHOICES.map { it to if (it == 0) "Off" else "Every $it lines" }, w.talkEvery, { v -> walk { it.copy(talkEvery = v) } })
        if (w.talkEvery > 0) {
            Choices(WalkSettings.TALK_SECONDS_CHOICES.map { it to if (it < 60) "$it s" else "${it / 60} min" }, w.talkSeconds, { v -> walk { it.copy(talkSeconds = v) } })
        }
        Text(
            "A pause to talk about what you just heard, in Japanese, using the sentences you know. Say it as if you were leaving a voice message.",
            style = MaterialTheme.typography.bodySmall, color = t.textSecondary,
        )
        Toggle("More speaking time for long sentences", native.longSentenceTime) { on -> scope.launch { model.graph.prefs.update { it.copy(longSentenceTime = on) } } }
        Label("Speaking speed")
        Choices(listOf(0.7, 0.8, 0.9, 1.0, 1.1).map { it to "${(it * 100).toInt()}%" }, Math.round(s.settingNumber("speed") * 10) / 10.0, { v -> model.update { it.withSetting("speed", v) } })
    }
}

/** Settings, Playback routine: the Player's routine options, reachable without starting playback. */
@Composable
fun RoutineScreen(model: AppModel, onBack: () -> Unit) {
    Page("Playback routine", onBack) {
        Text(
            "How each line is spoken, how long the player waits for you, and which islands it plays. Changes apply straight away.",
            style = MaterialTheme.typography.bodyLarge, color = Ri.c.textPrimary,
        )
        RiCard { RoutineEditor(model) }
    }
}

private fun routineHelp(r: Routine) = when (r) {
    Routine.GUIDED -> "Japanese, a short pause, the English meaning, time for you to say it, then the Japanese answer."
    Routine.JA_EN -> "Each line in Japanese, then its English meaning."
    Routine.EN_JA -> "The English meaning first, then the Japanese."
    Routine.JA -> "Japanese only. Good once you know the meanings."
    Routine.EN -> "English meanings only, to preview a route. Not counted as Japanese listening."
    Routine.REPEAT -> "Hear the Japanese, then repeat it in the pause."
    Routine.SHADOW -> "Speak along with the Japanese several times."
    Routine.RECALL -> "Hear the English, say the Japanese, then hear the answer."
}

@Composable
private fun Label(text: String) = Text(text, style = MaterialTheme.typography.labelLarge, color = Ri.c.textPrimary)

@Composable
fun Toggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), color = Ri.c.textPrimary)
        Switch(checked = checked, onCheckedChange = null)
    }
}
