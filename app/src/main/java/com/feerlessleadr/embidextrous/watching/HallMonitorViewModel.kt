package com.feerlessleadr.embidextrous.watching

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.feerlessleadr.embidextrous.AppContainer
import com.feerlessleadr.embidextrous.data.ApiException
import com.feerlessleadr.embidextrous.data.MAX_MINUTES
import com.feerlessleadr.embidextrous.data.TakeAway
import com.feerlessleadr.embidextrous.data.UserStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

/** A failure to tell the person about, shown once as a small message. Successes are shown inside the card (see [CardNote]). */
data class WatchEvent(
    val message: String,
    val isError: Boolean = false,
)

/** What an action just did, shown inside the card it was done on; [undo] puts it back. */
class CardNote(val id: Long, val text: String, val undo: (suspend () -> Unit)?)

/** The key of the note for the Everyone row (Bedtime and End all time-outs). */
const val EVERYONE = "everyone"

class HallMonitorViewModel(private val container: AppContainer) : ViewModel() {
    private val repository = container.hallMonitor

    val state: StateFlow<WatchState> = repository.state

    private val _events = MutableSharedFlow<WatchEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<WatchEvent> = _events.asSharedFlow()

    /** Call when the screen becomes visible. */
    fun acquire() = repository.acquire()

    /** Call when the screen is no longer visible. */
    fun release() = repository.release()

    fun refresh() = repository.refreshNow()

    fun savePluginKey(key: String) = container.setPluginKey(key)

    /** The poster of what is being watched, or null when it has none (or it cannot be loaded). */
    suspend fun poster(itemId: String): android.graphics.Bitmap? = container.api()?.let { container.covers.poster(it, itemId) }

    /** The user's profile picture, or null when they have none (or it cannot be loaded). */
    suspend fun avatar(userId: String): android.graphics.Bitmap? = container.api()?.let { container.avatars.load(it, userId) }

    // ---- actions: each one tells the person how it went ------------------------------------------------------
    // What an action did is shown inside the card it was done on (see [CardNote]), with an Undo where one makes sense, so nothing floats
    // over the buttons. Only failures go to the screen's message line.

    private val _notes = MutableStateFlow<Map<String, CardNote>>(emptyMap())

    /** The short message each card (or [EVERYONE]) is showing right now. */
    val notes: StateFlow<Map<String, CardNote>> = _notes.asStateFlow()

    private var noteCounter = 0L

    private fun note(key: String, text: String, undo: (suspend () -> Unit)? = null) {
        val mine = CardNote(++noteCounter, text, undo)
        _notes.value = _notes.value + (key to mine)
        viewModelScope.launch {
            delay(if (undo != null) 6_000 else 3_500)
            if (_notes.value[key]?.id == mine.id) _notes.value = _notes.value - key
        }
    }

    /** Runs the Undo of the note on [key] and removes the note. */
    fun undo(key: String) {
        val n = _notes.value[key] ?: return
        _notes.value = _notes.value - key
        val action = n.undo ?: return
        viewModelScope.launch {
            try {
                action()
            } catch (e: ApiException) {
                _events.emit(WatchEvent(e.message.orEmpty(), isError = true))
            }
        }
    }

    fun extend(user: UserStatus, minutes: Int) = run("Add time") {
        if (!validMinutes(minutes)) return@run
        repository.act { extend(user.userId, minutes) }
        note(user.userId, "Added $minutes min") { repository.act { reduce(user.userId, minutes) } }
    }

    /**
     * Takes time away: [stepMinutes], or everything that is left when less than that remains, so the time never goes below zero. Hall Monitor 2.3
     * and newer can take away more than the extra time that was added; an older plugin can only take back extra time, so there the amount is capped at it.
     */
    fun takeAway(user: UserStatus, stepMinutes: Int, remainingSeconds: Double) = run("Take away time") {
        if (remainingSeconds <= 0.0) {
            _events.emit(WatchEvent("${user.username} has no time left to take away.", isError = true))
            return@run
        }
        val minutes = TakeAway.minutes(stepMinutes, remainingSeconds, user.apiLevel ?: 0, user.creditSecondsDaily)
        if (minutes <= 0) {
            _events.emit(WatchEvent("This version of Hall Monitor can only take back extra time that was added. Update the plugin to 2.3 or newer to take time from the limit.", isError = true))
            return@run
        }
        if (!validMinutes(minutes)) return@run
        repository.act { reduce(user.userId, minutes) }
        note(user.userId, "Took $minutes min") { repository.act { extend(user.userId, minutes) } }
    }

