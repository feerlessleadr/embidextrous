package com.feerlessleadr.embidextrous.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.feerlessleadr.embidextrous.data.Service
import com.feerlessleadr.embidextrous.labelmaker.LabelMakerViewModel
import com.feerlessleadr.embidextrous.watching.HallMonitorViewModel

/** The right-hand flyout: what is happening right now, with the quick actions, whichever screen is open. */
@Composable
fun LivePanel(watchVm: HallMonitorViewModel, labelMakerVm: LabelMakerViewModel?) {
    DisposableEffect(watchVm) {
        watchVm.acquire()
        onDispose { watchVm.release() }
    }
    val watch by watchVm.state.collectAsStateWithLifecycle()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PanelSection("Hall Monitor", Service.Watching) {
            if (!watch.loaded) {
                Text("Looking…", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else if (watch.cards.isEmpty()) {
                Text("No one is being limited.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                watch.cards.forEach { card ->
                    val left = card.remainingNow(System.currentTimeMillis())
                    val suspended = card.status.limitsSuspended(java.time.Instant.now())
                    var confirm by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
                    if (confirm) {
                        androidx.compose.material3.AlertDialog(
                            onDismissRequest = { confirm = false },
                            title = { Text(if (suspended) "Turn limit back on?" else "Turn off limit for today?") },
                            text = { Text(if (suspended) com.feerlessleadr.embidextrous.data.SuspendText.confirmOn(card.status.username) else com.feerlessleadr.embidextrous.data.SuspendText.confirmOff(card.status.username)) },
                            confirmButton = {
                                androidx.compose.material3.TextButton(onClick = {
                                    confirm = false
                                    if (suspended) watchVm.resumeLimits(card.status) else watchVm.suspendLimits(card.status)
                                }) { Text(if (suspended) "Turn on" else "Turn off") }
                            },
                            dismissButton = { androidx.compose.material3.TextButton(onClick = { confirm = false }) { Text("Cancel") } },
                        )
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(card.status.username, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                when {
                                    left < 0 -> "No limit"
                                    suspended -> "Limit off today"
                                    else -> "${(left / 60).toInt()} min left" + if (card.playing) " · watching" else ""
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (card.status.supportsSuspend && card.status.enabled) {
                            androidx.compose.material3.OutlinedButton(onClick = { confirm = true }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp)) { Text(if (suspended) "Limit on" else "Limit off") }
                        }
                        if (left >= 0) {
                            FilledTonalButton(onClick = { watchVm.extend(card.status, 15) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp)) { Text("+15") }
                        }
                    }
                }
            }
        }
        if (labelMakerVm != null) {
            val lm by labelMakerVm.state.collectAsStateWithLifecycle()
            val status = lm.status
            PanelSection("Label Maker", Service.LabelMaker) {
                if (status == null) {
                    Text("Not connected.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text(
                        (if (status.paused) "Paused" else "Running") + (if (status.dryRun) " · dry run" else ""),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "${status.count("NeedsReview")} to review · ${status.count("Ready")} ready",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = { labelMakerVm.checkNow() }) { Text("Check inbox") }
                        OutlinedButton(onClick = { labelMakerVm.setPaused(!status.paused) }) { Text(if (status.paused) "Resume" else "Pause") }
                    }
                }
            }
        }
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
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title.uppercase(), style = MaterialTheme.typography.labelMedium, color = roles.accent, fontWeight = FontWeight.Bold)
            body()
        }
    }
}
