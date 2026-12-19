package com.feerlessleadr.embidextrous.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.feerlessleadr.embidextrous.data.Service

/** A card with a hairline border and 14dp corners (the Sightline look): the base of everything on a screen. */
@Composable
fun HairlineCard(modifier: Modifier = Modifier, border: BorderStroke? = null, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = border ?: BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        content = content,
    )
}

/** The rounded, tinted header at the top of a section (the Downbeat look): a big round icon, a title and a line under it. */
@Composable
fun ScreenHeader(service: Service, icon: ImageVector, title: String, subtitle: String? = null, modifier: Modifier = Modifier) {
    val roles = serviceRoles(service)
    Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = roles.container) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(roles.accent), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = roles.onAccent)
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = roles.onContainer)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = roles.onContainer)
            }
        }
    }
}

/** A card that says which plugin it comes from (the nzb360 "From <plugin>" look): a tinted strip on top, then the content. */
@Composable
fun SourceCard(service: Service, icon: ImageVector, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val roles = serviceRoles(service)
    HairlineCard(modifier.fillMaxWidth()) {
        Column {
            Row(
                Modifier.fillMaxWidth().background(roles.container).padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(icon, contentDescription = null, tint = roles.onContainer, modifier = Modifier.size(16.dp))
                Text("From ${service.label}", style = MaterialTheme.typography.labelMedium, color = roles.onContainer, fontWeight = FontWeight.SemiBold)
            }
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
        }
    }
}

/** A big number with a small label under it. */
@Composable
fun StatTile(value: String, label: String, service: Service, modifier: Modifier = Modifier) {
    val roles = serviceRoles(service)
    HairlineCard(modifier) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = roles.accent)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** A small rounded label ("Ready", "Paused"). */
@Composable
fun Pill(text: String, service: Service, modifier: Modifier = Modifier) {
    val roles = serviceRoles(service)
    Box(modifier.clip(RoundedCornerShape(50)).background(roles.container).padding(horizontal = 10.dp, vertical = 4.dp)) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = roles.onContainer, fontWeight = FontWeight.SemiBold)
    }
}

/** A ring that fills as [fraction] goes from 0 to 1, with [label] in the middle. */
@Composable
fun ProgressRing(fraction: Float, label: String, service: Service, size: Dp = 72.dp, modifier: Modifier = Modifier) {
    val roles = serviceRoles(service)
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val stroke = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
            val inset = stroke.width / 2
            val arc = Size(this.size.width - stroke.width, this.size.height - stroke.width)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arc, style = stroke)
            drawArc(roles.accent, -90f, 360f * fraction.coerceIn(0f, 1f), false, Offset(inset, inset), arc, style = stroke)
        }
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}

/** The tinted, rounded surface of a header card: the section's soft container colour (the Downbeat look). */
@Composable
fun Modifier.tintedSurface(shape: androidx.compose.ui.graphics.Shape): Modifier =
    clip(shape).background(MaterialTheme.colorScheme.primaryContainer)

/** The plain themed background used by the sign-in and first-run screens (replaces the old near-black backdrop). */
@Composable
fun PlainBackdrop(modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) {
    Box(modifier.background(MaterialTheme.colorScheme.background), content = content)
}
