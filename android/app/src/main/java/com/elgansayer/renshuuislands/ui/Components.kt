package com.elgansayer.renshuuislands.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.elgansayer.renshuuislands.ui.theme.Ri

/** Level colours used by the island artwork and level tiles. */
fun levelColor(level: String): String = when (level) { "N5" -> "#adc788"; "N4" -> "#7fbdb6"; "N3" -> "#a0b5df"; "N2" -> "#d9ac72"; else -> "#a5cda0" }

fun islandColor(color: String?, level: String): String = color?.takeIf { it.startsWith("#") && it.length == 7 } ?: levelColor(level)

/** The island illustration, drawn from the same shapes as the lock-screen artwork. Decorative. */
@Composable
fun IslandArtwork(color: String, level: String, modifier: Modifier = Modifier) {
    val c = IslandArt.parseColor(color)
    val variant = IslandArt.variantFor(level)
    val parsed = remember(variant) {
        IslandArt.of(variant).map { s ->
            when (s) {
                is IslandArt.Fill -> s to PathParser().parsePathString(s.d).toPath()
                is IslandArt.Stroke -> s to PathParser().parsePathString(s.d).toPath()
                is IslandArt.Ellipse -> s to Path()
            }
        }
    }
    Canvas(modifier.clearAndSetSemantics { }) {
        val k = minOf(size.width / IslandArt.W, size.height / IslandArt.H)
        val dx = (size.width - IslandArt.W * k) / 2
        val dy = (size.height - IslandArt.H * k) / 2
        translate(dx, dy) {
            scale(k, k, pivot = androidx.compose.ui.geometry.Offset.Zero) {
                for ((s, path) in parsed) {
                    val colour = Color(if (s.color == 0L) c else s.color).copy(alpha = s.alpha)
                    when (s) {
                        is IslandArt.Fill -> drawPath(path, colour, style = Fill)
                        is IslandArt.Stroke -> drawPath(path, colour, style = Stroke(width = s.width, cap = if (s.round) StrokeCap.Round else StrokeCap.Butt))
                        is IslandArt.Ellipse -> drawOval(
                            colour,
                            topLeft = androidx.compose.ui.geometry.Offset(s.cx - s.rx, s.cy - s.ry),
                            size = androidx.compose.ui.geometry.Size(s.rx * 2, s.ry * 2),
                            style = if (s.stroke) Stroke(1f) else Fill,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun Kicker(text: String, modifier: Modifier = Modifier) {
    Text(text.uppercase(), modifier, style = MaterialTheme.typography.labelSmall, color = Ri.c.accent)
}

@Composable
fun Heading(text: String, modifier: Modifier = Modifier, style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.titleLarge) {
    Text(text, modifier.semantics { heading() }, style = style, color = Ri.c.text)
}

@Composable
fun Tag(text: String, accent: Boolean = false) {
    val t = Ri.c
    Box(
        Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (accent) t.accentSoft else t.panelSoft)
            .then(if (accent) Modifier else Modifier.border(1.dp, t.border, RoundedCornerShape(6.dp)))
            .padding(horizontal = 9.dp, vertical = 3.dp),
    ) {
        Text(text.uppercase(), style = MaterialTheme.typography.labelMedium, color = if (accent) t.accent else t.muted)
    }
}

@Composable
fun RiCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, highlighted: Boolean = false, padding: Dp = 20.dp, content: @Composable ColumnScope.() -> Unit) {
    val t = Ri.c
    val shape = MaterialTheme.shapes.large
    val color = if (highlighted) t.panelSoft else t.panel
    val border = BorderStroke(1.dp, if (highlighted) t.accent else t.border)
    // A card without an action must not be a (disabled) clickable: TalkBack would merge its
    // headings and text into one disabled node.
    if (onClick != null) Surface(onClick, modifier.fillMaxWidth(), shape = shape, color = color, border = border) {
        Column(Modifier.padding(padding), content = content)
    } else Surface(modifier.fillMaxWidth(), shape = shape, color = color, border = border) {
        Column(Modifier.padding(padding), content = content)
    }
}

@Composable
fun Meter(fraction: Float, modifier: Modifier = Modifier, color: Color = Ri.c.accent, label: String? = null) {
    val t = Ri.c
    Box(
        modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(8.dp)).background(t.border)
            .semantics { if (label != null) contentDescription = label },
    ) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(6.dp).clip(RoundedCornerShape(8.dp)).background(color))
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true) {
    Button(onClick, modifier.heightIn(min = 48.dp), enabled = enabled, shape = RoundedCornerShape(10.dp)) {
        if (icon != null) { Icon(icon, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true, selected: Boolean = false) {
    val t = Ri.c
    OutlinedButton(
        onClick, modifier.heightIn(min = 48.dp), enabled = enabled, shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (selected) t.accent else t.border),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = if (selected) t.accentSoft else t.panelSoft, contentColor = if (selected) t.accent else t.text),
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

@Composable
fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, color: Color = Ri.c.accent) {
    TextButton(onClick, modifier.heightIn(min = 48.dp), colors = ButtonDefaults.textButtonColors(contentColor = color)) {
        if (icon != null) { Icon(icon, null, Modifier.size(20.dp)); Spacer(Modifier.width(6.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/** Segmented choice with real radio semantics (TalkBack reads "selected, 2 of 3"). */
@Composable
fun <T> Choices(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val t = Ri.c
    androidx.compose.foundation.layout.FlowRow(
        modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(t.panelDeep).padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for ((value, label) in options) {
            val on = value == selected
            Box(
                Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (on) t.panelSoft else Color.Transparent)
                    .then(if (on) Modifier.border(1.dp, t.accent, RoundedCornerShape(10.dp)) else Modifier)
                    .androidSelectable(on) { onSelect(value) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = MaterialTheme.typography.labelLarge, color = if (on) t.accent else t.muted, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium)
            }
        }
    }
}

fun Modifier.androidSelectable(selected: Boolean, onClick: () -> Unit): Modifier =
    this.selectable(selected = selected, onClick = onClick, role = Role.RadioButton)

@Composable
fun Dot(color: Color, size: Dp = 8.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(color))
}

@Composable
fun RowScope.Grow() = Spacer(Modifier.weight(1f))

@Composable
fun EmptyNote(text: String) {
    Text(text, Modifier.fillMaxWidth().padding(24.dp), style = MaterialTheme.typography.bodyMedium, color = Ri.c.muted, textAlign = TextAlign.Center)
}

@Composable
fun LinkRow(title: String, subtitle: String?, icon: ImageVector, onClick: () -> Unit) {
    val t = Ri.c
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = t.accent, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = t.text)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = t.muted)
        }
        Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = t.faint)
    }
}
