package com.elgansayer.shimasanpo.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elgansayer.shimasanpo.core.walk.Lang
import com.elgansayer.shimasanpo.offline.DownloadState
import com.elgansayer.shimasanpo.offline.PackStatus
import com.elgansayer.shimasanpo.ui.AppModel
import com.elgansayer.shimasanpo.ui.ConfirmDialog
import com.elgansayer.shimasanpo.ui.DangerButton
import com.elgansayer.shimasanpo.ui.Heading
import com.elgansayer.shimasanpo.ui.LevelTag
import com.elgansayer.shimasanpo.ui.Meter
import com.elgansayer.shimasanpo.ui.Page
import com.elgansayer.shimasanpo.ui.PrimaryButton
import com.elgansayer.shimasanpo.ui.RiCard
import com.elgansayer.shimasanpo.ui.SecondaryButton
import com.elgansayer.shimasanpo.ui.theme.Ri
import com.elgansayer.shimasanpo.ui.theme.Space
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Settings, Offline downloads: download spoken audio for chosen levels (and personal islands) so
 * everything plays without the internet. Shows what is already on the phone for the voice and
 * speed in use, the estimated size and, for an online voice, the characters it would be sent.
 */
@Composable
fun OfflineScreen(model: AppModel, onBack: () -> Unit, open: (String) -> Unit) {
    val t = Ri.c
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val offline = model.graph.offline
    val download by offline.state.collectAsStateWithLifecycle()
    val s by model.learner.collectAsStateWithLifecycle()
    val native by model.native.collectAsStateWithLifecycle()
    val running = download is DownloadState.Running

    val packs = remember { mutableStateListOf<Pair<String, String>>() }
    val status = remember { mutableStateMapOf<String, PackStatus>() }
    val chosen = remember { mutableStateMapOf<String, Boolean>() }
    var problem by remember { mutableStateOf<String?>(null) }
    var voices by remember { mutableStateOf<Pair<String?, String?>?>(null) }
    var kept by remember { mutableLongStateOf(-1L) }
    var free by remember { mutableLongStateOf(-1L) }
    var removing by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }

    // Recount when the voice, speed or provider choice changes, and when a download ends.
    val voiceKey = listOf(s.speed, s.settingString("provider"), native.jaVoice, native.enVoice, native.jaEngine, native.enEngine)
    LaunchedEffect(voiceKey, running, refresh) {
        if (running) return@LaunchedEffect
        problem = null
        voices = model.graph.renderer.routeFor(Lang.JA)?.label to model.graph.renderer.routeFor(Lang.EN)?.label
        kept = withContext(Dispatchers.IO) { model.graph.cache.keptBytes() }
        free = withContext(Dispatchers.IO) { model.graph.cache.usableBytes() }
        if (packs.isEmpty()) packs += offline.packs()
        for ((id, title) in packs.toList()) {
            try {
                status[id] = offline.status(id, title)
            } catch (e: Exception) {
                problem = e.message ?: "The voice could not be checked."
                break
            }
        }
    }

    Page("Offline downloads", onBack) {
        RiCard {
            Text(
                "Download the spoken audio for whole levels, so lessons, words and exams play without the internet and start at once.",
                style = MaterialTheme.typography.bodyLarge, color = t.textPrimary,
            )
            voices?.let { (ja, en) ->
                Spacer(Modifier.heightIn(min = Space.sm))
                Text("Japanese voice: ${ja ?: "Device voice"}", style = MaterialTheme.typography.bodyMedium, color = t.textPrimary)
                Text("English voice: ${en ?: "Device voice"}", style = MaterialTheme.typography.bodyMedium, color = t.textPrimary)
                Text("Speaking speed: ${Math.round(s.speed * 100)}%", style = MaterialTheme.typography.bodyMedium, color = t.textPrimary)
                Text(
                    "Downloads match this voice and speed. If you change either, download again." +
                        if (ja == null && en == null) " Device voices already work offline; downloading only makes lines start sooner." else "",
                    style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = Space.xs),
                )
            }
        }

        Section("Choose what to download") {
            problem?.let { msg ->
                RiCard {
                    Text(msg, style = MaterialTheme.typography.bodyLarge, color = t.textPrimary)
                    SecondaryButton("Open Offline voices", { open("voices") }, Modifier.fillMaxWidth().padding(top = Space.sm))
                }
            }
            RiCard(padding = 0.dp) {
                if (packs.isEmpty()) Text("Checking what is on this phone…", Modifier.padding(Space.card), style = MaterialTheme.typography.bodyLarge, color = t.textPrimary)
                packs.forEachIndexed { i, (id, title) ->
                    if (i > 0) HorizontalDivider(color = t.borderSubtle)
                    PackRow(id, title, status[id], chosen[id] == true, enabled = !running) { chosen[id] = it }
                }
            }
            val selected = packs.filter { chosen[it.first] == true }
            val picked = selected.mapNotNull { status[it.first] }
            val bytes = picked.sumOf { it.missingBytes }
            val chars = picked.sumOf { it.missingCloudChars }
            val missing = picked.sumOf { it.total - it.ready }
            if (selected.isNotEmpty() && picked.size == selected.size) {
                Text(
                    if (missing == 0) "Everything you chose is already on this phone."
                    else "About ${size(bytes)} to download (${"%,d".format(missing)} clips)." + if (free >= 0) " Free space: ${size(free)}." else "",
                    style = MaterialTheme.typography.bodyLarge, color = t.textPrimary,
                )
                if (chars > 0) Text(
                    "About ${"%,d".format(chars)} characters will be sent to your online voice with your key. Your provider may charge for them.",
                    style = MaterialTheme.typography.bodyLarge, color = t.warning,
                )
                if (free >= 0 && bytes + RESERVE > free) Text(
                    "There is not enough free space for this. Choose fewer levels or free some space first.",
                    style = MaterialTheme.typography.bodyLarge, color = t.danger,
                )
            }
            DownloadCard(download, onCancel = { offline.cancel(context) }, onDismiss = { offline.dismiss(); refresh++ })
            if (!running) PrimaryButton(
                "Download",
                { offline.start(context, selected.map { it.first }, selected.joinToString(", ") { it.second }) },
                Modifier.fillMaxWidth(), icon = Icons.Filled.DownloadForOffline,
                enabled = !running && problem == null && picked.size == selected.size && missing > 0 && (free < 0 || bytes + RESERVE <= free),
            )
            Text(
                "Speech made by AI in Coach and Lab is created as you use it, so it still needs the internet.",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        Section("On this phone") {
            RiCard {
                Text(
                    "Downloaded audio: " + (if (kept < 0) "…" else size(kept)) + ". It is not counted in the cache limit and Clear audio cache leaves it alone.",
                    style = MaterialTheme.typography.bodyLarge, color = t.textPrimary,
                )
                DangerButton("Remove downloads", { removing = true }, Modifier.fillMaxWidth().padding(top = Space.sm), icon = Icons.Filled.DeleteOutline, enabled = !running && kept > 0)
            }
        }
    }

    if (removing) ConfirmDialog(
        "Remove downloads?",
        "This deletes all downloaded audio from this phone. Lines are spoken again as you play them, which needs the internet for an online voice.",
        "Remove",
        onConfirm = {
            removing = false
            scope.launch {
                withContext(Dispatchers.IO) { model.graph.cache.removeKept() }
                model.toast("Downloads removed.")
                refresh++
            }
        },
        onDismiss = { removing = false },
    )
}

