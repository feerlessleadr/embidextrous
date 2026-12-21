package com.feerlessleadr.embidextrous

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Schedule
import com.feerlessleadr.embidextrous.data.AppProfile
import com.feerlessleadr.embidextrous.data.Profiles
import com.feerlessleadr.embidextrous.data.Session
import com.feerlessleadr.embidextrous.home.AdminHomeViewModel
import com.feerlessleadr.embidextrous.server.PluginManagerTab
import com.feerlessleadr.embidextrous.hallpass.HallPassTab
import com.feerlessleadr.embidextrous.hallpass.HallPassViewModel
import com.feerlessleadr.embidextrous.labelmaker.LabelMakerTab
import com.feerlessleadr.embidextrous.labelmaker.LabelMakerViewModel
import com.feerlessleadr.embidextrous.server.PluginManagerViewModel
import com.feerlessleadr.embidextrous.ui.ComingSoon
import com.feerlessleadr.embidextrous.ui.GroupTabs
import com.feerlessleadr.embidextrous.ui.AppShell
import com.feerlessleadr.embidextrous.ui.DrawerItem
import com.feerlessleadr.embidextrous.ui.LivePanel
import com.feerlessleadr.embidextrous.ui.RightNowViewModel
import com.feerlessleadr.embidextrous.ui.LocalInTabbedGroup
import com.feerlessleadr.embidextrous.ui.SectionTheme
import com.feerlessleadr.embidextrous.data.Service
import com.feerlessleadr.embidextrous.ui.SubTab
import com.feerlessleadr.embidextrous.ui.ProfileChoiceScreen
import com.feerlessleadr.embidextrous.ui.BackupsScreen
import com.feerlessleadr.embidextrous.ui.EmbidextrousTheme
import com.feerlessleadr.embidextrous.ui.DarkBackdrops
import com.feerlessleadr.embidextrous.ui.ListsScreen
import com.feerlessleadr.embidextrous.ui.ListsViewModel
import com.feerlessleadr.embidextrous.ui.SettingsScreen
import com.feerlessleadr.embidextrous.ui.NotificationsScreen
import com.feerlessleadr.embidextrous.ui.NotificationServiceScreen
import com.feerlessleadr.embidextrous.notifications.NotifService
import com.feerlessleadr.embidextrous.notifications.NotifPoster
import com.feerlessleadr.embidextrous.ui.SignInScreen
import com.feerlessleadr.embidextrous.ui.SignInViewModel
import com.feerlessleadr.embidextrous.ui.editor.EditorScreen
import com.feerlessleadr.embidextrous.ui.editor.EditorViewModel
import com.feerlessleadr.embidextrous.ui.useDarkTheme
import com.feerlessleadr.embidextrous.watching.AlertService
import com.feerlessleadr.embidextrous.watching.HallMonitorScreen
import com.feerlessleadr.embidextrous.watching.HallMonitorTheme
import com.feerlessleadr.embidextrous.watching.HallMonitorViewModel
import com.feerlessleadr.embidextrous.watching.TracearrTab
import com.feerlessleadr.embidextrous.watching.TracearrViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        (application as App).container.openRequest.value = intent.getStringExtra(NotifPoster.EXTRA_OPEN)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as App).container
        // Start (or stop) the optional background alerts to match the setting; the app is in front here, so Android allows it.
        AlertService.sync(this)
        container.openRequest.value = intent?.getStringExtra(NotifPoster.EXTRA_OPEN)
        setContent {
            val mode by container.settings.themeMode.collectAsStateWithLifecycle()
            val serviceColors by container.settings.serviceColors.collectAsStateWithLifecycle()
            val dark = useDarkTheme(mode)
            // Keep the status and navigation bar icons readable when the chosen theme differs from the phone's.
            val onDarkScreen = DarkBackdrops.count > 0
            LaunchedEffect(dark, onDarkScreen) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark || onDarkScreen }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            EmbidextrousTheme(mode, serviceColors) {
                Root(container)
            }
        }
    }
}

@Composable
private fun Root(container: AppContainer) {
    val session by container.session.collectAsStateWithLifecycle()
    val current = session
    if (current == null) {
        val vm: SignInViewModel = viewModel(factory = viewModelFactory { initializer { SignInViewModel(container) } })
        SignInScreen(vm)
    } else {
        val profile by container.settings.profile.collectAsStateWithLifecycle()
        if (profile == null && current.isAdministrator) {
            // An administrator account is asked once how this phone uses the app (the partner's phone may share the same account).
            ProfileChoiceScreen(onChosen = { chosen, smartLists ->
                container.settings.setCustomSmartLists(smartLists)
                container.settings.setProfile(chosen)
            })
        } else {
            // A regular account can only use Hall Monitor, so there is nothing to ask.
            if (profile == null) LaunchedEffect(Unit) { container.settings.setProfile(AppProfile.Parent) }
            SignedIn(container, current)
        }
    }
}


