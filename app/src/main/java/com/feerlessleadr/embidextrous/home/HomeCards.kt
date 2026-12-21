package com.feerlessleadr.embidextrous.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.feerlessleadr.embidextrous.data.INFINITY
import com.feerlessleadr.embidextrous.data.UserCard
import com.feerlessleadr.embidextrous.data.friendlyWhen
import com.feerlessleadr.embidextrous.data.limitView
import com.feerlessleadr.embidextrous.data.UserStatus
import com.feerlessleadr.embidextrous.data.WatchText
import com.feerlessleadr.embidextrous.ui.Brand
import com.feerlessleadr.embidextrous.ui.IconBadge
import com.feerlessleadr.embidextrous.ui.accentOnDark
import com.feerlessleadr.embidextrous.ui.HairlineCard
import com.feerlessleadr.embidextrous.ui.tintedSurface
import com.feerlessleadr.embidextrous.ui.onAccent
import com.feerlessleadr.embidextrous.ui.Pill
import com.feerlessleadr.embidextrous.watching.Attention
import com.feerlessleadr.embidextrous.watching.Avatar
import com.feerlessleadr.embidextrous.watching.Poster
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

internal val HomeCardShape = RoundedCornerShape(14.dp)
private const val QUICK_ADD = 30

/** "Good morning", "Good afternoon" or "Good evening" for a local hour (0 to 23). */
object Greeting {
    fun forHour(hour: Int): String = when (hour) {
        in 5..11 -> "Good morning"
        in 12..17 -> "Good afternoon"
        else -> "Good evening"
    }
}

@Composable
internal fun okColor(): Color = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color(0xFF81C784) else Color(0xFF2E7D32)

@Composable
internal fun warnColor(): Color = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color(0xFFFFB74D) else Color(0xFF9A5B00)

