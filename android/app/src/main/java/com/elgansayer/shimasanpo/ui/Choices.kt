package com.elgansayer.shimasanpo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.elgansayer.shimasanpo.ui.theme.Radius
import com.elgansayer.shimasanpo.ui.theme.Ri
import com.elgansayer.shimasanpo.ui.theme.Space

/** Longest label an equal-width segment holds without wrapping on a phone. */
private const val SEGMENT_MAX_CHARS = 12

/** Above this font scale, equal-width segments would clip, so options show as chips. */
private const val SEGMENT_MAX_FONT_SCALE = 1.3f

/** Whether [labels] fit an equal-width segmented control: two or three short labels at a normal font scale. */
internal fun segmentedFits(labels: List<String>, fontScale: Float): Boolean =
    labels.size in 2..3 && fontScale <= SEGMENT_MAX_FONT_SCALE && labels.all { it.length <= SEGMENT_MAX_CHARS }

/**
 * One choice among [options], with radio semantics (TalkBack reads "selected, 2 of 3"). Two or three
 * short options show as an equal-width segmented control. More options, longer labels or a large font
 * switch to a row of chips that scrolls sideways, so no label is ever clipped.
 */
@Composable
fun <T> Choices(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    if (segmentedFits(options.map { it.second }, LocalDensity.current.fontScale)) Segmented(options, selected, onSelect, modifier)
    else ChipRow(options, selected, onSelect, modifier)
}

@Composable
private fun <T> Segmented(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier) {
    val t = Ri.c
    Row(
        modifier.fillMaxWidth().clip(Radius.md).background(t.surface3).padding(Space.xs).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        for ((value, label) in options) {
            val on = value == selected
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(Radius.sm)
                    .background(if (on) t.primaryContainer else Color.Transparent)
                    .then(if (on) Modifier.border(1.dp, t.primary, Radius.sm) else Modifier)
                    .androidSelectable(on) { onSelect(value) }
                    .padding(horizontal = Space.sm, vertical = Space.sm),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center,
                    color = if (on) t.onPrimaryContainer else t.textSecondary, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                )
            }
        }
    }
}

/** Chips in a sideways-scrolling row. The selected chip has a tick as well as its colour, and starts in view. */
@Composable
fun <T> ChipRow(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val t = Ri.c
    val at = options.indexOfFirst { it.first == selected }
    // Start one chip before the selected one, so it is in view and the row visibly continues.
    val state = rememberLazyListState(initialFirstVisibleItemIndex = (at - 1).coerceAtLeast(0))
    LazyRow(modifier.fillMaxWidth().selectableGroup(), state, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
        itemsIndexed(options) { _, (value, label) ->
            val on = value == selected
            Row(
                Modifier
                    .heightIn(min = 48.dp)
                    .clip(Radius.sm)
                    .background(if (on) t.primaryContainer else t.surface2)
                    .border(1.dp, if (on) t.primary else t.borderStrong, Radius.sm)
                    .selectable(selected = on, role = Role.RadioButton) { onSelect(value) }
                    .padding(horizontal = Space.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (on) {
                    Icon(Icons.Filled.Check, null, Modifier.size(18.dp), tint = t.onPrimaryContainer)
                    Spacer(Modifier.width(Space.xs))
                }
                Text(label, style = MaterialTheme.typography.labelLarge, color = if (on) t.onPrimaryContainer else t.textPrimary, maxLines = 1)
            }
        }
    }
}

fun Modifier.androidSelectable(selected: Boolean, onClick: () -> Unit): Modifier =
    this.selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