/** The running, stopped or finished download, shown where the Download button is. */
@Composable
private fun DownloadCard(download: DownloadState, onCancel: () -> Unit, onDismiss: () -> Unit) {
    val t = Ri.c
    when (val d = download) {
        // No live region while running: the count changes many times a second and TalkBack would read every one.
        is DownloadState.Running -> RiCard {
            Heading("Downloading ${d.title}", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.heightIn(min = Space.sm))
            Meter(if (d.total == 0) 0f else d.done.toFloat() / d.total, label = "${d.done} of ${d.total} clips")
            Text(
                if (d.total == 0) "Getting ready…" else "${"%,d".format(d.done)} of ${"%,d".format(d.total)} clips",
                style = MaterialTheme.typography.bodyLarge, color = t.textPrimary, modifier = Modifier.padding(top = Space.sm),
            )
            Text("This keeps going with the screen off. You can leave this screen.", style = MaterialTheme.typography.bodySmall)
            SecondaryButton("Cancel download", onCancel, Modifier.fillMaxWidth().padding(top = Space.sm), icon = Icons.Filled.Close)
        }
        is DownloadState.Stopped -> RiCard(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
            Heading("Download stopped", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.heightIn(min = Space.xs))
            Text(d.message, style = MaterialTheme.typography.bodyLarge, color = t.textPrimary)
            if (d.total > 0) Text("${"%,d".format(d.done)} of ${"%,d".format(d.total)} clips are on this phone. Tap Download to carry on.", style = MaterialTheme.typography.bodySmall)
            SecondaryButton("OK", onDismiss, Modifier.fillMaxWidth().padding(top = Space.sm))
        }
        is DownloadState.Finished -> RiCard(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
            Heading("Offline audio ready", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.heightIn(min = Space.xs))
            Text("${d.title}: ${"%,d".format(d.total)} clips are on this phone.", style = MaterialTheme.typography.bodyLarge, color = t.textPrimary)
            SecondaryButton("OK", onDismiss, Modifier.fillMaxWidth().padding(top = Space.sm))
        }
        DownloadState.Idle -> {}
    }
}

/** One download choice: tick box, level tag, and how much of it is on the phone. */
@Composable
private fun PackRow(id: String, title: String, status: PackStatus?, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    val t = Ri.c
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Checkbox, onValueChange = onChange)
            .padding(horizontal = Space.card, vertical = Space.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
        Spacer(Modifier.width(Space.sm))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            LevelTag(id, title)
            if (status == null) {
                Text("Checking…", style = MaterialTheme.typography.bodyMedium, color = t.textSecondary)
            } else {
                val all = status.ready >= status.total
                Text(
                    if (all) "All ${"%,d".format(status.total)} clips downloaded"
                    else "${"%,d".format(status.ready)} of ${"%,d".format(status.total)} clips · about ${size(status.missingBytes)} to go",
                    style = MaterialTheme.typography.bodyMedium, color = t.textPrimary, fontWeight = if (all) FontWeight.Medium else null,
                )
                Meter(if (status.total == 0) 1f else status.ready.toFloat() / status.total, color = t.level(id).fg, label = "${status.ready} of ${status.total} clips downloaded")
            }
        }
    }
}

/** Free space kept back so a download never fills the phone. */
private const val RESERVE = 500L * 1000 * 1000

private fun size(bytes: Long): String = when {
    bytes >= 1_000_000_000 -> "%.1f GB".format(bytes / 1e9)
    else -> "${Math.round(bytes / 1e6).coerceAtLeast(if (bytes > 0) 1 else 0)} MB"
}
