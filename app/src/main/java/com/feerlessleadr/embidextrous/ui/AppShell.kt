package com.feerlessleadr.embidextrous.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animate
import androidx.compose.runtime.mutableFloatStateOf
import kotlinx.coroutines.Job
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.feerlessleadr.embidextrous.data.Service
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** One tab of the floating bottom bar; its colour is its service's colour. */
class NavTab(val route: String, val label: String, val icon: ImageVector, val service: Service)

/** One row of the left flyout. */
/** [section] is a small heading drawn above this row when it starts a new group. */
class DrawerItem(val label: String, val icon: ImageVector, val service: Service, val selected: Boolean, val section: String? = null, val onClick: () -> Unit)

/**
 * The app's frame: a top bar (menu and live-panel buttons), a floating pill bar at the bottom, a navigation flyout on the left and a live panel on the right.
 * Both flyouts open by swiping, and by their buttons (the phone's back gesture owns the screen edges, so the buttons are always there too).
 *
 * One number drives both: [offset] is positive while the left flyout is open and negative while the right one is. A swipe that a child already uses
 * (the tab pager, the Hall Pass cards) wins; only the leftover reaches the shell, through a nested-scroll connection.
 */
@Composable
fun AppShell(
    title: String,
    showTopBar: Boolean,
    showBottomBar: Boolean,
    tabs: List<NavTab>,
    selectedRoute: String?,
    onTab: (String) -> Unit,
    drawerItems: List<DrawerItem>,
    userLine: String,
    onSettings: () -> Unit,
    settingsSelected: Boolean,
    panel: @Composable (close: () -> Unit) -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var position by remember { mutableFloatStateOf(0f) }
    var running by remember { mutableStateOf<Job?>(null) }
    val chrome = showTopBar || showBottomBar
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val leftPx = minOf(with(density) { 300.dp.toPx() }, widthPx * 0.82f)
        val rightPx = minOf(with(density) { 320.dp.toPx() }, widthPx * 0.86f)

        fun animateTo(target: Float) {
            running?.cancel()
            running = scope.launch { animate(position, target) { value, _ -> position = value } }
        }
        fun settle(velocity: Float) {
            val here = position
            val target = when {
                velocity > 900f -> if (here < 0f) 0f else leftPx
                velocity < -900f -> if (here > 0f) 0f else -rightPx
                here > leftPx / 2f -> leftPx
                here < -rightPx / 2f -> -rightPx
                else -> 0f
            }
            animateTo(target)
        }
        fun moveBy(dx: Float) {
            running?.cancel(); position = (position + dx).coerceIn(-rightPx, leftPx)
        }
        fun close() { animateTo(0f) }
        fun openLeft() { animateTo(leftPx) }
        fun openRight() { animateTo(-rightPx) }

        // Leave a flyout open on a screen that has no bars (the editor): close it.
        LaunchedEffect(chrome) { if (!chrome) position = 0f }
        BackHandler(enabled = position != 0f) { close() }

        val connection = remember(leftPx, rightPx, chrome) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    // While a flyout is open (or moving), a sideways drag belongs to the flyout.
                    if (chrome && position != 0f && source == NestedScrollSource.UserInput && available.x != 0f) {
                        val before = position
                        val next = (before + available.x).coerceIn(-rightPx, leftPx)
                        // Do not cross zero in one step from a big drag: stop at closed, so the other flyout needs a new swipe.
                        val clamped = if ((before > 0f && next < 0f) || (before < 0f && next > 0f)) 0f else next
                        moveBy(clamped - before)
                        return Offset(available.x, 0f)
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    if (chrome && source == NestedScrollSource.UserInput && available.x != 0f) {
                        moveBy(available.x)
                        return Offset(available.x, 0f)
                    }
                    return Offset.Zero
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (position != 0f) {
                        settle(available.x)
                        return Velocity(available.x, 0f)
                    }
                    return Velocity.Zero
                }

                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    if (position != 0f) settle(available.x)
                    return Velocity.Zero
                }
            }
        }
        val dragState = rememberDraggableState { dx -> if (chrome) moveBy(dx) }

        Box(
            Modifier
                .fillMaxSize()
                .nestedScroll(connection)
                .draggable(dragState, Orientation.Horizontal, enabled = chrome, onDragStopped = { v -> settle(v) }),
        ) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    if (showTopBar) {
                        TopBar(title, onMenu = { openLeft() }, onPanel = { openRight() })
                    }
                },
                bottomBar = {
                    if (showBottomBar) FloatingNav(tabs, selectedRoute, onTab)
                },
                content = content,
            )

            // The scrim: dims the screen in step with the flyout, and closes it on a tap.
            val open = abs(position) / (if (position >= 0f) leftPx else rightPx)
            if (open > 0.001f) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f * open.coerceIn(0f, 1f)))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { close() }
                        .semantics { contentDescription = "Close the menu" },
                )
            }

            if (chrome) {
                Box(
                    Modifier
                        .width(with(density) { leftPx.toDp() })
                        .fillMaxHeight()
                        .offset { IntOffset((position - leftPx).roundToInt(), 0) },
                ) {
                    LeftFlyout(drawerItems, userLine, onSettings = { close(); onSettings() }, settingsSelected, onClose = { close() })
                }
                Box(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .width(with(density) { rightPx.toDp() })
                        .fillMaxHeight()
                        .offset { IntOffset((rightPx + position).roundToInt(), 0) },
                ) {
                    RightFlyout { panel { close() } }
                }
            }
        }
    }
}

