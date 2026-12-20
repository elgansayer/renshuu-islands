package com.elgansayer.shimasanpo.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.elgansayer.shimasanpo.ui.theme.Accent
import com.elgansayer.shimasanpo.ui.theme.Radius
import com.elgansayer.shimasanpo.ui.theme.Ri
import com.elgansayer.shimasanpo.ui.theme.Space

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
    Text(text.uppercase(), modifier, style = MaterialTheme.typography.labelSmall, color = Ri.c.primary)
}

@Composable
fun Heading(text: String, modifier: Modifier = Modifier, style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.titleLarge) {
    Text(text, modifier.semantics { heading() }, style = style, color = Ri.c.textPrimary)
}

/** A short label. [colors] tints it with a colour family (a JLPT level, for example). */
@Composable
fun Tag(text: String, accent: Boolean = false, colors: Accent? = null) {
    val t = Ri.c
    val fill = colors?.container ?: if (accent) t.primaryContainer else t.surface2
    val ink = colors?.fg ?: if (accent) t.onPrimaryContainer else t.textSecondary
    Box(
        Modifier
            .clip(Radius.sm)
            .background(fill)
            .then(if (accent || colors != null) Modifier else Modifier.border(1.dp, t.borderSubtle, Radius.sm))
            .padding(horizontal = Space.sm, vertical = Space.xs),
    ) {
        Text(text.uppercase(), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = ink)
    }
}

/** A JLPT level ("N5") or "mine" in its level colour. [label] replaces the text, never the colour. */
@Composable
fun LevelTag(level: String, label: String = level) = Tag(label, colors = Ri.c.level(level))

/** An icon on a rounded tile of its colour family: the lead of a link or list row. */
@Composable
fun IconTile(icon: ImageVector, colors: Accent, modifier: Modifier = Modifier) {
    Box(modifier.size(44.dp).clip(Radius.md).background(colors.container), contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size(24.dp), tint = colors.fg)
    }
}

@Composable
fun RiCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, highlighted: Boolean = false, padding: Dp = Space.card, content: @Composable ColumnScope.() -> Unit) {
    val t = Ri.c
    val shape = Radius.lg
    val color = if (highlighted) t.surface2 else t.surface1
    val border = BorderStroke(1.dp, if (highlighted) t.primary else t.borderSubtle)
    // A card without an action must not be a (disabled) clickable: TalkBack would merge its
    // headings and text into one disabled node.
    if (onClick != null) Surface(onClick, modifier.fillMaxWidth(), shape = shape, color = color, border = border) {
        Column(Modifier.padding(padding), content = content)
    } else Surface(modifier.fillMaxWidth(), shape = shape, color = color, border = border) {
        Column(Modifier.padding(padding), content = content)
    }
}

@Composable
fun Meter(fraction: Float, modifier: Modifier = Modifier, color: Color = Ri.c.primary, label: String? = null) {
    val t = Ri.c
    Box(
        modifier.fillMaxWidth().height(Space.sm).clip(CircleShape).background(t.borderSubtle)
            .semantics { if (label != null) contentDescription = label },
    ) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(Space.sm).clip(CircleShape).background(color))
    }
}

/** Narrower than Material's 24dp sides, so labels keep their room in equal-width rows and at large font sizes. */
private val ButtonPadding = PaddingValues(horizontal = Space.lg, vertical = Space.sm)

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true) {
    Button(onClick, modifier.heightIn(min = 48.dp), enabled = enabled, shape = Radius.md, contentPadding = ButtonPadding) {
        if (icon != null) { Icon(icon, null, Modifier.size(20.dp)); Spacer(Modifier.width(Space.sm)) }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/** An outlined action. Disabled, it drops its fill and strong edge so it never looks available. */
@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true, selected: Boolean = false) {
    val t = Ri.c
    val edge = when { selected -> t.primary; enabled -> t.borderStrong; else -> t.borderSubtle }
    OutlinedButton(
        onClick, modifier.heightIn(min = 48.dp), enabled = enabled, shape = Radius.md, contentPadding = ButtonPadding,
        border = BorderStroke(1.dp, edge),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (selected) t.primaryContainer else t.surface2,
            contentColor = if (selected) t.onPrimaryContainer else t.textPrimary,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = t.textSecondary.copy(alpha = 0.6f),
        ),
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(20.dp)); Spacer(Modifier.width(Space.sm)) }
        Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

@Composable
fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, color: Color = Ri.c.primary) {
    TextButton(onClick, modifier.heightIn(min = 48.dp), shape = Radius.md, colors = ButtonDefaults.textButtonColors(contentColor = color)) {
        if (icon != null) { Icon(icon, null, Modifier.size(20.dp)); Spacer(Modifier.width(Space.sm)) }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/** A quieter filled action: the second most important action in an area. */
@Composable
fun TonalButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true) {
    val t = Ri.c
    Button(
        onClick, modifier.heightIn(min = 48.dp), enabled = enabled, shape = Radius.md, contentPadding = ButtonPadding,
        colors = ButtonDefaults.buttonColors(containerColor = t.primaryContainer, contentColor = t.onPrimaryContainer),
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(20.dp)); Spacer(Modifier.width(Space.sm)) }
        Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

/** An action that deletes or resets something. Pair it with [ConfirmDialog] unless it can be undone. */
@Composable
fun DangerButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true) {
    val t = Ri.c
    OutlinedButton(
        onClick, modifier.heightIn(min = 48.dp), enabled = enabled, shape = Radius.md, contentPadding = ButtonPadding,
        border = BorderStroke(1.dp, if (enabled) t.danger else t.borderSubtle),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = t.danger, disabledContentColor = t.textSecondary.copy(alpha = 0.6f)),
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(20.dp)); Spacer(Modifier.width(Space.sm)) }
        Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

@Composable
fun Dot(color: Color, size: Dp = 8.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(color))
}

@Composable
fun RowScope.Grow() = Spacer(Modifier.weight(1f))

@Composable
fun EmptyNote(text: String) {
    Text(text, Modifier.fillMaxWidth().padding(Space.xl), style = MaterialTheme.typography.bodyMedium, color = Ri.c.textSecondary, textAlign = TextAlign.Center)
}

@Composable
fun LinkRow(title: String, subtitle: String?, icon: ImageVector, colors: Accent? = null, onClick: () -> Unit) {
    val t = Ri.c
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(role = Role.Button, onClick = onClick).padding(horizontal = Space.gutter, vertical = Space.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon, colors ?: t.green)
        Spacer(Modifier.width(Space.lg))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = t.textPrimary)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = t.textSecondary)
        }
        Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = t.textSecondary)
    }
}
