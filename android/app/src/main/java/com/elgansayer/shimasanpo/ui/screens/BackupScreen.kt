package com.elgansayer.shimasanpo.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elgansayer.shimasanpo.core.backup.BackupException
import com.elgansayer.shimasanpo.core.backup.BackupFile
import com.elgansayer.shimasanpo.data.BackupManager
import com.elgansayer.shimasanpo.playback.Cmd
import com.elgansayer.shimasanpo.ui.AppModel
import com.elgansayer.shimasanpo.ui.Heading
import com.elgansayer.shimasanpo.ui.Kicker
import com.elgansayer.shimasanpo.ui.PrimaryButton
import com.elgansayer.shimasanpo.ui.QuietButton
import com.elgansayer.shimasanpo.ui.RiCard
import com.elgansayer.shimasanpo.ui.SecondaryButton
import com.elgansayer.shimasanpo.ui.theme.Ri
import kotlinx.coroutines.launch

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
    val saveRecovery = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) run { manager.exportRecovery(uri); model.toast("Saved data exported.") }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = 720.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            IconButton(onBack, Modifier.semantics { contentDescription = "Back" }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
            Kicker("Backup & restore")
            Heading("Keep your progress safe", style = MaterialTheme.typography.headlineMedium)

            if (r.repo.recoveryRaw != null) {
                RiCard(highlighted = true) {
                    Text("Your saved data needs attention", style = MaterialTheme.typography.titleSmall, color = t.red)
                    Text("Stored progress did not pass validation, so the app opened safely without changing it. Export it to keep a copy, then import a backup or reset.", color = t.muted)
                    SecondaryButton("Export the saved data", { saveRecovery.launch("Shima-Sanpo-recovery.json") })
                }
            }

            error?.let { Text(it, color = t.red, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }

            val st = staged
            if (st != null) {
                RiCard(highlighted = true) {
                    Text("Check before importing", style = MaterialTheme.typography.titleMedium, color = t.text)
                    Text(st.label + if (st.isNative) " · Android backup" else " · website backup", color = t.muted, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    val p = st.preview
                    listOf(
                        "Personal islands" to p.customIslands, "Personal sentences" to p.customSentences, "Progress records" to p.records,
                        "Known lines" to p.knownLines, "Favourites" to p.favorites, "Days of activity" to p.activityDays,
                        "Finished mock exams" to p.examsFinished, "Kanji records" to p.kanjiRecords, "Vocabulary entries" to p.dictionaryWords,
                    ).forEach { (k, v) -> Row { Text(k, Modifier.weight(1f), color = t.muted); Text("$v", color = t.text) } }
                    Text("Bookmark: " + (p.bookmarkLineId?.let { id -> r.content.builtinSentence(id)?.english ?: id } ?: "none") + if (p.bookmarkDone) " (end of playlist)" else "", color = t.muted)
                    p.savedAt?.let { Text("Saved $it", color = t.faint, style = MaterialTheme.typography.bodySmall) }
                    (p.warnings + p.unsupported).forEach { Text("• $it", color = t.gold, style = MaterialTheme.typography.bodySmall) }
                    p.webVoiceToMap?.let { Text("• The website used the voice \"$it\". Choose offline voices on this phone in Voices.", color = t.gold, style = MaterialTheme.typography.bodySmall) }
                    Spacer(Modifier.height(8.dp))
                    Text("Importing replaces the progress on this phone. A safety backup of your current progress is saved first.", color = t.text, style = MaterialTheme.typography.bodySmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

            RiCard {
                Text("Import a backup", style = MaterialTheme.typography.titleSmall, color = t.text)
                Text("Choose Renshuu-Islands-backup.json from the website, or an Android backup. The file is only read.", color = t.muted, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                PrimaryButton("Choose a file", { pick.launch(arrayOf("application/json", "text/plain", "application/octet-stream", "*/*")) }, icon = Icons.Filled.Upload, enabled = !busy)
            }
            RiCard {
                Text("Export", style = MaterialTheme.typography.titleSmall, color = t.text)
                Text("The website backup opens in the Shima Sanpo website. The Android backup also keeps this app's preferences. API keys are never included.", color = t.muted, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton("Website backup", { saveWeb.launch(BackupFile.WEB_FILE_NAME) }, icon = Icons.Filled.Download)
                    SecondaryButton("Android backup", { saveNative.launch("Shima-Sanpo-backup.json") }, icon = Icons.Filled.Download)
                }
            }
            RiCard {
                Text("Safety backups on this phone", style = MaterialTheme.typography.titleSmall, color = t.text)
                if (locals.isEmpty()) Text("None yet. One is made before every import or reset.", color = t.muted, style = MaterialTheme.typography.bodySmall)
                locals.forEach { f ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(f.name.removeSuffix(".json"), Modifier.weight(1f), color = t.muted, style = MaterialTheme.typography.bodySmall)
                        QuietButton("Restore", { run { staged = manager.stageFile(f) } })
                    }
                }
                if (locals.isNotEmpty()) SecondaryButton("Delete safety backups", { confirmDeleteLocals = true })
            }
            RiCard {
                Text("Start again", style = MaterialTheme.typography.titleSmall, color = t.red)
                Text("Clears progress, personal islands and settings on this phone. Voices stay installed. A safety backup is saved first.", color = t.muted, style = MaterialTheme.typography.bodySmall)
                SecondaryButton("Reset this app…", { confirmReset = true })
            }
        }
    }

    if (confirmDeleteLocals) {
        AlertDialog(
            onDismissRequest = { confirmDeleteLocals = false },
            title = { Text("Delete safety backups?") },
            text = { Text("This deletes ${locals.size} safety backup${if (locals.size == 1) "" else "s"} from this phone. They cannot be restored afterwards. Your current progress stays.") },
            confirmButton = {
                TextButton({
                    confirmDeleteLocals = false
                    manager.deleteLocalBackups()
                    locals = manager.localBackups()
                    model.toast("Safety backups deleted.")
                }) { Text("Delete") }
            },
            dismissButton = { TextButton({ confirmDeleteLocals = false }) { Text("Cancel") } },
        )
    }

    if (confirmReset) {
        var typed by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset all progress?") },
            text = {
                Column {
                    Text("This replaces everything on this phone with a fresh start and removes any online voice or AI keys and consent. A safety backup of your progress is kept. Type RESET to confirm.")
                    OutlinedTextField(typed, { typed = it }, label = { Text("Type RESET") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton({
                    confirmReset = false
                    run { val f = manager.reset(); model.player.send(Cmd.RELOAD); model.toast("Reset. Safety backup: ${f.name}") }
                }, enabled = typed.trim() == "RESET") { Text("Reset") }
            },
            dismissButton = { TextButton({ confirmReset = false }) { Text("Cancel") } },
        )
    }
}

private fun displayName(context: android.content.Context, uri: Uri): String =
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    }.getOrNull() ?: uri.lastPathSegment ?: "backup"

