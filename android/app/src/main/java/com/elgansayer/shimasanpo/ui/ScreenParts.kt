package com.elgansayer.shimasanpo.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.elgansayer.shimasanpo.ui.theme.Accent
import com.elgansayer.shimasanpo.ui.theme.Radius
import com.elgansayer.shimasanpo.ui.theme.Ri
import com.elgansayer.shimasanpo.ui.theme.Space

/**
 * The header of every screen. A screen opened from another passes [onBack] and places the header
 * above its scrolling content, full width; its title is the only title on the screen. A tab's first
 * screen leaves [onBack] out and places the header as the first item of its padded content, where it
 * shows a large title. [context] is a short line under the title (a level, a count, a position),
 * never a repeat of it.
 */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    backLabel: String = "Back",
    context: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val t = Ri.c
    val pushed = onBack != null
    Row(
        modifier.fillMaxWidth().heightIn(min = if (pushed) 56.dp else 64.dp).padding(start = if (pushed) Space.xs else 0.dp, end = if (pushed) Space.xs else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = backLabel) }
        Column(Modifier.weight(1f).padding(start = if (pushed) Space.xs else 0.dp, top = Space.xs, bottom = Space.xs)) {
            if (pushed) {
                // One line, so the bar stays one row tall at large text sizes: the title shrinks a
                // step before it is shortened, and TalkBack always reads it whole.
                val type = MaterialTheme.typography
                Text(
                    title, Modifier.semantics { heading() }, color = t.textPrimary, style = type.titleLarge,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    autoSize = TextAutoSize.StepBased(minFontSize = type.titleMedium.fontSize, maxFontSize = type.titleLarge.fontSize),
                )
                if (context != null) Text(context, style = MaterialTheme.typography.bodyMedium, color = t.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else {
                Text(title, Modifier.semantics { heading() }, color = t.textPrimary, style = MaterialTheme.typography.headlineMedium)
                if (context != null) Text(context, style = MaterialTheme.typography.bodyMedium, color = t.textSecondary)
            }
        }
        actions()
    }
}

/**
 * A scrolling screen at most 720dp wide with its [ScreenHeader]. Screens opened from another pass
 * [onBack] and keep the header in place while the content scrolls; a tab's first screen scrolls its
 * large title with the content.
 */
@Composable
fun Page(
    title: String,
    onBack: (() -> Unit)? = null,
    backLabel: String = "Back",
    context: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        if (onBack != null) ScreenHeader(title, onBack = onBack, backLabel = backLabel, context = context, actions = actions)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = Space.gutter, end = Space.gutter, bottom = Space.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 720.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.md)) {
                if (onBack == null) ScreenHeader(title, context = context, actions = actions)
                content()
            }
        }
    }
}

/** Shown where a list or screen has nothing yet: what is missing and, when there is one, the next step. */
@Composable
fun EmptyState(icon: ImageVector, title: String, modifier: Modifier = Modifier, body: String? = null, action: String? = null, onAction: () -> Unit = {}) {
    val t = Ri.c
    Column(
        modifier.fillMaxWidth().padding(vertical = Space.xl, horizontal = Space.lg),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        Icon(icon, null, Modifier.size(48.dp), tint = t.primary)
        Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge, color = t.textPrimary, textAlign = TextAlign.Center)
        if (body != null) Text(body, style = MaterialTheme.typography.bodyLarge, color = t.textSecondary, textAlign = TextAlign.Center)
        if (action != null) {
            Spacer(Modifier.size(Space.sm))
            PrimaryButton(action, onAction)
        }
    }
}

/** A number and what it counts. TalkBack reads the two together. */
@Composable
fun StatTile(value: String, label: String, modifier: Modifier = Modifier, colors: Accent? = null) {
    val t = Ri.c
    Surface(
        modifier.semantics(mergeDescendants = true) {}, shape = Radius.lg, color = colors?.container ?: t.surface1,
        border = BorderStroke(1.dp, t.borderSubtle),
    ) {
        Column(Modifier.fillMaxWidth().padding(Space.card)) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = colors?.fg ?: t.textPrimary)
            Text(label, style = MaterialTheme.typography.bodyMedium, color = if (colors != null) t.textPrimary else t.textSecondary)
        }
    }
}

/**
 * Stat tiles two to a row, or one to a row at a large font scale. Pairs are value to label. Tiles take
 * the accents in turn, so neighbouring counts are told apart by colour as well as position.
 */
@Composable
fun StatGrid(stats: List<Pair<String, String>>, modifier: Modifier = Modifier) {
    val t = Ri.c
    val accents = listOf(t.green, t.blue, t.violet, t.amber)
    val perRow = if (Ri.fontScale > 1.5f) 1 else 2
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.md)) {
        for ((r, row) in stats.chunked(perRow).withIndex()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                for ((i, stat) in row.withIndex()) {
                    StatTile(stat.first, stat.second, Modifier.weight(1f), accents[(r * perRow + i) % accents.size])
                }
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** An item of [OverflowMenu]. Destructive items show in the danger colour. */
class MenuItem(val label: String, val destructive: Boolean = false, val onClick: () -> Unit)

/** Secondary actions of a screen, behind the three-dot button. */
@Composable
fun OverflowMenu(items: List<MenuItem>, label: String = "More options") {
    if (items.isEmpty()) return
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton({ open = true }) { Icon(Icons.Filled.MoreVert, contentDescription = label) }
        DropdownMenu(open, { open = false }) {
            for (item in items) {
                DropdownMenuItem(
                    text = { Text(item.label, style = MaterialTheme.typography.bodyLarge, color = if (item.destructive) Ri.c.danger else Ri.c.textPrimary) },
                    onClick = { open = false; item.onClick() },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
    }
}

/** Asks before an action. [destructive] actions confirm with a danger button. */
@Composable
fun ConfirmDialog(title: String, body: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit, destructive: Boolean = true) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(body, style = MaterialTheme.typography.bodyLarge, color = Ri.c.textSecondary) },
        confirmButton = {
            val go = { onDismiss(); onConfirm() }
            if (destructive) DangerButton(confirm, go) else PrimaryButton(confirm, go)
        },
        dismissButton = { QuietButton("Cancel", onDismiss) },
        shape = Radius.lg,
    )
}
