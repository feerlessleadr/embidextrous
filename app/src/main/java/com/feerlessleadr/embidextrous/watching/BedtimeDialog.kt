package com.feerlessleadr.embidextrous.watching

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.feerlessleadr.embidextrous.data.UserStatus
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

internal enum class BedtimeChoice { OneHour, UntilMorning }

@Composable
internal fun BedtimeDialog(candidates: List<UserStatus>, onDismiss: () -> Unit, onStart: (List<UserStatus>, Int) -> Unit) {
    val opened = remember { ZonedDateTime.now() }
    var selected by remember { mutableStateOf(candidates.map { it.userId }.toSet()) }
    var choice by remember { mutableStateOf(BedtimeChoice.OneHour) }
    val untilMorning = Bedtime.minutesUntilNext(Bedtime.WAKE_HOUR, opened)
    val minutes = if (choice == BedtimeChoice.OneHour) Bedtime.ONE_HOUR_MINUTES else untilMorning
    val ends = Bedtime.endsAt(minutes, opened)
    val endsText = DateTimeFormatter.ofPattern("EEE").format(ends) + " " + DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).format(ends)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bedtime") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Who?", style = MaterialTheme.typography.titleSmall)
                for (user in candidates) {
                    Row(Modifier.fillMaxWidth().clickable { selected = if (user.userId in selected) selected - user.userId else selected + user.userId }, verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = user.userId in selected, onCheckedChange = { selected = if (it) selected + user.userId else selected - user.userId })
                        Text(user.username, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                Text("For how long?", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
                Row(Modifier.fillMaxWidth().clickable { choice = BedtimeChoice.OneHour }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = choice == BedtimeChoice.OneHour, onClick = { choice = BedtimeChoice.OneHour })
                    Text("1 hour", style = MaterialTheme.typography.bodyLarge)
                }
                Row(Modifier.fillMaxWidth().clickable { choice = BedtimeChoice.UntilMorning }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = choice == BedtimeChoice.UntilMorning, onClick = { choice = BedtimeChoice.UntilMorning })
                    Text("Until 6:00 AM", style = MaterialTheme.typography.bodyLarge)
                }
                Text(
                    "Playback stops right away and stays blocked until $endsText.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onStart(candidates.filter { it.userId in selected }, minutes) }, enabled = selected.isNotEmpty()) { Text("Start bedtime") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
