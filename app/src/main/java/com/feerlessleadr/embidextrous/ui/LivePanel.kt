package com.feerlessleadr.embidextrous.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.feerlessleadr.embidextrous.data.HpGate
import com.feerlessleadr.embidextrous.data.LiveSession
import com.feerlessleadr.embidextrous.data.LmGate
import com.feerlessleadr.embidextrous.data.PlayMethod
import com.feerlessleadr.embidextrous.data.usersNow
import com.feerlessleadr.embidextrous.hallpass.HallPassViewModel
import com.feerlessleadr.embidextrous.home.okColor
import com.feerlessleadr.embidextrous.home.warnColor
import com.feerlessleadr.embidextrous.labelmaker.LabelMakerViewModel
import com.feerlessleadr.embidextrous.watching.HallMonitorViewModel
import com.feerlessleadr.embidextrous.watching.Link
import com.feerlessleadr.embidextrous.watching.Poster

/**
 * The right-hand flyout, "Right now". It only shows; every action lives in the tool it belongs to (docs/redesign-v2.md).
 * "Needs you": limited users who are out of time, and music work waiting for review; each row opens that tool.
 * "Playing now": everyone playing on the server, from Emby's own session list; a card opens Hall Monitor, where Stop stream is.
 */
@Composable
fun LivePanel(
    watchVm: HallMonitorViewModel,
    rightNowVm: RightNowViewModel,
    labelMakerVm: LabelMakerViewModel?,
    hallPassVm: HallPassViewModel?,
    onOpen: (group: String, tab: String) -> Unit,
    close: () -> Unit,
) {
    DisposableEffect(watchVm) {
        watchVm.acquire()
        onDispose { watchVm.release() }
    }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(rightNowVm) { owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { rightNowVm.keepFresh() } }
    val watch by watchVm.state.collectAsStateWithLifecycle()
    val sessions by rightNowVm.sessions.collectAsStateWithLifecycle()
    val nowMs = System.currentTimeMillis()
    val users = usersNow(watch.cards, nowMs)
    val lm = labelMakerVm?.let { it.state.collectAsStateWithLifecycle().value }
    val hp = hallPassVm?.let { it.state.collectAsStateWithLifecycle().value }
    val open: (String, String) -> Unit = { group, tab -> close(); onOpen(group, tab) }

    // What waits for a person in the music tools. Only a tool that is installed and answered is mentioned.
    val lmStatus = lm?.takeIf { it.gate is LmGate.Ready }?.status
    val lmReview = lmStatus?.count("NeedsReview") ?: 0
    val lmFailed = lmStatus?.count("Failed") ?: 0
    val lmSilent = lm?.gate is LmGate.Unreachable
    val hpReview = hp?.takeIf { it.gate is HpGate.Ready }?.status?.count("Review") ?: 0
    val hpSilent = hp?.gate is HpGate.Unreachable
    val needsYou = users.usedUp.isNotEmpty() || lmReview > 0 || lmFailed > 0 || lmSilent || hpReview > 0 || hpSilent || (lmStatus?.musicBrainzTrouble == true)
    val playing = sessions.orEmpty().filter { it.playing != null }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!watch.loaded && watch.link != Link.CONNECTING) {
            PanelSection("Hall Monitor") {
                Text(
                    when (watch.link) {
                        Link.NEEDS_KEY -> "Needs the Hall Monitor key. Add it in Settings."
                        Link.OFFLINE -> "Can't reach Hall Monitor."
                        Link.KEY_REFUSED -> "Hall Monitor refused the key."
                        else -> "Looking…"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (needsYou) {
            PanelSection("Needs you") {
                users.usedUp.forEach { card -> NeedRow(card.status.username, "Out of time today") { open("watching", "hall") } }
                if (lmReview > 0) NeedRow("Label Maker", "$lmReview ${if (lmReview == 1) "album" else "albums"} to review") { open("library", "labelmaker") }
                if (lmFailed > 0) NeedRow("Label Maker", "$lmFailed ${if (lmFailed == 1) "album" else "albums"} failed") { open("library", "labelmaker") }
                if (lmStatus?.musicBrainzTrouble == true) NeedRow("Label Maker", "MusicBrainz is having trouble") { open("library", "labelmaker") }
                if (lmSilent) RetryRow("Label Maker is not answering") { labelMakerVm?.load() }
                if (hpReview > 0) NeedRow("Hall Pass", "$hpReview ${if (hpReview == 1) "track" else "tracks"} to review") { open("library", "hallpass") }
                if (hpSilent) RetryRow("Hall Pass is not answering") { hallPassVm?.load() }
            }
        }

        PanelSection("Playing now") {
            when {
                sessions == null -> Text("Looking…", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                playing.isEmpty() -> Text("Nobody is playing anything.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                else -> playing.forEach { PlayingNowCard(it, rightNowVm) { open("watching", "hall") } }
            }
        }
    }
}

/** One stream: poster, what it is, who is watching and on what, how it is being played, and how far along it is. Read-only. */
@Composable
private fun PlayingNowCard(session: LiveSession, vm: RightNowViewModel, onClick: () -> Unit) {
    val p = session.playing ?: return
    val ok = okColor()
    val warn = warnColor()
    val (methodText, methodColor) = when (p.method) {
        PlayMethod.Direct -> "Direct" to ok
        PlayMethod.DirectStream -> "Direct stream" to MaterialTheme.colorScheme.primary
        PlayMethod.Transcode -> "Transcoding" to warn
        PlayMethod.Unknown -> "Playing" to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (p.posterId.isNotEmpty()) Poster(p.posterId, p.title, vm::poster, square = p.squareArt)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(p.title.ifEmpty { "Playing" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    p.subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    Text(session.userName.ifEmpty { "Unknown user" }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        listOf(session.client, session.device).filter { it.isNotEmpty() }.distinct().joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Pill(if (p.paused) "Paused" else methodText, if (p.paused) warn else methodColor)
            }
            if (p.runTicks > 0) LinearProgressIndicator(progress = { (p.positionTicks.toFloat() / p.runTicks).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun NeedRow(name: String, line: String, onOpen: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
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
private fun PanelSection(title: String, body: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        body()
    }
}
