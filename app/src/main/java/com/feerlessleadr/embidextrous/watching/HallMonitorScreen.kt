package com.feerlessleadr.embidextrous.watching

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import com.feerlessleadr.embidextrous.home.okColor
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.feerlessleadr.embidextrous.data.MAX_MINUTES
import com.feerlessleadr.embidextrous.data.INFINITY
import com.feerlessleadr.embidextrous.data.LimitKind
import com.feerlessleadr.embidextrous.data.SuspendText
import com.feerlessleadr.embidextrous.data.limitView
import com.feerlessleadr.embidextrous.data.UserCard
import com.feerlessleadr.embidextrous.data.UserStatus
import com.feerlessleadr.embidextrous.data.WatchText
import com.feerlessleadr.embidextrous.home.HomeCardShape
import com.feerlessleadr.embidextrous.ui.HairlineCard
import com.feerlessleadr.embidextrous.home.TimeRing
import com.feerlessleadr.embidextrous.ui.Brand
import com.feerlessleadr.embidextrous.ui.IconBadge
import com.feerlessleadr.embidextrous.ui.Pill
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private const val STEP_MINUTES = 30
private const val RESUME_MINUTES = 30

private sealed interface WatchDialog {
    data class TimeOut(val user: UserStatus) : WatchDialog
    data class Reset(val user: UserStatus) : WatchDialog
    data class Stop(val user: UserStatus, val title: String) : WatchDialog
    data class ResumeLimits(val user: UserStatus) : WatchDialog
    data object Bedtime : WatchDialog
    data object EndTimeOuts : WatchDialog
}

