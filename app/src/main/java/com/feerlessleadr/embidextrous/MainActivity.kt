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
import com.feerlessleadr.embidextrous.home.AdminHome
import com.feerlessleadr.embidextrous.home.AdminHomeViewModel
import com.feerlessleadr.embidextrous.home.CustomiseHomeScreen
import com.feerlessleadr.embidextrous.home.HomeScreen
import com.feerlessleadr.embidextrous.server.ActivityScreen
import com.feerlessleadr.embidextrous.server.DevicesScreen
import com.feerlessleadr.embidextrous.server.LibrariesScreen
import com.feerlessleadr.embidextrous.server.LiveScreen
import com.feerlessleadr.embidextrous.server.PluginManagerTab
import com.feerlessleadr.embidextrous.hallpass.HallPassTab
import com.feerlessleadr.embidextrous.hallpass.HallPassViewModel
import com.feerlessleadr.embidextrous.labelmaker.LabelMakerTab
import com.feerlessleadr.embidextrous.labelmaker.LabelMakerViewModel
import com.feerlessleadr.embidextrous.server.PluginManagerViewModel
import com.feerlessleadr.embidextrous.server.PluginsTab
import com.feerlessleadr.embidextrous.server.ServerHeader
import com.feerlessleadr.embidextrous.server.ServerToolsViewModel
import com.feerlessleadr.embidextrous.server.TasksScreen
import com.feerlessleadr.embidextrous.ui.ComingSoon
import com.feerlessleadr.embidextrous.ui.GroupTabs
import com.feerlessleadr.embidextrous.ui.AppShell
import com.feerlessleadr.embidextrous.ui.DrawerItem
import com.feerlessleadr.embidextrous.ui.LivePanel
import com.feerlessleadr.embidextrous.ui.NavTab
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


private const val ROUTE_HOME = "home"
private const val ROUTE_WATCHING = "watching"
private const val ROUTE_LIBRARY = "library"
private const val ROUTE_SERVER = "server"
private const val ROUTE_SETTINGS = "settings"