private const val ROUTE_WATCHING = "watching"
private const val ROUTE_TRACEARR = "tracearr"
private const val ROUTE_SMARTLISTS = "smartlists"
private const val ROUTE_LABELMAKER = "labelmaker"
private const val ROUTE_HALLPASS = "hallpass"
private const val ROUTE_PLUGINS = "plugins"
private const val ROUTE_SETTINGS = "settings"

/** Which tool a (group, tab) link from the live panel, a notification or a widget means in the v2 menu. Null when that tool is not shown to this account. */
private fun routeFor(group: String, tab: String, smartLists: Boolean, adminCards: Boolean): String? = when {
    group == "watching" && tab == "tracearr" -> ROUTE_TRACEARR
    group == "watching" -> ROUTE_WATCHING
    group == "library" && tab == "hallpass" -> if (smartLists) ROUTE_HALLPASS else null
    group == "library" && tab == "labelmaker" -> if (smartLists) ROUTE_LABELMAKER else null
    group == "library" -> if (smartLists) ROUTE_SMARTLISTS else null
    group == "server" -> if (adminCards) ROUTE_PLUGINS else null
    else -> null
}

private val TOOL_ROUTES = setOf(ROUTE_WATCHING, ROUTE_TRACEARR, ROUTE_SMARTLISTS, ROUTE_LABELMAKER, ROUTE_HALLPASS, ROUTE_PLUGINS, ROUTE_SETTINGS)