@Composable
fun HallMonitorScreen(vm: HallMonitorViewModel) {
    HallMonitorTheme { HallMonitorContent(vm) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HallMonitorContent(vm: HallMonitorViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val toast = com.feerlessleadr.embidextrous.ui.rememberToastState()
    val notes by vm.notes.collectAsStateWithLifecycle()
    var dialog by remember { mutableStateOf<WatchDialog?>(null) }

    // Live data only flows while the screen is visible.
    LifecycleStartEffect(vm) {
        vm.acquire()
        onStopOrDispose { vm.release() }
    }
    LaunchedEffect(vm) {
        vm.events.collect { event -> toast.show(event.message, event.isError) }
    }

    // One clock for every card: the countdowns and positions move between updates without asking the server.
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(1000)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = {
                Column {
                    if (!com.feerlessleadr.embidextrous.ui.LocalInTabbedGroup.current) Text("Hall Monitor")
                    Text(subtitle(state, now), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            })
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            com.feerlessleadr.embidextrous.ui.ToastHost(toast, Modifier.align(Alignment.BottomCenter).zIndex(1f))
            if (state.link == Link.NEEDS_KEY) {
                KeyPrompt(onSave = vm::savePluginKey)
            } else {
                Column(Modifier.fillMaxSize()) {
                    ConnectionBanner(state)
                    PullToRefreshBox(isRefreshing = false, onRefresh = vm::refresh, modifier = Modifier.fillMaxSize()) {
                        if (state.loaded && state.cards.isEmpty()) {
                            EmptyHint()
                        } else {
                            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
                                val instant = java.time.Instant.ofEpochMilli(now)
                                val bedtimeUsers = HomeModel.bedtimeCandidates(state.cards)
                                val timedOutCards = HomeModel.timedOut(state.cards, instant)
                                if (bedtimeUsers.isNotEmpty() || timedOutCards.isNotEmpty() || notes[EVERYONE] != null) {
                                    item(key = "everyone") {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text("Everyone", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            val everyoneNote = notes[EVERYONE]
                                            if (everyoneNote != null) {
                                                NoteLine(everyoneNote, onUndo = { vm.undo(EVERYONE) })
                                            } else {
                                                if (bedtimeUsers.isNotEmpty()) androidx.compose.material3.OutlinedButton(onClick = { dialog = WatchDialog.Bedtime }) { Text("Bedtime\u2026") }
                                                if (timedOutCards.isNotEmpty()) androidx.compose.material3.OutlinedButton(onClick = { dialog = WatchDialog.EndTimeOuts }) { Text("End all time-outs") }
                                            }
                                        }
                                    }
                                }
                                items(state.cards, key = { it.status.userId }) { card ->
                                    UserCardView(
                                        card = card,
                                        nowMs = now,
                                        loadAvatar = vm::avatar,
                                        loadPoster = vm::poster,
                                        onAdd = { vm.extend(card.status, STEP_MINUTES) },
                                        onTakeAway = { vm.takeAway(card.status, STEP_MINUTES, card.remainingNow(now)) },
                                        onTimeOut = { dialog = WatchDialog.TimeOut(card.status) },
                                        onEndTimeOut = { vm.clearTimeOut(card.status) },
                                        onResume = { vm.resume(card.status, RESUME_MINUTES) },
                                        onReset = { dialog = WatchDialog.Reset(card.status) },
                                        onStop = { dialog = WatchDialog.Stop(card.status, card.status.nowPlaying?.itemName.orEmpty()) },
                                        onSuspend = { vm.suspendLimits(card.status) },
                                        note = notes[card.status.userId],
                                        onUndo = { vm.undo(card.status.userId) },
                                        onResumeLimits = { if (card.remainingNow(now) <= 0.0) dialog = WatchDialog.ResumeLimits(card.status) else vm.resumeLimits(card.status) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    when (val d = dialog) {
        is WatchDialog.TimeOut -> MinutesDialog(
            title = "Time out ${d.user.username}",
            message = "Playback stops right away and is blocked for this many minutes.",
            initial = 15,
            confirm = "Time out",
            onDismiss = { dialog = null },
            onChosen = { minutes -> dialog = null; vm.timeOut(d.user, minutes) },
        )
        is WatchDialog.Reset -> ConfirmDialog(
            title = if (d.user.reportsWatchedTotals) "Fresh day for ${d.user.username}?" else "Reset ${d.user.username}'s time?",
            message = if (d.user.reportsWatchedTotals) "Gives ${d.user.username} a fresh day: today's time used and any extra time added today go back to zero. The totals watched this week, month and year are kept." else "The time used (day, week, month and year) and any extra time go back to zero.",
            confirm = if (d.user.reportsWatchedTotals) "Fresh day" else "Reset",
            onDismiss = { dialog = null },
            onConfirm = { dialog = null; vm.resetTime(d.user) },
        )
        is WatchDialog.Stop -> ConfirmDialog(
            title = "Stop ${d.user.username}'s stream?",
            message = "This stops \"${d.title.ifEmpty { "the stream" }}\" now. It does not block them from starting it again.",
            confirm = "Stop",
            onDismiss = { dialog = null },
            onConfirm = { dialog = null; vm.stopStream(d.user) },
        )
        is WatchDialog.ResumeLimits -> ConfirmDialog(
            title = "Turn ${d.user.username}'s limit back on?",
            message = SuspendText.confirmOn(d.user.username),
            confirm = "Turn back on",
            onDismiss = { dialog = null },
            onConfirm = { dialog = null; vm.resumeLimits(d.user) },
        )
        WatchDialog.Bedtime -> BedtimeDialog(
            candidates = HomeModel.bedtimeCandidates(state.cards),
            onDismiss = { dialog = null },
            onStart = { users, minutes -> dialog = null; vm.bedtime(users, minutes) },
        )
        WatchDialog.EndTimeOuts -> {
            val timedOutNow = HomeModel.timedOut(state.cards, java.time.Instant.ofEpochMilli(now))
            ConfirmDialog(
                title = "End all time-outs?",
                message = "Lets " + timedOutNow.joinToString(", ") { it.status.username } + " watch again right away.",
                confirm = "End time-outs",
                onDismiss = { dialog = null },
                onConfirm = { dialog = null; vm.endAllTimeOuts(timedOutNow.map { it.status }) },
            )
        }
        null -> Unit
    }
}

internal fun subtitle(state: WatchState, nowMs: Long): String = when (state.link) {
    Link.LIVE -> "● Updating live"
    Link.CONNECTING -> "Connecting…"
    Link.NEEDS_KEY -> "Needs the Hall Monitor key"
    Link.KEY_REFUSED -> "Key refused by the plugin"
    else -> if (state.lastDataMs <= 0) "No data yet" else {
        val seconds = maxOf(0, (nowMs - state.lastDataMs) / 1000)
        "Updated " + (if (seconds < 60) "$seconds s" else "${seconds / 60} min") + " ago"
    }
}

@Composable
private fun ConnectionBanner(state: WatchState) {
    when (state.link) {
        Link.POLLING -> Banner("Live updates are not connected, so the app checks every 20 seconds. ${state.detail}", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
        Link.OFFLINE -> Banner((state.detail.ifEmpty { "Can't reach the server." }) + " Retrying…", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
        Link.KEY_REFUSED -> Banner(state.detail, MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
        else -> Unit
    }
}

@Composable
internal fun Banner(text: String, background: Color, content: Color) {
    Surface(color = background, modifier = Modifier.fillMaxWidth()) {
        Text(text, color = content, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
    }
}

@Composable
private fun EmptyHint() {
    Column(Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
        IconBadge(Icons.Default.Group, MaterialTheme.colorScheme.primary, size = 88.dp)
        Text("No limited users yet", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            "Add users on the Hall Monitor plugin page in the Emby dashboard, and they will show up here.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
private fun KeyPrompt(onSave: (String) -> Unit) {
    var key by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        IconBadge(Icons.Default.Key, MaterialTheme.colorScheme.primary, size = 88.dp)
        Text("Enter the Hall Monitor key", style = MaterialTheme.typography.titleLarge)
        Text(
            "On the plugin page in the Emby dashboard, open the External API tab, tick Enable Public API, generate a key and save. " +
                "Then paste the key here. It is stored encrypted on this phone.",
            style = MaterialTheme.typography.bodyMedium,
        )
        OutlinedTextField(
            value = key,
            onValueChange = { key = it },
            label = { Text("Hall Monitor key") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
        )
        Button(onClick = { onSave(key) }, enabled = key.isNotBlank()) { Text("Save") }
    }
}

@Composable
private fun UserCardView(
    card: UserCard,
    nowMs: Long,
    loadAvatar: suspend (String) -> Bitmap?,
    loadPoster: suspend (String) -> Bitmap?,
    onAdd: () -> Unit,
    onTakeAway: () -> Unit,
    onTimeOut: () -> Unit,
    onEndTimeOut: () -> Unit,
    onResume: () -> Unit,
    onReset: () -> Unit,
    onStop: () -> Unit,
    onSuspend: () -> Unit,
    onResumeLimits: () -> Unit,
    note: CardNote?,
    onUndo: () -> Unit,
) {
    val status = card.status
    val now = Instant.ofEpochMilli(nowMs)
    val timeoutEnd = status.activeTimeOutEnd(now)
    val reason = status.block(now)
    val remaining = card.remainingNow(nowMs)
    val view = limitView(status, remaining, now)
    val suspendedEnd = view.offUntil
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val ok = if (dark) Color(0xFF81C784) else Color(0xFF2E7D32)
    val warn = if (dark) Color(0xFFFFB74D) else Color(0xFF9A5B00)
    val bad = MaterialTheme.colorScheme.error

    val (chipText, chipColor) = when {
        !status.enabled -> "Limit switched off" to MaterialTheme.colorScheme.onSurfaceVariant
        timeoutEnd != null -> "Timed out until ${DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withZone(ZoneId.systemDefault()).format(timeoutEnd)}" to bad
        reason == "TimeLimitExceeded" && suspendedEnd == null -> "Limit reached (${status.periodLabel})" to bad
        reason == "OutsideTimeWindow" -> "Outside allowed hours" to warn
        card.paused -> "Paused" to warn
        card.playing -> "Watching now" to ok
        else -> "Not watching" to MaterialTheme.colorScheme.onSurfaceVariant
    }

    val limited = status.enabled && remaining >= 0
    val allowedSeconds = status.allowedSeconds
    val ringFraction = if (!limited || suspendedEnd != null) 1f else if (allowedSeconds > 0) (remaining / allowedSeconds).toFloat() else 0f
    val ringColor = when {
        suspendedEnd != null -> MaterialTheme.colorScheme.primary
        !limited -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        remaining <= 0 -> bad
        remaining < 300 -> warn
        else -> ok
    }

    HairlineCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TimeRing(ringFraction, ringColor) { Avatar(status.userId, status.username, loadAvatar) }
                Column(Modifier.weight(1f).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(status.username, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Pill(chipText, chipColor)
                }
                var menuOpen by remember { mutableStateOf(false) }
                Box {
                    IconButton(onClick = { menuOpen = true }) { Icon(Icons.Default.MoreVert, contentDescription = "More actions") }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(text = { Text("Time out…") }, onClick = { menuOpen = false; onTimeOut() })
                        if (timeoutEnd != null) DropdownMenuItem(text = { Text("End time-out") }, onClick = { menuOpen = false; onEndTimeOut() })
                        DropdownMenuItem(text = { Text(if (status.reportsWatchedTotals) "Reset today's time…" else "Reset time used…") }, onClick = { menuOpen = false; onReset() })
                        if (status.supportsSuspend && status.enabled) {
                            if (suspendedEnd != null) DropdownMenuItem(text = { Text("Turn limit back on") }, onClick = { menuOpen = false; onResumeLimits() })
                            else DropdownMenuItem(text = { Text("Turn off limit for today") }, onClick = { menuOpen = false; onSuspend() })
                        }
                    }
                }
            }

            // Time left and the bar under it.
            when {
                !status.enabled -> {
                    Text("Limit is off", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Switched off on the plugin page.", style = MaterialTheme.typography.bodySmall)
                }
                suspendedEnd != null -> {
                    Text("$INFINITY  No limit today", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    LinearProgressIndicator(progress = { 1f }, modifier = Modifier.fillMaxWidth())
                    Text(SuspendText.chip(suspendedEnd, now), style = MaterialTheme.typography.bodyMedium)
                    if (remaining >= 0 && status.allowedSeconds > 0) Text(
                        "Used ${WatchText.duration(maxOf(0.0, status.allowedSeconds - remaining))} of ${WatchText.duration(status.allowedSeconds)} ${WatchText.periodPhrase(status.periodLabel)}, not enforced today",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                remaining < 0 -> {
                    Text("No time limit", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Watched today: ${WatchText.duration(status.secondsWatchedDaily)}", style = MaterialTheme.typography.bodySmall)
                }
                else -> {
                    val allowed = status.allowedSeconds
                    val used = maxOf(0.0, allowed - remaining)
                    Text(
                        if (remaining <= 0) "No time left" else "${WatchText.durationLeft(remaining)} left",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (remaining <= 0) bad else if (remaining < 300) warn else MaterialTheme.colorScheme.onSurface,
                    )
                    LinearProgressIndicator(progress = { if (allowed > 0) (used / allowed).toFloat().coerceIn(0f, 1f) else 1f }, modifier = Modifier.fillMaxWidth())
                    Text(
                        "Used ${WatchText.duration(used)} of ${WatchText.duration(allowed)} ${WatchText.periodPhrase(status.periodLabel)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (status.reportsWatchedTotals) {
                Text(
                    "Watched: today ${WatchText.total(status.watchedTodaySeconds ?: 0.0)} · week ${WatchText.total(status.watchedWeekSeconds ?: 0.0)} · month ${WatchText.total(status.watchedMonthSeconds ?: 0.0)} · year ${WatchText.total(status.watchedYearSeconds ?: 0.0)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // What they are watching.

            status.nowPlaying?.let { np ->
                val position = card.positionTicksNow(nowMs).let { if (np.runTimeTicks > 0) minOf(it, np.runTimeTicks) else it }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Poster(np.itemId, np.itemName, loadPoster, square = np.itemType == "Audio" || np.itemType == "AudioBook")
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(np.itemName.ifEmpty { "Playing" }, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                        Text(
                            WatchText.clock(position) + (if (np.runTimeTicks > 0) " / " + WatchText.clock(np.runTimeTicks) else "") + (if (np.isPaused) "  (paused)" else ""),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        if (np.runTimeTicks > 0) LinearProgressIndicator(progress = { (position.toFloat() / np.runTimeTicks).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                        Text("${np.client.ifEmpty { "Unknown" }} · ${np.deviceName.ifEmpty { "Device" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (note != null && !status.enabled) NoteRow(note, onUndo)
            if (status.enabled) {
                if (note != null) NoteRow(note, onUndo) else Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    FilledTonalButton(onClick = onAdd, modifier = Modifier.weight(1f)) { Text("+$STEP_MINUTES min") }
                    // Takes time away: 30 minutes, or everything that is left when less than 30 minutes remain. Needs a limit to take time from.
                    OutlinedButton(onClick = onTakeAway, enabled = remaining > 0.0, modifier = Modifier.weight(1f)) { Text("-$STEP_MINUTES min") }
                }
                if (status.supportsSuspend) {
                    when (view.kind) {
                        LimitKind.UsedUp -> Button(onClick = onSuspend, modifier = Modifier.fillMaxWidth()) { Text("Turn off limit for today") }
                        LimitKind.LimitOff -> Button(onClick = onResumeLimits, modifier = Modifier.fillMaxWidth()) { Text("Turn limit back on") }
                        else -> Unit
                    }
                }
            }
            // Stopping a stream is the action you reach for when something is playing that should not be, so it is a button, not a menu item.
            if (card.playing) {
                OutlinedButton(onClick = onStop, modifier = Modifier.fillMaxWidth()) { Text("Stop stream") }
            }
            if (timeoutEnd != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = onResume, modifier = Modifier.weight(1f)) { Text("End time-out + $RESUME_MINUTES") }
                    OutlinedButton(onClick = onEndTimeOut, modifier = Modifier.weight(1f)) { Text("End time-out") }
                }
            }
        }
    }
}

/** The user's profile picture in a circle; the first letter of the name stands in until it is loaded or when there is none. */
@Composable
internal fun Avatar(userId: String, name: String, load: suspend (String) -> Bitmap?) {
    val picture by produceState<Bitmap?>(null, userId) { value = load(userId) }
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(44.dp)) {
        val bitmap = picture
        if (bitmap != null) {
            Image(bitmap = bitmap.asImageBitmap(), contentDescription = "Profile picture of $name", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Box(contentAlignment = Alignment.Center) {
                Text(name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
    }
}

/** The poster of what is being watched; nothing is drawn (and no space taken) when the item has no picture. */
@Composable
internal fun Poster(itemId: String, name: String, load: suspend (String) -> Bitmap?, square: Boolean = false) {
    if (itemId.isEmpty()) return
    val picture by produceState<Bitmap?>(null, itemId) { value = load(itemId) }
    val bitmap = picture ?: return
    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = "Poster of $name",
        contentScale = ContentScale.Crop,
        modifier = Modifier.size(width = 56.dp, height = if (square) 56.dp else 84.dp).clip(RoundedCornerShape(8.dp)),
    )
}

/** A small dialog asking for a number of minutes (1 to 43200). */
@Composable
internal fun MinutesDialog(title: String, message: String, initial: Int, confirm: String, onDismiss: () -> Unit, onChosen: (Int) -> Unit) {
    var text by remember { mutableStateOf(initial.toString()) }
    val minutes = parseMinutes(text)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(message)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.filter(Char::isDigit).take(5) },
                    label = { Text("Minutes") },
                    singleLine = true,
                    isError = minutes == null,
                    supportingText = { if (minutes == null) Text("Enter 1 to $MAX_MINUTES") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
        },
        confirmButton = { TextButton(onClick = { minutes?.let(onChosen) }, enabled = minutes != null) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
internal fun ConfirmDialog(title: String, message: String, confirm: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Minutes from typed text: 1..43200, or null when it is not a usable number. */
internal fun parseMinutes(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it in 1..MAX_MINUTES }

/** What the last action did, in the place of the +/- buttons: a green message and, where the action can be undone, an Undo button. Nothing floats over the card. */
@Composable
private fun NoteRow(note: CardNote, onUndo: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Surface(shape = RoundedCornerShape(50), color = okColor().copy(alpha = 0.16f), modifier = Modifier.weight(1f).heightIn(min = 40.dp)) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text("\u2713 ${note.text}", color = okColor(), fontWeight = FontWeight.Medium, maxLines = 2)
            }
        }
        if (note.undo != null) OutlinedButton(onClick = onUndo, modifier = Modifier.weight(1f)) { Text("Undo") }
    }
}

/** The same note in the Everyone row. */
@Composable
private fun RowScope.NoteLine(note: CardNote, onUndo: () -> Unit) {
    Text("\u2713 ${note.text}", color = okColor(), fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
    if (note.undo != null) androidx.compose.material3.TextButton(onClick = onUndo) { Text("Undo") }
}