    /** Turns the user's amount limits off until the next daily reset. */
    fun suspendLimits(user: UserStatus) = run("Turn off limit") {
        repository.act { suspendLimits(user.userId) }
        note(user.userId, "Limit off for today") { repository.act { resumeLimits(user.userId) } }
    }

    /** Turns the limits back on (blocks the user at once if one is already used up). */
    fun resumeLimits(user: UserStatus) = run("Turn limit back on") {
        repository.act { resumeLimits(user.userId) }
        note(user.userId, "Limit back on") { repository.act { suspendLimits(user.userId) } }
    }

    fun timeOut(user: UserStatus, minutes: Int) = run("Time-out") {
        if (!validMinutes(minutes)) return@run
        repository.act { timeOut(user.userId, minutes) }
        note(user.userId, "Timed out for $minutes min") { repository.act { clearTimeOut(user.userId) } }
    }

    fun clearTimeOut(user: UserStatus) = run("End time-out") {
        repository.act { clearTimeOut(user.userId) }
        note(user.userId, "Time-out ended")
    }

    /** Ends a time-out and adds time in one step. */
    fun resume(user: UserStatus, minutes: Int) = run("Resume") {
        if (!validMinutes(minutes)) return@run
        repository.act {
            clearTimeOut(user.userId)
            extend(user.userId, minutes)
        }
        note(user.userId, "Time-out ended, added $minutes min")
    }

    /** Bedtime: times out each of [users] for [minutes], with one Undo that ends all of those time-outs. */
    fun bedtime(users: List<UserStatus>, minutes: Int) = run("Bedtime") {
        if (users.isEmpty() || !validMinutes(minutes)) return@run
        val done = ArrayList<UserStatus>()
        val failed = ArrayList<String>()
        var firstProblem = ""
        for (user in users) {
            try {
                repository.act { timeOut(user.userId, minutes) }
                done.add(user)
            } catch (e: ApiException) {
                failed.add(user.username)
                if (firstProblem.isEmpty()) firstProblem = e.message.orEmpty()
            }
        }
        if (done.isEmpty()) {
            _events.emit(WatchEvent(firstProblem.ifEmpty { "Bedtime failed." }, isError = true))
            return@run
        }
        if (failed.isNotEmpty()) _events.emit(WatchEvent("Bedtime not started for ${failed.joinToString(", ")}: $firstProblem", isError = true))
        note(EVERYONE, "Bedtime for ${done.joinToString(", ") { it.username }}") {
            for (user in done) repository.act { clearTimeOut(user.userId) }
        }
    }

    /** Ends every running time-out in [users] (the morning counterpart of Bedtime). */
    fun endAllTimeOuts(users: List<UserStatus>) = run("End time-outs") {
        if (users.isEmpty()) return@run
        for (user in users) repository.act { clearTimeOut(user.userId) }
        note(EVERYONE, "Time-outs ended")
    }

    fun resetTime(user: UserStatus) = run("Reset") {
        repository.act { resetTime(user.userId) }
        note(user.userId, "Time reset")
    }

    fun stopStream(user: UserStatus) = run("Stop stream") {
        repository.act { stopStream(user.userId) }
        note(user.userId, "Stream stopped")
    }

    private suspend fun validMinutes(minutes: Int): Boolean {
        if (minutes in 1..MAX_MINUTES) return true
        _events.emit(WatchEvent("Minutes must be between 1 and $MAX_MINUTES.", isError = true))
        return false
    }

    private fun run(what: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: ApiException) {
                _events.emit(WatchEvent(e.message ?: "$what failed.", isError = true))
            } catch (e: Exception) {
                _events.emit(WatchEvent("$what failed. ${e.message.orEmpty()}".trim(), isError = true))
            }
        }
    }
}