@Composable
private fun SignedIn(container: AppContainer, session: Session) {
    // A new set of view models per signed-in session, so signing in as someone else never shows the previous data.
    val token = session.token
    val nav = rememberNavController()
    val listsVm: ListsViewModel = viewModel(key = "lists-$token", factory = viewModelFactory { initializer { ListsViewModel(container) } })
    val watchVm: HallMonitorViewModel = viewModel(key = "watching-$token", factory = viewModelFactory { initializer { HallMonitorViewModel(container) } })
    val adminVm: AdminHomeViewModel = viewModel(key = "admin-$token", factory = viewModelFactory { initializer { AdminHomeViewModel(container) } })
    val pluginVm: PluginManagerViewModel = viewModel(key = "plugins-$token", factory = viewModelFactory { initializer { PluginManagerViewModel(container) } })
    val tracearrVm: TracearrViewModel = viewModel(key = "tracearr-$token", factory = viewModelFactory { initializer { TracearrViewModel(container) } })
    val hallPassVm: HallPassViewModel = viewModel(key = "hallpass-$token", factory = viewModelFactory { initializer { HallPassViewModel(container) } })
    val labelMakerVm: LabelMakerViewModel = viewModel(key = "labelmaker-$token", factory = viewModelFactory { initializer { LabelMakerViewModel(container) } })
    val rightNowVm: RightNowViewModel = viewModel(key = "rightnow-$token", factory = viewModelFactory { initializer { RightNowViewModel(container) } })

    // The tools follow the phone's profile; Smart Lists, Label Maker and Hall Pass also need an administrator account (the plugins demand one).
    val profile by container.settings.profile.collectAsStateWithLifecycle()
    val customSmartLists by container.settings.customSmartLists.collectAsStateWithLifecycle()
    val smartLists = Profiles.showsSmartLists(profile, session.isAdministrator, customSmartLists)
    val adminCards = Profiles.showsAdminCards(profile, session.isAdministrator, customSmartLists)
    // The music tools are read once the person is signed in (not when their screen is opened), so the Right now panel always knows their state.
    LaunchedEffect(token, smartLists) {
        if (smartLists) {
            labelMakerVm.load()
            hallPassVm.load()
        }
    }
    LaunchedEffect(token, smartLists) { if (smartLists) labelMakerVm.live() }
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val goTo: (String) -> Unit = { target ->
        nav.navigate(target) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    val goToLink: (String, String) -> Unit = { group, tab -> routeFor(group, tab, smartLists, adminCards)?.let(goTo) }

    val openRequest by container.openRequest.collectAsStateWithLifecycle()
    LaunchedEffect(openRequest) {
        val request = openRequest ?: return@LaunchedEffect
        val (group, tab) = request.split("/").let { it.getOrNull(0).orEmpty() to it.getOrNull(1).orEmpty() }
        goToLink(group, tab)
        container.openRequest.value = null
    }

    val title = when (route) {
        ROUTE_WATCHING -> "Hall Monitor"
        ROUTE_TRACEARR -> "Tracearr"
        ROUTE_SMARTLISTS -> "Smart Lists"
        ROUTE_LABELMAKER -> "Label Maker"
        ROUTE_HALLPASS -> "Hall Pass"
        ROUTE_PLUGINS -> "Plugins"
        ROUTE_SETTINGS -> "Settings"
        else -> ""
    }
    // One flat list of tools: no headings, nothing inside anything else (docs/redesign-v2.md).
    val drawerItems = buildList {
        add(DrawerItem("Hall Monitor", Icons.Filled.Visibility, Service.Watching, route == ROUTE_WATCHING) { goTo(ROUTE_WATCHING) })
        add(DrawerItem("Tracearr", Icons.Filled.Insights, Service.Watching, route == ROUTE_TRACEARR) { goTo(ROUTE_TRACEARR) })
        if (smartLists) {
            add(DrawerItem("Smart Lists", Icons.Filled.VideoLibrary, Service.Watching, route == ROUTE_SMARTLISTS) { goTo(ROUTE_SMARTLISTS) })
            add(DrawerItem("Label Maker", Icons.Filled.Sell, Service.Watching, route == ROUTE_LABELMAKER) { goTo(ROUTE_LABELMAKER) })
            add(DrawerItem("Hall Pass", Icons.Filled.Timer, Service.Watching, route == ROUTE_HALLPASS) { goTo(ROUTE_HALLPASS) })
        }
        if (adminCards) add(DrawerItem("Plugins", Icons.Filled.Extension, Service.Watching, route == ROUTE_PLUGINS) { goTo(ROUTE_PLUGINS) })
    }
    SectionTheme(Service.Watching) {
    AppShell(
        title = title,
        showTopBar = route in TOOL_ROUTES,
        drawerItems = drawerItems,
        userLine = session.userName,
        onSettings = { goTo(ROUTE_SETTINGS) },
        settingsSelected = route == ROUTE_SETTINGS,
        panel = { close ->
            LivePanel(
                watchVm,
                rightNowVm,
                if (smartLists) labelMakerVm else null,
                if (smartLists) hallPassVm else null,
                onOpen = goToLink,
                close = close,
            )
        },
    ) { padding ->
        // The screens inside a tool leave their own title out: the top bar already names the tool.
        val tool: @Composable (@Composable () -> Unit) -> Unit = { content ->
            androidx.compose.runtime.CompositionLocalProvider(LocalInTabbedGroup provides true) { content() }
        }
        NavHost(
            navController = nav,
            startDestination = ROUTE_WATCHING,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            composable(ROUTE_WATCHING) { tool { HallMonitorScreen(watchVm) } }
            composable(ROUTE_TRACEARR) { tool { TracearrTab(tracearrVm, container) } }
            composable(ROUTE_SMARTLISTS) {
                if (!smartLists) {
                    NotForRegularAccounts()
                } else {
                    tool {
                        SmartListsTab(container) {
                            ListsScreen(
                                vm = listsVm,
                                container = container,
                                onNew = { nav.navigate("editor/new") },
                                onEdit = { id -> nav.navigate("editor/$id") },
                                onDuplicate = { id -> nav.navigate("editor/copy-$id") },
                            )
                        }
                    }
                }
            }
            composable(ROUTE_LABELMAKER) { if (smartLists) tool { LabelMakerTab(labelMakerVm) } else NotForRegularAccounts() }
            composable(ROUTE_HALLPASS) { if (smartLists) tool { HallPassTab(hallPassVm) } else NotForRegularAccounts() }
            composable(ROUTE_PLUGINS) { tool { PluginManagerTab(pluginVm, adminVm) } }
            composable("editor/{id}") { backEntry ->
                val raw = backEntry.arguments?.getString("id").orEmpty()
                // "copy-<id>" starts a new list from an existing one; "new" starts from a template; anything else edits that list.
                val copyOf = raw.removePrefix("copy-").takeIf { raw.startsWith("copy-") }
                val id = raw.takeIf { it != "new" && copyOf == null }
                val vm: EditorViewModel = viewModel(
                    key = "editor-$token-$raw",
                    factory = viewModelFactory { initializer { EditorViewModel(container, id, copyOf) } },
                )
                EditorScreen(vm, onClose = { nav.popBackStack() })
            }
            composable(ROUTE_SETTINGS) {
                SettingsScreen(container, onBackups = { nav.navigate("backups") }, onNotifications = { nav.navigate("notifications") })
            }
            composable("notifications") {
                NotificationsScreen(container, onBack = { nav.popBackStack() }, onService = { nav.navigate("notifications/${it.name}") })
            }
            composable("notifications/{service}") { backEntry ->
                val service = NotifService.fromName(backEntry.arguments?.getString("service"))
                if (service == null) nav.popBackStack() else NotificationServiceScreen(container, service, onBack = { nav.popBackStack() })
            }
            composable("backups") {
                BackupsScreen(container, onBack = { nav.popBackStack() })
            }
        }
    }
    }
}

/** Shows [content] when the SmartLists plugin is usable, and otherwise says what is wrong, with a way to look again. */
@Composable
private fun SmartListsTab(container: AppContainer, content: @Composable () -> Unit) {
    val problem by container.smartListsProblem.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val message = problem
    if (message == null) {
        content()
    } else {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Smart Lists is not available", style = MaterialTheme.typography.titleLarge)
            Text(message, style = MaterialTheme.typography.bodyMedium)
            Button(onClick = { scope.launch { container.checkSmartLists() } }) { Text("Check again") }
        }
    }
}

@Composable
private fun NotForRegularAccounts() {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text("Smart Lists need an Emby administrator account.", style = MaterialTheme.typography.bodyLarge)
    }
}
