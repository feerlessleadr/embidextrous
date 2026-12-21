package com.feerlessleadr.embidextrous.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.feerlessleadr.embidextrous.data.HpGate
import com.feerlessleadr.embidextrous.data.INFINITY
import com.feerlessleadr.embidextrous.data.LmGate
import com.feerlessleadr.embidextrous.data.Service
import com.feerlessleadr.embidextrous.data.SuspendText
import com.feerlessleadr.embidextrous.data.UserCard
import com.feerlessleadr.embidextrous.data.friendlyWhen
import com.feerlessleadr.embidextrous.data.usersNow
import com.feerlessleadr.embidextrous.hallpass.HallPassViewModel
import com.feerlessleadr.embidextrous.labelmaker.LabelMakerViewModel
import com.feerlessleadr.embidextrous.watching.HallMonitorViewModel
import java.time.Instant

/**
 * The right-hand flyout, "Right now": what is happening or needs a quick action, whichever screen is open. It lists situations (who needs you, who is
 * watching, whose limit is off) and hides a section that has nothing to say. It never prints "not connected": a service that is not installed is left
 * out, and one that does not answer says so with a Retry. Opening a service's own screen is done by [onOpen] (group, tab), then [close] shuts the panel.
 */
@Composable
fun LivePanel(
    watchVm: HallMonitorViewModel,
    labelMakerVm: LabelMakerViewModel?,
    hallPassVm: HallPassViewModel?,
    onOpen: (group: String, tab: String) -> Unit,
    close: () -> Unit,
) {
    DisposableEffect(watchVm) {
        watchVm.acquire()
        onDispose { watchVm.release() }
    }
    val watch by watchVm.state.collectAsStateWithLifecycle()
    val nowMs = System.currentTimeMillis()
    val now = Instant.ofEpochMilli(nowMs)
    val users = usersNow(watch.cards, nowMs)
    val lm = labelMakerVm?.let { it.state.collectAsStateWithLifecycle().value }
    val hp = hallPassVm?.let { it.state.collectAsStateWithLifecycle().value }
    val open: (String, String) -> Unit = { group, tab -> close(); onOpen(group, tab) }

    // What waits for a person in the music tools. Only a service that is installed and answered is mentioned.
    val lmStatus = lm?.takeIf { it.gate is LmGate.Ready }?.status
    val lmReview = lmStatus?.count("NeedsReview") ?: 0
    val lmFailed = lmStatus?.count("Failed") ?: 0
    val lmSilent = lm?.gate is LmGate.Unreachable
    val hpReview = hp?.takeIf { it.gate is HpGate.Ready }?.status?.count("Review") ?: 0
    val hpSilent = hp?.gate is HpGate.Unreachable
    val needsYouElsewhere = lmReview > 0 || lmFailed > 0 || lmSilent || hpReview > 0 || hpSilent || (lmStatus?.musicBrainzTrouble == true)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!watch.loaded) {
            PanelSection("Hall Monitor", Service.Watching) {
                Text(when (watch.link) { com.feerlessleadr.embidextrous.watching.Link.NEEDS_KEY -> "Needs the Hall Monitor key. Add it in Settings."; com.feerlessleadr.embidextrous.watching.Link.OFFLINE -> "Can't reach Hall Monitor."; com.feerlessleadr.embidextrous.watching.Link.KEY_REFUSED -> "Hall Monitor refused the key."; else -> "Looking…" }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        if (users.usedUp.isNotEmpty() || users.timedOut.isNotEmpty() || needsYouElsewhere) {
            PanelSection("Needs you", Service.Watching) {
                users.usedUp.forEach { card ->
                    UserRow(card, "No time left") {
                        FilledTonalButton(onClick = { watchVm.extend(card.status, 15) }, contentPadding = PaddingValues(horizontal = 12.dp)) { Text("+15") }
                        if (card.status.supportsSuspend) {
                            OutlinedButton(onClick = { watchVm.suspendLimits(card.status) }, contentPadding = PaddingValues(horizontal = 10.dp)) { Text("Limit off") }
                        }
                    }
                }
                users.timedOut.forEach { card ->
                    val end = card.status.activeTimeOutEnd(now)
                    UserRow(card, if (end != null) "Timed out until ${friendlyWhen(end, now)}" else "Timed out") {
                        OutlinedButton(onClick = { watchVm.clearTimeOut(card.status) }, contentPadding = PaddingValues(horizontal = 10.dp)) { Text("End") }
                    }
                }
                if (lmReview > 0) NeedRow("Label Maker", "$lmReview ${if (lmReview == 1) "album" else "albums"} to review", Service.LabelMaker) { open("library", "labelmaker") }
                if (lmFailed > 0) NeedRow("Label Maker", "$lmFailed ${if (lmFailed == 1) "album" else "albums"} failed", Service.LabelMaker) { open("library", "labelmaker") }
                if (lmStatus?.musicBrainzTrouble == true) NeedRow("Label Maker", "MusicBrainz is having trouble", Service.LabelMaker) { open("library", "labelmaker") }
                if (lmSilent) RetryRow("Label Maker is not answering") { labelMakerVm?.load() }
                if (hpReview > 0) NeedRow("Hall Pass", "$hpReview ${if (hpReview == 1) "track" else "tracks"} to review", Service.HallPass) { open("library", "hallpass") }
                if (hpSilent) RetryRow("Hall Pass is not answering") { hallPassVm?.load() }
            }
        }

        if (users.playing.isNotEmpty()) {
            PanelSection("Playing now", Service.Watching) {
                users.playing.forEach { card ->
                    val title = card.status.nowPlaying?.itemName.orEmpty()
                    UserRow(card, (if (card.paused) "Paused" else "Watching") + if (title.isNotEmpty()) " · $title" else "") {
                        if (card.status.enabled && card.remainingNow(nowMs) >= 0 && users.limitOff.none { it.status.userId == card.status.userId }) {
                            FilledTonalButton(onClick = { watchVm.extend(card.status, 15) }, contentPadding = PaddingValues(horizontal = 12.dp)) { Text("+15") }
                        }
                    }
                }
            }
        }

        if (users.limitOff.isNotEmpty()) {
            PanelSection("Limits off today", Service.Watching) {
                users.limitOff.forEach { card ->
                    var confirm by remember { mutableStateOf(false) }
                    if (confirm) {
                        AlertDialog(
                            onDismissRequest = { confirm = false },
                            title = { Text("Turn limit back on?") },
                            text = { Text(SuspendText.confirmOn(card.status.username)) },
                            confirmButton = { TextButton(onClick = { confirm = false; watchVm.resumeLimits(card.status) }) { Text("Turn on") } },
                            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } },
                        )
                    }
                    val end = card.status.suspendedUntil(now)
                    UserRow(card, "$INFINITY until ${end?.let { friendlyWhen(it, now) }.orEmpty()}") {
                        OutlinedButton(
                            onClick = { if (card.remainingNow(nowMs) <= 0.0) confirm = true else watchVm.resumeLimits(card.status) },
                            contentPadding = PaddingValues(horizontal = 10.dp),
                        ) { Text("Turn on") }
                    }
                }
            }
        }

        // The music tools' own status, only when the plugin is installed and answered.
        if (labelMakerVm != null && lmStatus != null) {
            PanelSection("Label Maker", Service.LabelMaker) {
                Text(
                    (if (lmStatus.paused) "Paused" else "Running") + (if (lmStatus.dryRun) " · dry run" else ""),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { labelMakerVm.checkNow() }) { Text("Check inbox") }
                    OutlinedButton(onClick = { labelMakerVm.setPaused(!lmStatus.paused) }) { Text(if (lmStatus.paused) "Resume" else "Pause") }
                }
            }
        }

        if (watch.loaded && users.isEmpty && !needsYouElsewhere && lmStatus == null) {
            Text("Nothing needs you.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp))
        }
    }
}

@Composable
private fun UserRow(card: UserCard, line: String, actions: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            Text(card.status.username, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        actions()
    }
}

@Composable
private fun NeedRow(name: String, line: String, service: Service, onOpen: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = serviceRoles(service).accent)
            Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        OutlinedButton(onClick = onOpen, contentPadding = PaddingValues(horizontal = 12.dp)) { Text("Open") }
    }
}

@Composable
private fun RetryRow(line: String, onRetry: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(line, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        OutlinedButton(onClick = onRetry, contentPadding = PaddingValues(horizontal = 12.dp)) { Text("Retry") }
    }
}

@Composable
private fun PanelSection(title: String, service: Service, body: @Composable () -> Unit) {
    val roles = serviceRoles(service)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title.uppercase(), style = MaterialTheme.typography.labelMedium, color = roles.accent, fontWeight = FontWeight.Bold)
            body()
        }
    }
}
