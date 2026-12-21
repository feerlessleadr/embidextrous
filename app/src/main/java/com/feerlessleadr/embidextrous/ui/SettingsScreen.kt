package com.feerlessleadr.embidextrous.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Link
import com.feerlessleadr.embidextrous.watching.TracearrConnectionForm
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.feerlessleadr.embidextrous.AppContainer
import com.feerlessleadr.embidextrous.BuildConfig
import com.feerlessleadr.embidextrous.data.AppProfile
import com.feerlessleadr.embidextrous.data.Density
import com.feerlessleadr.embidextrous.data.Profiles
import com.feerlessleadr.embidextrous.data.Swatch
import com.feerlessleadr.embidextrous.data.PluginHue
import com.feerlessleadr.embidextrous.data.Service
import androidx.compose.foundation.border
import androidx.compose.material3.TextButton
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.feerlessleadr.embidextrous.data.ThemeMode

/** One group of settings: a rounded card with an icon and a title. */
@Composable
private fun SettingsCard(title: String, icon: ImageVector, tint: Color, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconBadge(icon, tint, size = 40.dp)
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(container: AppContainer, onBackups: () -> Unit, onNotifications: () -> Unit) {
    val theme by container.settings.themeMode.collectAsStateWithLifecycle()
    val serviceColors by container.settings.serviceColors.collectAsStateWithLifecycle()
    val density by container.settings.density.collectAsStateWithLifecycle()
    val session by container.session.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingsCard("Account", Icons.Default.Person, MaterialTheme.colorScheme.primary) {
                Text(session?.userName.orEmpty(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Pill(
                    if (session?.isAdministrator == true) "Administrator: every tool" else "Regular account: Hall Monitor only",
                    if (session?.isAdministrator == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary,
                )
                Text(session?.serverUrl.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = container::signOut, modifier = Modifier.padding(top = 6.dp)) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Text("  Sign out")
                }
                Text(
                    "Signing out ends this session on the server and removes the access token from this phone. If the server cannot be reached, you can revoke this device in Emby (Dashboard, Devices).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SettingsCard("Appearance", Icons.Default.Palette, MaterialTheme.colorScheme.primary) {
                ThemeMode.entries.forEach { mode ->
                    Row(
                        Modifier.fillMaxWidth().clickable { container.settings.setThemeMode(mode) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = theme == mode, onClick = { container.settings.setThemeMode(mode) })
                        Text(mode.label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                Text("Colour for each part of the app", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Service.entries.forEach { service ->
                    val chosen = serviceColors[service] ?: service.default
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(service.label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                            if (serviceColors[service] != null) {
                                TextButton(onClick = { container.settings.setServiceColor(service, null) }) { Text("Reset") }
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            PluginHue.entries.forEach { hue ->
                                val roles = Palette.roles(hue, LocalDark.current)
                                Box(
                                    Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(roles.accent)
                                        .border(if (hue == chosen) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        .clickable { container.settings.setServiceColor(service, hue) }
                                        .semantics { contentDescription = "${service.label}: ${hue.label}" },
                                )
                            }
                        }
                    }
                }
            }

            if (session?.isAdministrator == true) {
                ProfileSection(container)
            }

            HallMonitorKeySection(container)
            SettingsCard("Tracearr", Icons.Default.Link, MaterialTheme.colorScheme.primary) {
                TracearrConnectionForm(container)
            }

            val profile by container.settings.profile.collectAsStateWithLifecycle()
            val customSmartLists by container.settings.customSmartLists.collectAsStateWithLifecycle()
            if (Profiles.showsSmartLists(profile, session?.isAdministrator == true, customSmartLists)) {
                SettingsCard("Smart Lists", Icons.AutoMirrored.Filled.PlaylistPlay, MaterialTheme.colorScheme.primary) {
                    Text("Size of the Smart Lists overview", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Density.entries.forEach { d ->
                        Row(Modifier.fillMaxWidth().clickable { container.settings.setDensity(d) }, verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = density == d, onClick = { container.settings.setDensity(d) })
                            Text(d.label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                    Row(Modifier.fillMaxWidth().clickable(onClick = onBackups).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                            Text("Smart list backups", style = MaterialTheme.typography.titleMedium)
                            Text("Back up, restore or save a copy of your smart lists. This is not a backup of the app or of Emby itself.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null)
                    }
                }
            }

            Card(Modifier.fillMaxWidth().clickable(onClick = onNotifications), shape = RoundedCornerShape(24.dp)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Default.Notifications, MaterialTheme.colorScheme.primary, size = 40.dp)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text("Notifications", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Choose which alerts each service sends to this phone, and when.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null)
                }
            }

            SettingsCard("About", Icons.Default.Info, MaterialTheme.colorScheme.primary) {
                Text("Embidextrous ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "Watch-time limits and smart lists for your Emby server, from one app. Open source (MIT): github.com/feerlessleadr/embidextrous",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** One colour of the palette: a filled circle with a check when chosen. */
@Composable
fun SwatchDot(swatch: Swatch, selected: Boolean, onClick: () -> Unit, size: androidx.compose.ui.unit.Dp = 40.dp) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(swatch.dotColor())
            .let { if (selected) it.then(Modifier.padding(0.dp)) else it }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Icon(Icons.Default.Check, contentDescription = "${swatch.label}, selected", tint = Color.White, modifier = Modifier.size(size * 0.55f))
    }
}

/** How this phone uses the app: which tabs and Home cards it shows. Not a lock: it can be changed here at any time. */
@Composable
private fun ProfileSection(container: AppContainer) {
    val profile by container.settings.profile.collectAsStateWithLifecycle()
    val customSmartLists by container.settings.customSmartLists.collectAsStateWithLifecycle()
    SettingsCard("How this phone uses the app", Icons.Default.PhoneAndroid, MaterialTheme.colorScheme.primary) {
        AppProfile.entries.forEach { p ->
            Row(Modifier.fillMaxWidth().clickable { container.settings.setProfile(p) }, verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = profile == p, onClick = { container.settings.setProfile(p) })
                Column(Modifier.padding(vertical = 4.dp)) {
                    Text(p.label, style = MaterialTheme.typography.bodyLarge)
                    Text(p.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (profile == AppProfile.Custom) {
            SettingRow(
                title = "Show the Smart Lists tab",
                subtitle = "Needs an Emby administrator account.",
                checked = customSmartLists,
                onChange = container.settings::setCustomSmartLists,
            )
        }
    }
}

/** The Hall Monitor plugin's key: shown as "set" or "not set"; a new one can be entered or the key removed. */
@Composable
private fun HallMonitorKeySection(container: AppContainer) {
    val key by container.pluginKey.collectAsStateWithLifecycle()
    var text by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    SettingsCard("Hall Monitor", Icons.Default.Timer, MaterialTheme.colorScheme.primary) {
        Text(
            if (key == null) "Not set. Paste the key from the plugin page (External API tab)." else "Key is set (stored encrypted on this phone).",
            style = MaterialTheme.typography.bodyMedium,
        )
        androidx.compose.material3.OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text(if (key == null) "Hall Monitor key" else "Replace the key") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            androidx.compose.material3.Button(onClick = { container.setPluginKey(text); text = "" }, enabled = text.isNotBlank()) { Text("Save key") }
            if (key != null) OutlinedButton(onClick = { container.setPluginKey("") }) { Text("Remove key") }
        }

        val hideNames by container.settings.widgetHideNames.collectAsStateWithLifecycle()
        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
        SettingRow(
            title = "Hide names on the widget",
            subtitle = "The home-screen widget shows \"User 1\", \"User 2\" instead of names, in case others can see your home screen.",
            checked = hideNames,
            onChange = container.settings::setWidgetHideNames,
        )
    }
}

@Composable
private fun SettingRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
