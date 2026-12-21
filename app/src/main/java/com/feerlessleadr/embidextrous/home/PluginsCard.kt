package com.feerlessleadr.embidextrous.home

import android.text.format.DateUtils
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.feerlessleadr.embidextrous.data.PluginChecks
import com.feerlessleadr.embidextrous.ui.IconBadge
import com.feerlessleadr.embidextrous.ui.HairlineCard
import com.feerlessleadr.embidextrous.ui.Pill

/** A card with an icon header. [onClick] makes the whole header a way into the matching screen. */
@Composable
private fun AdminCard(title: String, icon: ImageVector, onClick: (() -> Unit)? = null, trailing: @Composable () -> Unit = {}, content: @Composable () -> Unit) {
    HairlineCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                Modifier.fillMaxWidth().let { if (onClick != null) it.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick) else it },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IconBadge(icon, MaterialTheme.colorScheme.primary, size = 44.dp)
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                trailing()
                if (onClick != null) Icon(Icons.Default.ChevronRight, contentDescription = "Open", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            content()
        }
    }
}

/** A number with a caption and a small icon, in a soft rounded tile. Tiles sit side by side in a row. */
/** One line: a small coloured icon, a title and, under it, an optional explanation. */
@Composable
private fun StatusRow(icon: ImageVector, tint: Color, title: String, subtitle: String? = null, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        IconBadge(icon, tint, size = 34.dp)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing()
    }
}

/** Names for a sentence: the first few, then "and N more". */
private fun names(list: List<String>, max: Int = 3): String =
    if (list.size <= max) list.joinToString(", ") else list.take(max).joinToString(", ") + " and ${list.size - max} more"


/** Installed plugins: the two this app works with, whether Emby's catalog has updates, and the full list on request. */
@Composable
fun PluginsCard(vm: AdminHomeViewModel, onOpen: (() -> Unit)? = null) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snapshot = state.snapshot
    val warn = warnColor()
    val ok = okColor()
    var showAll by remember { mutableStateOf(false) }
    val plugins = snapshot?.plugins
    // Quiet when all is well: the full list lives in Server > Plugins.
    if (plugins != null && !PluginChecks.needsAttention(snapshot)) return
    AdminCard("Plugins", Icons.Default.Extension, onClick = onOpen, trailing = { if (plugins != null) Pill("${plugins.size} installed", MaterialTheme.colorScheme.primary) }) {
        if (plugins == null) {
            Text(if (state.loading) "Loading…" else "Could not read the plugins.", color = if (state.loading) MaterialTheme.colorScheme.onSurfaceVariant else warn)
        } else {
            when (val verdict = PluginChecks.hallMonitor(plugins)) {
                PluginChecks.Verdict.Missing -> StatusRow(Icons.Default.Timer, warn, "Hall Monitor", "Not installed") { Pill("Missing", warn) }
                is PluginChecks.Verdict.TooOld -> StatusRow(Icons.Default.Timer, warn, "Hall Monitor plugin ${verdict.version}", "This app needs ${PluginChecks.HALL_MONITOR_MIN} or newer") { Pill("Update", warn) }
                is PluginChecks.Verdict.Fine -> StatusRow(Icons.Default.Timer, ok, "Hall Monitor ${verdict.version}", "Works with this app") { Pill("OK", ok) }
            }
            val smart = PluginChecks.smartLists(plugins)
            if (smart == null) StatusRow(Icons.AutoMirrored.Filled.PlaylistPlay, warn, "SmartLists", "Not installed") { Pill("Missing", warn) }
            else StatusRow(Icons.AutoMirrored.Filled.PlaylistPlay, ok, "Smart Lists plugin ${smart.version}", "Works with this app") { Pill("OK", ok) }
            snapshot.pluginUpdates?.let { updates ->
                if (updates.isEmpty()) StatusRow(Icons.Default.SystemUpdate, ok, "No updates in Emby's catalog")
                else StatusRow(Icons.Default.SystemUpdate, warn, "${updates.size} update${if (updates.size == 1) "" else "s"} in Emby's catalog", names(updates))
            }
            GithubLine(snapshot.github)
            TextButton(onClick = { showAll = !showAll }) { Text(if (showAll) "Hide the list" else "Show all ${plugins.size} plugins") }
            if (showAll) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (p in plugins) {
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)).padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                                Text(p.name.take(1).uppercase(), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                            Text(p.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(p.version, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

/** The GitHub plugins line of the Plugins card: their update numbers when the plugin manager is usable, otherwise why not. */
@Composable
private fun GithubLine(github: com.feerlessleadr.embidextrous.data.GithubSummary?) {
    val ok = okColor()
    val warn = warnColor()
    val gate = github?.gate
    val status = github?.status
    when {
        github == null -> Unit
        gate is com.feerlessleadr.embidextrous.data.GhrpiGate.Ready && status != null -> when {
            status.counts.failed > 0 -> StatusRow(Icons.Default.Warning, warn, "${status.counts.failed} GitHub plugin${if (status.counts.failed == 1) "" else "s"} failed to check", "Open the Plugins screen for the reason.")
            status.updatesReady > 0 -> StatusRow(Icons.Default.SystemUpdate, warn, "${status.updatesReady} GitHub plugin update${if (status.updatesReady == 1) "" else "s"} ready", "Open the Plugins screen to update.")
            status.counts.total == 0 -> StatusRow(Icons.Default.SystemUpdate, MaterialTheme.colorScheme.primary, "No GitHub plugins added yet")
            else -> StatusRow(Icons.Default.SystemUpdate, ok, "GitHub plugins are all current", "${status.counts.total} checked.")
        }
        gate is com.feerlessleadr.embidextrous.data.GhrpiGate.Off -> StatusRow(Icons.Default.SystemUpdate, MaterialTheme.colorScheme.onSurfaceVariant, "GitHub plugin updates are not checked", "Switch on the phone API in the GitHub Repo Plugin Install plugin's settings.")
        gate is com.feerlessleadr.embidextrous.data.GhrpiGate.NotInstalled -> Text("Plugins installed from GitHub are not checked here: the GitHub Repo Plugin Install plugin is not on this server.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        else -> Text("GitHub plugin updates could not be checked right now.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