@Composable
private fun TopBar(title: String, onMenu: () -> Unit, onPanel: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(56.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onMenu) { Icon(Icons.Filled.Menu, contentDescription = "Open the menu") }
        Text(
            title,
            Modifier.weight(1f).padding(horizontal = 4.dp),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        IconButton(onClick = onPanel) { Icon(Icons.Filled.Bolt, contentDescription = "Open the live panel", tint = MaterialTheme.colorScheme.primary) }
    }
}

/** The floating pill bar: the selected tab shows its name on a soft tint of its own service colour. */
@Composable
private fun FloatingNav(tabs: List<NavTab>, selectedRoute: String?, onTab: (String) -> Unit) {
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 6.dp,
        ) {
            Row(Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                tabs.forEach { tab ->
                    val selected = tab.route == selectedRoute
                    val roles = serviceRoles(tab.service)
                    Row(
                        Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(if (selected) roles.container else Color.Transparent)
                            .clickable { onTab(tab.route) }
                            .padding(horizontal = if (selected) 16.dp else 14.dp)
                            .semantics { contentDescription = tab.label },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(tab.icon, contentDescription = null, tint = if (selected) roles.onContainer else MaterialTheme.colorScheme.onSurfaceVariant)
                        if (selected) {
                            Text(tab.label, color = roles.onContainer, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LeftFlyout(items: List<DrawerItem>, userLine: String, onSettings: () -> Unit, settingsSelected: Boolean, onClose: () -> Unit) {
    Surface(
        Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(vertical = 16.dp)) {
            Text(
                "Embidextrous",
                Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items.forEach { item ->
                    if (item.section != null) {
                        Text(
                            item.section.uppercase(),
                            Modifier.padding(start = 16.dp, top = 14.dp, bottom = 2.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    DrawerRow(item.label, item.icon, item.service, item.selected) { onClose(); item.onClick() }
                }
            }
            Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DrawerRow("Settings", Icons.Filled.Settings, Service.Home, settingsSelected, onSettings)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(userLine, Modifier.padding(horizontal = 16.dp, vertical = 12.dp), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun DrawerRow(label: String, icon: ImageVector, service: Service, selected: Boolean, onClick: () -> Unit) {
    val roles = serviceRoles(service)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) roles.container else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(roles.accent), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = roles.onAccent, modifier = Modifier.size(20.dp))
        }
        Text(
            label,
            Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) roles.onContainer else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun RightFlyout(panel: @Composable () -> Unit) {
    Surface(
        Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp),
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Text("Right now", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp))
            panel()
        }
    }
}
