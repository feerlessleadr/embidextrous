package com.feerlessleadr.embidextrous.ui

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import com.feerlessleadr.embidextrous.AppContainer
import com.feerlessleadr.embidextrous.data.ApiException
import com.feerlessleadr.embidextrous.data.LiveSession
import com.feerlessleadr.embidextrous.data.ServerAdminParser
import com.feerlessleadr.embidextrous.push.EmbyTopic
import com.feerlessleadr.embidextrous.push.keepFresh
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Who is playing what, for the right-hand "Right now" panel: everyone on the server, from Emby's own session list. */
class RightNowViewModel(private val container: AppContainer) : ViewModel() {
    private val _sessions = MutableStateFlow<List<LiveSession>?>(null)

    /** Null until the first answer; then every session Emby reports. */
    val sessions: StateFlow<List<LiveSession>?> = _sessions.asStateFlow()

    /** Emby pushes every change; the list is asked for every 5 seconds only while the push is down. Run it while the panel is on screen. */
    suspend fun keepFresh() = container.push.keepFresh(
        arrayOf(EmbyTopic.Sessions), fallbackEveryMs = 5_000,
        accept = { it.type == "Sessions" },
        onPush = { e -> e.data?.let { d -> _sessions.value = ServerAdminParser.sessions(d.toString()) } },
        refresh = { loadNow() },
    )

    private suspend fun loadNow() {
        val api = container.api() ?: return
        try {
            _sessions.value = api.liveSessions()
        } catch (e: ApiException) {
            if (e.isUnauthorized) container.signOut()
        }
    }

    /** The poster of what someone is playing; null when it has none. */
    suspend fun poster(itemId: String): Bitmap? = container.api()?.let { container.covers.load(it, itemId, null) }
}