/** A heading above a group of cards, with a small icon. */
@Composable
internal fun SectionTitle(text: String, icon: ImageVector? = null) {
    Row(Modifier.padding(start = 6.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (icon != null) Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** The big card at the top: "All good", or what needs attention, each with the one action that helps. */
@Composable
internal fun StatusCard(attention: List<Attention>, watchingCount: Int, loaded: Boolean, onAdd: (UserStatus) -> Unit, onOpenSettings: () -> Unit, onSuspend: (UserStatus) -> Unit = {}) {
    val greeting = remember { Greeting.forHour(LocalTime.now().hour) }
    val accent = accentOnDark()
    Box(
        Modifier
            .fillMaxWidth()
            .tintedSurface(RoundedCornerShape(20.dp))
            .drawBehind {
                drawCircle(accent.copy(alpha = 0.13f), radius = size.height * 0.9f, center = Offset(size.width * 0.95f, size.height * 0.1f))
                drawCircle(accent.copy(alpha = 0.07f), radius = size.height * 0.6f, center = Offset(size.width * 0.80f, size.height * 0.95f))
            },
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(greeting, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
            if (attention.isEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    IconBadge(Icons.Default.CheckCircle, Brand.Mint, size = 52.dp)
                    Column {
                        Text(if (loaded) "All good" else "Checking…", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(
                            when {
                                !loaded -> "Loading the latest from the server."
                                watchingCount == 0 -> "Nobody is watching right now."
                                watchingCount == 1 -> "One person is watching."
                                else -> "$watchingCount people are watching."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                        )
                    }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    IconBadge(Icons.Default.Warning, Brand.Amber, size = 52.dp)
                    Text(
                        if (attention.size == 1) "1 thing needs attention" else "${attention.size} things need attention",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                for (item in attention) AttentionRow(item, onAdd, onOpenSettings, onSuspend)
            }
        }
    }
}

@Composable
private fun AttentionRow(item: Attention, onAdd: (UserStatus) -> Unit, onOpenSettings: () -> Unit, onSuspend: (UserStatus) -> Unit) {
    val accent = accentOnDark()
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.1f)).padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val text = when (item) {
            Attention.NeedsKey -> "The Hall Monitor key is not set on this phone."
            is Attention.KeyRefused -> item.detail
            is Attention.Offline -> item.detail.ifEmpty { "Can't reach the server." } + " Retrying…"
            is Attention.AtLimit -> "${item.user.username} reached their ${item.user.periodLabel} limit."
        }
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.weight(1f))
        val colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent(accent))
        when (item) {
            Attention.NeedsKey, is Attention.KeyRefused -> Button(onClick = onOpenSettings, colors = colors) { Text("Settings", fontWeight = FontWeight.Bold) }
            is Attention.AtLimit -> {
                if (item.user.supportsSuspend) OutlinedButton(onClick = { onSuspend(item.user) }) { Text("Limit off", color = MaterialTheme.colorScheme.onPrimaryContainer) }
                Button(onClick = { onAdd(item.user) }, colors = colors) { Text("+$QUICK_ADD min", fontWeight = FontWeight.Bold) }
            }
            is Attention.Offline -> Unit
        }
    }
}

/** A progress ring (the logo's rings, one per child) around [content]: the coloured arc is the time left. */
@Composable
internal fun TimeRing(fraction: Float, color: Color, content: @Composable () -> Unit) {
    val animated by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(700), label = "ring")
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    Box(
        Modifier.size(62.dp).drawBehind {
            val stroke = 5.dp.toPx()
            val topLeft = Offset(stroke / 2, stroke / 2)
            val arc = Size(size.width - stroke, size.height - stroke)
            drawArc(track, 0f, 360f, false, topLeft = topLeft, size = arc, style = Stroke(stroke))
            if (animated > 0f) drawArc(color, -90f, 360f * animated, false, topLeft = topLeft, size = arc, style = Stroke(stroke, cap = StrokeCap.Round))
        },
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** One row per limited user: picture in a ring of time left, name and state, time left, this week's total. Tapping opens the full card. */
@Composable
internal fun KidsCard(
    cards: List<UserCard>,
    nowMs: Long,
    loadAvatar: suspend (String) -> android.graphics.Bitmap?,
    onOpen: () -> Unit,
    onAdd: (UserStatus) -> Unit,
    onStop: (UserStatus, String) -> Unit,
) {
    val now = Instant.ofEpochMilli(nowMs)
    val ok = okColor()
    val warn = warnColor()
    val bad = MaterialTheme.colorScheme.error
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    HairlineCard(Modifier.fillMaxWidth().clickable(onClick = onOpen)) {
        Column(Modifier.padding(vertical = 6.dp)) {
            cards.forEachIndexed { index, card ->
                val s = card.status
                val timeout = s.activeTimeOutEnd(now)
                val remaining = card.remainingNow(nowMs)
                val reason = s.block(now)
                val off = limitView(s, remaining, now).offUntil
                val (state, stateColor) = when {
                    !s.enabled -> "Limit switched off" to quiet
                    timeout != null -> "Timed out until ${DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withZone(ZoneId.systemDefault()).format(timeout)}" to bad
                    reason == "TimeLimitExceeded" && off == null -> "Limit reached" to bad
                    reason == "OutsideTimeWindow" -> "Outside allowed hours" to warn
                    card.paused -> "Paused" to warn
                    card.playing -> "Watching now" to ok
                    else -> "Not watching" to quiet
                }
                val limited = s.enabled && remaining >= 0
                val allowed = s.allowedSeconds
                val fraction = if (!limited || off != null) 1f else if (allowed > 0) (remaining / allowed).toFloat() else 0f
                val ringColor = when {
                    off != null -> MaterialTheme.colorScheme.primary
                    !limited -> quiet.copy(alpha = 0.45f)
                    remaining <= 0 -> bad
                    remaining < 300 -> warn
                    else -> ok
                }
                Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    TimeRing(fraction, ringColor) { Avatar(s.userId, s.username, loadAvatar) }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(s.username, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Pill(state, stateColor)
                        if (s.reportsWatchedTotals) {
                            Text("Watched today ${WatchText.total(s.watchedTodaySeconds ?: 0.0)} · week ${WatchText.total(s.watchedWeekSeconds ?: 0.0)}", style = MaterialTheme.typography.bodySmall, color = quiet)
                            Text("month ${WatchText.total(s.watchedMonthSeconds ?: 0.0)} · year ${WatchText.total(s.watchedYearSeconds ?: 0.0)}", style = MaterialTheme.typography.bodySmall, color = quiet)
                        } else if (s.secondsWatchedWeekly > 0) {
                            Text("This week: ${WatchText.duration(s.secondsWatchedWeekly)}", style = MaterialTheme.typography.bodySmall, color = quiet)
                        }
                        val np = s.nowPlaying
                        if (card.playing && np != null) Text("\u25B6 ${np.itemName.ifEmpty { "Playing" }}", style = MaterialTheme.typography.bodySmall, color = ok, maxLines = 1)
                        if ((s.enabled && limited && off == null) || card.playing) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (s.enabled && limited && off == null) FilledTonalButton(onClick = { onAdd(s) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp)) { Text("+$QUICK_ADD min") }
                                if (card.playing) OutlinedButton(onClick = { onStop(s, np?.itemName.orEmpty()) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp)) { Text("Stop") }
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        if (off != null) {
                            Text(INFINITY, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text("until ${friendlyWhen(off, now)}", style = MaterialTheme.typography.bodySmall, color = quiet)
                        } else if (!limited) {
                            Text("No limit", style = MaterialTheme.typography.bodyMedium, color = quiet)
                        } else {
                            Text(
                                if (remaining <= 0) "0 min" else WatchText.durationLeft(remaining),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (remaining <= 0) bad else if (remaining < 300) warn else MaterialTheme.colorScheme.onSurface,
                            )
                            Text("left", style = MaterialTheme.typography.bodySmall, color = quiet)
                        }
                    }
                }
                if (index < cards.lastIndex) HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            }
        }
    }
}

/** Icons for the section headings used by the screen. */
internal object HomeIcons {
    val Watching = Icons.Default.PlayCircle
    val Kids = Icons.Default.Group
}

/** Label Maker on Home: only when it has something to say (albums to review, failed albums, or paused). Otherwise it stays out of the way. */
@Composable
fun LabelMakerCard(vm: com.feerlessleadr.embidextrous.labelmaker.LabelMakerViewModel, onOpen: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val status = state.takeIf { it.gate is com.feerlessleadr.embidextrous.data.LmGate.Ready }?.status ?: return
    val review = status.count("NeedsReview")
    val failed = status.count("Failed")
    if (review == 0 && failed == 0 && !status.paused && !status.musicBrainzTrouble) return
    HairlineCard(Modifier.fillMaxWidth().clickable(onClick = onOpen)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Label Maker", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (review > 0) Text("$review ${if (review == 1) "album" else "albums"} to review")
            if (failed > 0) Text("$failed ${if (failed == 1) "album" else "albums"} failed", color = MaterialTheme.colorScheme.error)
            if (status.musicBrainzTrouble) Text("MusicBrainz is having trouble", color = warnColor())
            if (status.paused) Text("Paused", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
