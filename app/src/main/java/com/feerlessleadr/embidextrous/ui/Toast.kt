package com.feerlessleadr.embidextrous.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** One message on its way to the screen. A new instance each time, so showing the same text twice still restarts the timer. */
class ToastMessage(val text: String, val isError: Boolean)

/** The message line of a screen. It replaces Material's Snackbar, which sits over the bottom buttons and eats the taps meant for them. */
@Stable
class ToastState {
    var current by mutableStateOf<ToastMessage?>(null)
        private set

    fun show(text: String, isError: Boolean = false) {
        current = ToastMessage(text, isError)
    }

    internal fun clear(message: ToastMessage) {
        if (current === message) current = null
    }
}

@Composable
fun rememberToastState(): ToastState = remember { ToastState() }

/**
 * A small see-through pill above the gesture bar. It takes no touches: a tap anywhere on it goes to the button underneath, so it can never
 * block one. It carries no buttons (anything that needs an Undo shows it in the card it belongs to).
 */
@Composable
fun ToastHost(state: ToastState, modifier: Modifier = Modifier) {
    val message = state.current
    LaunchedEffect(message) {
        if (message != null) {
            delay(if (message.isError) 5_000 else 3_000)
            state.clear(message)
        }
    }
    Box(modifier.navigationBarsPadding().padding(bottom = 12.dp, start = 24.dp, end = 24.dp), contentAlignment = Alignment.BottomCenter) {
        // Keep the last text on screen while it fades out.
        var shown by remember { mutableStateOf<ToastMessage?>(null) }
        if (message != null) shown = message
        AnimatedVisibility(visible = message != null, enter = fadeIn(), exit = fadeOut()) {
            val m = shown
            if (m != null) {
                val bg = if (m.isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.inverseSurface
                val fg = if (m.isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.inverseOnSurface
                Text(
                    m.text,
                    color = fg,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .background(bg.copy(alpha = 0.88f), RoundedCornerShape(22.dp))
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                )
            }
        }
    }
}
