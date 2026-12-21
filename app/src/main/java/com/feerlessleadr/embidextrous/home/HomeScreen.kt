package com.feerlessleadr.embidextrous.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import com.feerlessleadr.embidextrous.data.Service
import com.feerlessleadr.embidextrous.ui.SectionTheme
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.feerlessleadr.embidextrous.data.HomeCard
import com.feerlessleadr.embidextrous.data.HomeLayout
import com.feerlessleadr.embidextrous.data.UserCard
import com.feerlessleadr.embidextrous.data.UserStatus
import com.feerlessleadr.embidextrous.data.WatchText
import com.feerlessleadr.embidextrous.watching.Attention
import com.feerlessleadr.embidextrous.watching.Avatar
import com.feerlessleadr.embidextrous.watching.Banner
import com.feerlessleadr.embidextrous.watching.Bedtime
import com.feerlessleadr.embidextrous.watching.ConfirmDialog
import com.feerlessleadr.embidextrous.watching.HomeModel
import com.feerlessleadr.embidextrous.watching.Link
import com.feerlessleadr.embidextrous.watching.Poster
import com.feerlessleadr.embidextrous.watching.HallMonitorTheme
import com.feerlessleadr.embidextrous.watching.HallMonitorViewModel
import com.feerlessleadr.embidextrous.ui.ListsViewModel
import kotlinx.coroutines.flow.StateFlow
import com.feerlessleadr.embidextrous.watching.subtitle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private const val QUICK_ADD_MINUTES = 30

/**
 * The start screen: is everything fine, and if not, what needs the person? Then who is watching what, each child's time left,
 * and Bedtime. A summary only: the Hall Monitor tab keeps the full cards and every action.
 */
/** The administrator cards of Home: the smart lists (its own view model, shared with the Smart Lists tab), the server and the plugins. Null on a phone that does not show them. */
class AdminHome(
    val lists: ListsViewModel,
    val server: AdminHomeViewModel,
    val problem: StateFlow<String?>,
    val onOpenLists: () -> Unit,
    val onOpenServer: (() -> Unit)? = null,
    val onOpenPlugins: (() -> Unit)? = null,
)

@Composable
fun HomeScreen(
    vm: HallMonitorViewModel,
    admin: AdminHome?,
    layout: HomeLayout,
    onCustomise: () -> Unit,
    onOpenWatching: () -> Unit,
    onOpenSettings: () -> Unit,
    labelMaker: com.feerlessleadr.embidextrous.labelmaker.LabelMakerViewModel? = null,
    onOpenLabelMaker: () -> Unit = {},
) {
    HallMonitorTheme { HomeContent(vm, admin, layout, onCustomise, onOpenWatching, onOpenSettings, labelMaker, onOpenLabelMaker) }
}

private sealed interface HomeDialog {
    data class Stop(val user: UserStatus, val title: String) : HomeDialog
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeContent(
    vm: HallMonitorViewModel,
    admin: AdminHome?,
    layout: HomeLayout,
    onCustomise: () -> Unit,
    onOpenWatching: () -> Unit,
    onOpenSettings: () -> Unit,
    labelMaker: com.feerlessleadr.embidextrous.labelmaker.LabelMakerViewModel?,
    onOpenLabelMaker: () -> Unit,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var dialog by remember { mutableStateOf<HomeDialog?>(null) }

    // Live data only flows while a screen that needs it is visible.
    LifecycleStartEffect(vm) {
        vm.acquire()
        onStopOrDispose { vm.release() }
    }
    // The server cards look again when Home comes to the front (not more often than every 30 seconds) and on pull to refresh.
    LifecycleStartEffect(admin) {
        admin?.server?.load()
        onStopOrDispose { }
    }
    LaunchedEffect(vm) {
        vm.events.collect { event ->
            val result = snackbar.showSnackbar(
                message = event.message,
                actionLabel = event.undoLabel,
                withDismissAction = event.isError,
                duration = if (event.undo != null || event.isError) SnackbarDuration.Long else SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) event.undo?.let { undo -> scope.launch { undo() } }
        }
    }
    // "Refresh all" and the like report through the smart lists' own messages.
    LaunchedEffect(admin) {
        admin?.lists?.messages?.collect { snackbar.showSnackbar(it, duration = SnackbarDuration.Short) }
    }
    // One clock for the whole screen, so the countdowns move between updates.
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(1000)
        }
    }
    val instant = Instant.ofEpochMilli(now)
    val attention = HomeModel.attention(state.cards, state.link, state.detail, instant)
    val watching = HomeModel.watchingNow(state.cards)
    val cardsToShow = layout.visible(HomeCard.availableFor(administrator = admin != null))

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = false,
            onRefresh = {
                vm.refresh()
                admin?.server?.load(force = true)
                admin?.lists?.reload()
            },
            modifier = Modifier.padding(padding).fillMaxSize(),
        ) {
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(12.dp)) {
                item(key = "header") {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(subtitle(state, now), Modifier.weight(1f).padding(start = 6.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        IconButton(onClick = onCustomise) { Icon(Icons.Default.Tune, contentDescription = "Customise Home") }
                    }
                }
                item(key = "status") {
                    StatusCard(
                        attention = attention,
                        watchingCount = watching.size,
                        loaded = state.loaded,
                        onAdd = { user -> vm.extend(user, QUICK_ADD_MINUTES) },
                        onSuspend = { user -> vm.suspendLimits(user) },
                        onOpenSettings = onOpenSettings,
                    )
                }
                for (card in cardsToShow) {
                    when (card) {
                        HomeCard.HallMonitor -> if (state.loaded && state.cards.isEmpty()) {
                            item(key = "empty") {
                                Text(
                                    "No limited users yet. Add users on the Hall Monitor plugin page in the Emby dashboard.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.padding(8.dp),
                                )
                            }
                        } else if (state.cards.isNotEmpty()) {
                            item(key = "kids-title") { SectionTheme(Service.Watching) { SectionTitle("Hall Monitor", HomeIcons.Kids) } }
                            item(key = "kids") {
                                SectionTheme(Service.Watching) {
                                    KidsCard(
                                        state.cards, now, vm::avatar, onOpenWatching,
                                        onAdd = { user -> vm.extend(user, QUICK_ADD_MINUTES) },
                                        onStop = { user, title -> dialog = HomeDialog.Stop(user, title) },
                                    )
                                }
                            }
                        }
                        HomeCard.LabelMaker -> if (labelMaker != null) item(key = "label-maker") { SectionTheme(Service.LabelMaker) { LabelMakerCard(labelMaker, onOpenLabelMaker) } }
                        HomeCard.SmartLists -> if (admin != null) item(key = "smart-lists") { SectionTheme(Service.SmartLists) { SmartListsCard(admin, now) } }
                        HomeCard.Server -> if (admin != null) item(key = "server") { SectionTheme(Service.Server) { ServerCard(admin.server, admin.onOpenServer) } }
                        HomeCard.Plugins -> if (admin != null) item(key = "plugins") { SectionTheme(Service.Server) { PluginsCard(admin.server, admin.onOpenPlugins) } }
                    }
                }
            }
        }
    }

    when (val d = dialog) {
        is HomeDialog.Stop -> ConfirmDialog(
            title = "Stop ${d.user.username}'s stream?",
            message = "This stops \"${d.title.ifEmpty { "the stream" }}\" now. It does not block them from starting it again.",
            confirm = "Stop",
            onDismiss = { dialog = null },
            onConfirm = { dialog = null; vm.stopStream(d.user) },
        )
        null -> Unit
    }
}


