package com.elgansayer.shimasanpo.ui.ai

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.elgansayer.shimasanpo.BuildConfig
import com.elgansayer.shimasanpo.core.ai.AiReport
import com.elgansayer.shimasanpo.ui.AppModel
import com.elgansayer.shimasanpo.ui.QuietButton
import com.elgansayer.shimasanpo.ui.WebPages

/**
 * "Report" on a piece of AI output. The learner picks a reason; the output is hidden or removed on
 * this phone at once ([onReported]); then the prefilled report opens in an in-app browser tab so it
 * reaches the developer. [what] names the item for TalkBack ("suggestion 2").
 */
@Composable
internal fun ReportAiButton(
    model: AppModel,
    feature: AiReport.Feature,
    content: () -> String,
    what: String,
    onReported: () -> Unit,
    removes: Boolean = false,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    QuietButton("Report", { open = true }, Modifier.semantics { contentDescription = "Report $what" }, icon = Icons.Outlined.Flag)
    if (open) ReportAiDialog(model, feature, content(), removes, onDismiss = { open = false }) {
        open = false
        onReported()
    }
}

/** The report dialog on its own, for menus that open it directly (the island screen). */
@Composable
internal fun ReportAiDialog(
    model: AppModel,
    feature: AiReport.Feature,
    content: String,
    removes: Boolean,
    onDismiss: () -> Unit,
    onReported: () -> Unit,
) {
    val context = LocalContext.current
    var reason by rememberSaveable { mutableStateOf(AiReport.Reason.OFFENSIVE) }
    var note by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report AI content") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("What is wrong with it?")
                Column(Modifier.selectableGroup()) {
                    AiReport.Reason.entries.forEach { r ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .selectable(selected = r == reason, role = Role.RadioButton, onClick = { reason = r }),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = r == reason, onClick = null)
                            Text(r.label, Modifier.padding(start = 12.dp))
                        }
                    }
                }
                OutlinedTextField(
                    note, { note = it.take(AiReport.MAX_NOTE) }, Modifier.fillMaxWidth(),
                    label = { Text("Anything to add (optional)") },
                    minLines = 2,
                )
                Text(
                    (if (removes) "It is removed from this phone now. " else "It is hidden on this phone now. ") +
                        "Your report then opens on GitHub with the text filled in, ready to send to the developer. " +
                        "Sending needs a free GitHub account, and reports there are public. Your keys and progress are never included.",
                )
            }
        },
        confirmButton = {
            TextButton({
                onReported()
                val version = BuildConfig.VERSION_NAME
                if (WebPages.open(context, AiReport.issueUrl(feature, reason, content, note, version))) {
                    model.toast(if (removes) "Reported and removed." else "Reported and hidden.")
                } else {
                    // No browser at all: the item is still gone, and the report can be sent another way.
                    context.getSystemService(ClipboardManager::class.java)
                        ?.setPrimaryClip(ClipData.newPlainText("AI content report", AiReport.plainText(feature, reason, content, note, version)))
                    model.toast("${if (removes) "Removed" else "Hidden"}. No browser was found, so the report is copied for you to send another way.")
                }
            }) { Text(if (removes) "Report and remove" else "Report and hide") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
}
