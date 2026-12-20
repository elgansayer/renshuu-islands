package com.elgansayer.shimasanpo.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elgansayer.shimasanpo.core.backup.BackupException
import com.elgansayer.shimasanpo.core.backup.BackupFile
import com.elgansayer.shimasanpo.core.interop.IslandPack
import com.elgansayer.shimasanpo.core.time.Days
import com.elgansayer.shimasanpo.data.BackupManager
import com.elgansayer.shimasanpo.playback.Cmd
import com.elgansayer.shimasanpo.ui.AppModel
import com.elgansayer.shimasanpo.ui.ConfirmDialog
import com.elgansayer.shimasanpo.ui.DangerButton
import com.elgansayer.shimasanpo.ui.Heading
import com.elgansayer.shimasanpo.ui.PrimaryButton
import com.elgansayer.shimasanpo.ui.QuietButton
import com.elgansayer.shimasanpo.ui.RiCard
import com.elgansayer.shimasanpo.ui.SecondaryButton
import com.elgansayer.shimasanpo.ui.theme.Ri
import com.elgansayer.shimasanpo.ui.theme.Radius
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import com.elgansayer.shimasanpo.ui.theme.Space
import com.elgansayer.shimasanpo.ui.Page

@Composable
fun BackupScreen(model: AppModel, onBack: () -> Unit) {
    val ready by model.ready.collectAsStateWithLifecycle()
    val r = ready ?: return
    val context = LocalContext.current
    val manager = remember(r) { BackupManager(context.applicationContext, r, model.graph.prefs, model.graph.clock) }
    val scope = rememberCoroutineScope()
    val t = Ri.c
    var staged by remember { mutableStateOf<BackupManager.Staged?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    var confirmDeleteLocals by remember { mutableStateOf(false) }
    var locals by remember { mutableStateOf(manager.localBackups()) }
    var packReport by remember { mutableStateOf<List<String>>(emptyList()) }

    fun run(block: suspend () -> Unit) {
        busy = true; error = null
        scope.launch {
            try { block() } catch (e: BackupException) { error = e.message } catch (e: Exception) { error = BackupFile.UNREADABLE }
            busy = false
            locals = manager.localBackups()
        }
    }

    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) run { staged = manager.stage(uri, displayName(context, uri)) }
    }
    val saveWeb = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) run { manager.exportWeb(uri); model.toast("Website backup saved.") }
    }
    val saveNative = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) run { manager.exportNative(uri); model.toast("Android backup saved.") }
    }
    // Island packs (spec/island-pack): personal islands to and from KanaPanel and other apps, and to Anki.
    fun myIslandsPack(): JsonObject {
        val s = model.learner.value
        return IslandPack.fromIslands(s.islands.map { u -> u to s.sentences.filter { it.islandId == u.id } }, Days.isoNow(model.graph.clock.nowMs()))
    }
    val openPack = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) run {
            val pack = manager.readPack(uri)
            val ids = r.content.contentIds
            val now = model.learner.value
            // Checked here so problems are reported; applied to the latest state so nothing saved meanwhile is lost.
            val result = withContext(Dispatchers.Default) { IslandPack.merge(pack, now.customIslands, now.customSentences, ids) }
            model.update { st ->
                runCatching { IslandPack.merge(pack, st.customIslands, st.customSentences, ids) }.getOrNull()
                    ?.let { m -> st.copy(customIslands = m.customIslands, customSentences = m.customSentences) } ?: st
            }
            packReport = listOf(IslandPack.headline(result)) + result.skipped.take(10)
            model.toast(IslandPack.headline(result))
        }
    }
    val savePack = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) run { writeText(context, uri, IslandPack.encode(myIslandsPack())); model.toast("Island pack saved.") }
    }
    val saveAnki = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) run { writeText(context, uri, IslandPack.anki(myIslandsPack())); model.toast("Anki file saved.") }
    }
    val saveRecovery = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) run { manager.exportRecovery(uri); model.toast("Saved data exported.") }
    }

    Page("Backup & restore", onBack) {

        if (r.repo.recoveryRaw != null) {
            BackupCard(
                "Your saved data needs attention",
                "Stored progress did not pass validation, so the app opened safely without changing it. Export it to keep a copy, then import a backup or reset.",
                highlighted = true, alert = true,
            ) {
                SecondaryButton("Export the saved data", { saveRecovery.launch("Shima-Sanpo-recovery.json") })
            }
        }

        error?.let { Text(it, style = MaterialTheme.typography.bodyLarge, color = t.danger, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }

        val st = staged
        if (st != null) {
            BackupCard("Check before importing", st.label + if (st.isNative) " · Android backup" else " · website backup", highlighted = true) {
                val p = st.preview
                Column {
                    listOf(
                        "Personal islands" to p.customIslands, "Personal sentences" to p.customSentences, "Progress records" to p.records,
                        "Known lines" to p.knownLines, "Favourites" to p.favorites, "Days of activity" to p.activityDays,
                        "Finished mock exams" to p.examsFinished, "Kanji records" to p.kanjiRecords, "Vocabulary entries" to p.dictionaryWords,
                    ).forEach { (k, v) ->
                        Row(Modifier.fillMaxWidth().padding(vertical = Space.xs)) {
                            Text(k, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = t.textSecondary)
                            Text("$v", style = MaterialTheme.typography.bodyLarge, color = t.textPrimary)
                        }
                    }
                }
                Text(
                    "Bookmark: " + (p.bookmarkLineId?.let { id -> r.content.builtinSentence(id)?.english ?: id } ?: "none") + if (p.bookmarkDone) " (end of playlist)" else "",
                    style = MaterialTheme.typography.bodyLarge, color = t.textSecondary,
                )
                p.savedAt?.let { Text("Saved $it", style = MaterialTheme.typography.bodyMedium, color = t.textSecondary) }
                (p.warnings + p.unsupported).forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium, color = t.warning) }
                p.webVoiceToMap?.let { Text("• The website used the voice \"$it\". Choose offline voices on this phone in Voices.", style = MaterialTheme.typography.bodyMedium, color = t.warning) }
                Text("Importing replaces the progress on this phone. A safety backup of your current progress is saved first.", style = MaterialTheme.typography.bodyLarge, color = t.textPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    PrimaryButton("Import", {
                        run {
                            val safety = manager.commit(st)
                            staged = null
                            model.player.send(Cmd.RELOAD)
                            model.toast("Imported. Safety backup: ${safety.name}")
                        }
                    }, enabled = !busy)
                    SecondaryButton("Cancel", { staged = null })
                }
            }
        }

        BackupCard("Import a backup", "Choose Renshuu-Islands-backup.json from the website, or an Android backup. The file is only read.") {
            PrimaryButton("Choose a file", { pick.launch(arrayOf("application/json", "text/plain", "application/octet-stream", "*/*")) }, icon = Icons.Filled.Upload, enabled = !busy)
        }
        BackupCard("Export", "The website backup opens in the Shima Sanpo website. The Android backup also keeps this app's preferences. API keys are never included.") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                SecondaryButton("Website backup", { saveWeb.launch(BackupFile.WEB_FILE_NAME) }, icon = Icons.Filled.Download)
                SecondaryButton("Android backup", { saveNative.launch("Shima-Sanpo-backup.json") }, icon = Icons.Filled.Download)
            }
        }
        BackupCard("Safety backups on this phone", if (locals.isEmpty()) "None yet. One is made before every import or reset." else null) {
            if (locals.isNotEmpty()) Column {
                locals.forEachIndexed { i, f ->
                    if (i > 0) HorizontalDivider(color = t.borderSubtle)
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(f.name.removeSuffix(".json"), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = t.textPrimary)
                        QuietButton("Restore", { run { staged = manager.stageFile(f) } })
                    }
                }
            }
            if (locals.isNotEmpty()) DangerButton("Delete safety backups", { confirmDeleteLocals = true })
        }
        BackupCard(
            "Island packs",
            "Move personal islands between this app, the Renshuu Islands website, KanaPanel and other apps that read island packs, or send them to Anki. Importing adds or updates islands and never removes any.",
        ) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                SecondaryButton("Import an island pack", { openPack.launch(arrayOf("application/json", "text/plain", "application/octet-stream", "*/*")) }, icon = Icons.Filled.Upload, enabled = !busy)
                fun hasIslands() = model.learner.value.customIslands.isNotEmpty()
                SecondaryButton("Export my islands", {
                    if (hasIslands()) savePack.launch("Shima-Sanpo-my-islands.island-pack.json") else model.toast("You have no personal islands to export yet.")
                }, icon = Icons.Filled.Download)
                SecondaryButton("My islands for Anki", {
                    if (hasIslands()) saveAnki.launch("Shima-Sanpo-my-islands.anki.txt") else model.toast("You have no personal islands to export yet.")
                }, icon = Icons.Filled.Download)
            }
            if (packReport.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                packReport.forEachIndexed { i, line ->
                    Text(
                        if (i == 0) line else "• $line", style = if (i == 0) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                        color = if (i == 0) t.textPrimary else t.warning,
                        modifier = if (i == 0) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier,
                    )
                }
            }
        }
        BackupCard("Start again", "Clears progress, personal islands and settings on this phone. Voices stay installed. A safety backup is saved first.") {
            DangerButton("Reset this app…", { confirmReset = true })
        }
    }

    if (confirmDeleteLocals) {
        ConfirmDialog(
            title = "Delete safety backups?",
            body = "This deletes ${locals.size} safety backup${if (locals.size == 1) "" else "s"} from this phone. They cannot be restored afterwards. Your current progress stays.",
            confirm = "Delete",
            onConfirm = {
                manager.deleteLocalBackups()
                locals = manager.localBackups()
                model.toast("Safety backups deleted.")
            },
            onDismiss = { confirmDeleteLocals = false },
        )
    }

    if (confirmReset) {
        // ConfirmDialog has no room for the typed check, so this keeps its own dialog in the same style.
        var typed by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset all progress?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                    Text(
                        "This replaces everything on this phone with a fresh start and removes any online voice or AI keys and consent. A safety backup of your progress is kept. Type RESET to confirm.",
                        style = MaterialTheme.typography.bodyLarge, color = t.textSecondary,
                    )
                    OutlinedTextField(typed, { typed = it }, Modifier.fillMaxWidth(), label = { Text("Type RESET") }, singleLine = true)
                }
            },
            confirmButton = {
                DangerButton("Reset", {
                    confirmReset = false
                    run { val f = manager.reset(); model.player.send(Cmd.RELOAD); model.toast("Reset. Safety backup: ${f.name}") }
                }, enabled = typed.trim() == "RESET")
            },
            dismissButton = { QuietButton("Cancel", { confirmReset = false }) },
            shape = Radius.lg,
        )
    }
}

/** A card with a title, an optional line about it and its actions, evenly spaced. [alert] marks a problem. */
@Composable
private fun BackupCard(title: String, body: String?, highlighted: Boolean = false, alert: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val t = Ri.c
    RiCard(highlighted = highlighted) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
            Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (alert) {
                        Icon(Icons.Filled.ErrorOutline, null, Modifier.size(24.dp), tint = t.danger)
                        Spacer(Modifier.width(Space.sm))
                    }
                    Heading(title, style = MaterialTheme.typography.titleMedium)
                }
                if (body != null) Text(body, style = MaterialTheme.typography.bodyMedium, color = t.textSecondary)
            }
            content()
        }
    }
}

private fun displayName(context: android.content.Context, uri: Uri): String =
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    }.getOrNull() ?: uri.lastPathSegment ?: "backup"