@Composable
private fun SignedIn(container: AppContainer, session: Session) {
    // A new set of view models per signed-in session, so signing in as someone else never shows the previous data.
    val token = session.token
    val nav = rememberNavController()
    val listsVm: ListsViewModel = viewModel(key = "lists-$token", factory = viewModelFactory { initializer { ListsViewModel(container) } })
    val watchVm: HallMonitorViewModel = viewModel(key = "watching-$token", factory = viewModelFactory { initializer { HallMonitorViewModel(container) } })
    val adminVm: AdminHomeViewModel = viewModel(key = "admin-$token", factory = viewModelFactory { initializer { AdminHomeViewModel(container) } })
    val toolsVm: ServerToolsViewModel = viewModel(key = "tools-$token", factory = viewModelFactory { initializer { ServerToolsViewModel(container) } })
    val pluginVm: PluginManagerViewModel = viewModel(key = "plugins-$token", factory = viewModelFactory { initializer { PluginManagerViewModel(container) } })
    val tracearrVm: TracearrViewModel = viewModel(key = "tracearr-$token", factory = viewModelFactory { initializer { TracearrViewModel(container) } })
    val hallPassVm: HallPassViewModel = viewModel(key = "hallpass-$token", factory = viewModelFactory { initializer { HallPassViewModel(container) } })
    val labelMakerVm: LabelMakerViewModel = viewModel(key = "labelmaker-$token", factory = viewModelFactory { initializer { LabelMakerViewModel(container) } })

    // The tabs follow the phone's profile; Smart Lists also needs an administrator account (the SmartLists plugin demands one).
    val profile by container.settings.profile.collectAsStateWithLifecycle()
    val customSmartLists by container.settings.customSmartLists.collectAsStateWithLifecycle()
    val smartLists = Profiles.showsSmartLists(profile, session.isAdministrator, customSmartLists)
    val adminCards = Profiles.showsAdminCards(profile, session.isAdministrator, customSmartLists)
    val homeLayout by container.settings.homeLayout.collectAsStateWithLifecycle()
    var librarySection by rememberSaveable { mutableStateOf("lists") }
    val libraryService = when (librarySection) { "hallpass" -> Service.HallPass; "labelmaker" -> Service.LabelMaker; else -> Service.SmartLists }
    val tabs = buildList {
        add(NavTab(ROUTE_HOME, "Home", Icons.Filled.Home, Service.Home))
        add(NavTab(ROUTE_WATCHING, "Hall Monitor", Icons.Filled.Visibility, Service.Watching))
        if (smartLists) add(NavTab(ROUTE_LIBRARY, "Library", Icons.Filled.VideoLibrary, libraryService))
        if (adminCards) add(NavTab(ROUTE_SERVER, "Server", Icons.Filled.Dns, Service.Server))
    }
    // The music tools are read once the person is signed in (not when their tab is opened), so the Right now panel always knows their state.
    LaunchedEffect(token, smartLists) {
        if (smartLists) {
            labelMakerVm.load()
            hallPassVm.load()
        }
    }
    LaunchedEffect(token, smartLists) { if (smartLists) labelMakerVm.live() }
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val showBar = tabs.any { it.route == route }
    val goTo: (String) -> Unit = { target ->
        nav.navigate(target) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    // Each group remembers which of its tabs is open; a link from Home names the exact tab it wants.
    var watchingSection by rememberSaveable { mutableStateOf("hall") }
    var serverSection by rememberSaveable { mutableStateOf("live") }
    val goToTab: (String, String) -> Unit = { target, tab ->
        when (target) {
            ROUTE_WATCHING -> watchingSection = tab
            ROUTE_LIBRARY -> librarySection = tab
            ROUTE_SERVER -> serverSection = tab
        }
        goTo(target)
    }

    val openRequest by container.openRequest.collectAsStateWithLifecycle()
    LaunchedEffect(openRequest) {
        val request = openRequest ?: return@LaunchedEffect
        val (group, tab) = request.split("/").let { it.getOrNull(0).orEmpty() to it.getOrNull(1).orEmpty() }
        val target = when (group) {
            "watching" -> ROUTE_WATCHING
            "library" -> if (smartLists) ROUTE_LIBRARY else null
            "server" -> if (adminCards) ROUTE_SERVER else null
            else -> null
        }
        if (target != null) goToTab(target, tab)
        container.openRequest.value = null
    }

    // The colour of the screen in front: each service has its own (changeable in Settings); the Library follows its open tab.
    val service = when (route) {
        ROUTE_WATCHING -> Service.Watching
        ROUTE_LIBRARY -> when (librarySection) {
            "hallpass" -> Service.HallPass
            "labelmaker" -> Service.LabelMaker
            else -> Service.SmartLists
        }
        ROUTE_SERVER -> Service.Server
        else -> if (route?.startsWith("editor") == true) Service.SmartLists else Service.Home
    }
    val title = when (route) {
        ROUTE_WATCHING -> "Hall Monitor"
        ROUTE_LIBRARY -> "Library"
        ROUTE_SERVER -> "Server"
        else -> "Home"
    }
    val drawerItems = buildList {
        add(DrawerItem("Home", Icons.Filled.Home, Service.Home, route == ROUTE_HOME) { goTo(ROUTE_HOME) })
        add(DrawerItem("Hall Monitor", Icons.Filled.Visibility, Service.Watching, route == ROUTE_WATCHING && watchingSection != "tracearr", section = "Family") { goToTab(ROUTE_WATCHING, "hall") })
        add(DrawerItem("Tracearr", Icons.Filled.Insights, Service.Watching, route == ROUTE_WATCHING && watchingSection == "tracearr") { goToTab(ROUTE_WATCHING, "tracearr") })
        if (smartLists) {
            add(DrawerItem("Hall Pass", Icons.Filled.Timer, Service.HallPass, route == ROUTE_LIBRARY && librarySection == "hallpass") { goToTab(ROUTE_LIBRARY, "hallpass") })
            add(DrawerItem("Smart Lists", Icons.Filled.VideoLibrary, Service.SmartLists, route == ROUTE_LIBRARY && librarySection == "lists", section = "Library") { goToTab(ROUTE_LIBRARY, "lists") })
            add(DrawerItem("Label Maker", Icons.Filled.Sell, Service.LabelMaker, route == ROUTE_LIBRARY && librarySection == "labelmaker") { goToTab(ROUTE_LIBRARY, "labelmaker") })
            add(DrawerItem("Libraries", Icons.Filled.Folder, Service.SmartLists, route == ROUTE_LIBRARY && librarySection == "libraries") { goToTab(ROUTE_LIBRARY, "libraries") })
        }
        if (adminCards) {
            add(DrawerItem("Sessions", Icons.Filled.PlayCircle, Service.Server, route == ROUTE_SERVER && serverSection == "live", section = "Server") { goToTab(ROUTE_SERVER, "live") })
            add(DrawerItem("Tasks", Icons.Filled.Schedule, Service.Server, route == ROUTE_SERVER && serverSection == "tasks") { goToTab(ROUTE_SERVER, "tasks") })
            add(DrawerItem("Activity log", Icons.Filled.History, Service.Server, route == ROUTE_SERVER && serverSection == "activity") { goToTab(ROUTE_SERVER, "activity") })
            add(DrawerItem("Devices", Icons.Filled.Devices, Service.Server, route == ROUTE_SERVER && serverSection == "devices") { goToTab(ROUTE_SERVER, "devices") })
            add(DrawerItem("Plugins", Icons.Filled.Extension, Service.Server, route == ROUTE_SERVER && serverSection == "plugins") { goToTab(ROUTE_SERVER, "plugins") })
        }
        add(DrawerItem("Notifications", Icons.Filled.Notifications, Service.Home, route?.startsWith("notifications") == true, section = "App") { nav.navigate("notifications") })
        if (smartLists) add(DrawerItem("Backups", Icons.Filled.Backup, Service.SmartLists, route == "backups") { nav.navigate("backups") })
    }
    SectionTheme(service) {
    AppShell(
        title = title,
        showTopBar = showBar,
        showBottomBar = showBar || route == ROUTE_SETTINGS,
        tabs = tabs,
        selectedRoute = route,
        onTab = goTo,
        drawerItems = drawerItems,
        userLine = session.userName,
        onSettings = { goTo(ROUTE_SETTINGS) },
        settingsSelected = route == ROUTE_SETTINGS,
        panel = { close ->
            LivePanel(
                watchVm,
                if (smartLists) labelMakerVm else null,
                if (smartLists) hallPassVm else null,
                onOpen = { group, tab -> goToTab(if (group == "library") ROUTE_LIBRARY else ROUTE_WATCHING, tab) },
                close = close,
            )
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = ROUTE_HOME,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            composable(ROUTE_HOME) {
                HomeScreen(
                    vm = watchVm,
                    admin = if (adminCards) AdminHome(listsVm, adminVm, container.smartListsProblem, onOpenLists = { goToTab(ROUTE_LIBRARY, "lists") }, onOpenServer = { goToTab(ROUTE_SERVER, "live") }, onOpenPlugins = { goToTab(ROUTE_SERVER, "plugins") }) else null,
                    layout = homeLayout,
                    onCustomise = { nav.navigate("customise-home") },
                    onOpenWatching = { goToTab(ROUTE_WATCHING, "hall") },
                    labelMaker = if (smartLists) labelMakerVm else null,
                    onOpenLabelMaker = { goToTab(ROUTE_LIBRARY, "labelmaker") },
                    onOpenSettings = { goTo(ROUTE_SETTINGS) },
                )
            }
            composable("customise-home") {
                CustomiseHomeScreen(container, administrator = adminCards, onBack = { nav.popBackStack() })
            }
            composable(ROUTE_WATCHING) {
                GroupTabs(
                    tabs = buildList {
                        add(SubTab("hall", "Users") { HallMonitorScreen(watchVm) })
                        add(SubTab("tracearr", "Tracearr") { TracearrTab(tracearrVm, container) })
                    },
                    selectedKey = watchingSection,
                    onSelect = { watchingSection = it },
                )
            }
            composable(ROUTE_LIBRARY) {
                if (!smartLists) {
                    NotForRegularAccounts()
                } else {
                    GroupTabs(
                        tabs = buildList {
                            add(
                                SubTab("lists", "Smart Lists") {
                                    SmartListsTab(container) {
                                        ListsScreen(
                                            vm = listsVm,
                                            container = container,
                                            onNew = { nav.navigate("editor/new") },
                                            onEdit = { id -> nav.navigate("editor/$id") },
                                            onDuplicate = { id -> nav.navigate("editor/copy-$id") },
                                        )
                                    }
                                },
                            )
                            add(SubTab("libraries", "Libraries") { LibrariesScreen(toolsVm) })
                            add(SubTab("hallpass", "Hall Pass") { HallPassTab(hallPassVm) })
                            add(SubTab("labelmaker", "Label Maker") { LabelMakerTab(labelMakerVm) })
                            if (BuildConfig.DEBUG) add(SubTab("tags", "Tags") { ComingSoon(Icons.Filled.Sell, "Bulk tag editing", "Edit tags for many items at once, including music.") })
                        },
                        selectedKey = librarySection,
                        onSelect = { librarySection = it },
                    )
                }
            }
            composable(ROUTE_SERVER) {
                GroupTabs(
                    tabs = buildList {
                        add(SubTab("live", "Sessions") { LiveScreen(toolsVm) })
                        add(SubTab("tasks", "Tasks") { TasksScreen(toolsVm) })
                        add(SubTab("activity", "Activity log") { ActivityScreen(toolsVm) })
                        add(SubTab("devices", "Devices") { DevicesScreen(toolsVm, thisDeviceId = container.deviceId()) })
                        add(SubTab("plugins", "Plugins") { PluginManagerTab(pluginVm, adminVm) })
                    },
                    selectedKey = serverSection,
                    onSelect = { serverSection = it },
                    header = { ServerHeader(adminVm, toolsVm) },
                )
            }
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
