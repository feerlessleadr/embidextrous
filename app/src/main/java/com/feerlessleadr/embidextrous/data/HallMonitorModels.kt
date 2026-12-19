package com.feerlessleadr.embidextrous.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant

/** What the Hall Monitor plugin (2.0+) says a user is playing right now. */
@Serializable
data class NowPlaying(
    @SerialName("SessionId") val sessionId: String = "",
    @SerialName("ItemId") val itemId: String = "",
    @SerialName("ItemName") val itemName: String = "",
    @SerialName("ItemType") val itemType: String = "",
    @SerialName("RunTimeTicks") val runTimeTicks: Long = 0,
    @SerialName("PositionTicks") val positionTicks: Long = 0,
    @SerialName("IsPaused") val isPaused: Boolean = false,
    @SerialName("Client") val client: String = "",
    @SerialName("DeviceName") val deviceName: String = "",
)

/** One enabled limit of a user (plugin 2.2 and newer). */
@Serializable
data class LimitStatus(
    @SerialName("Period") val period: String = "",
    @SerialName("AllowedSeconds") val allowedSeconds: Double = 0.0,
    @SerialName("WatchedSeconds") val watchedSeconds: Double = 0.0,
    @SerialName("RemainingSeconds") val remainingSeconds: Double = 0.0,
    @SerialName("PercentUsed") val percentUsed: Int = 0,
)

/** One change of extra time as the plugin reports it (plugin 2.5, ApiLevel 7): positive minutes when time was added, negative when it was taken away. */
@Serializable
data class TimeChange(
    /** Always grows, also across plugin restarts, so "newer than the last one I saw" works. */
    @SerialName("Id") val id: Long = 0L,
    @SerialName("AtUtc") val atUtc: String? = null,
    @SerialName("Minutes") val minutes: Int = 0,
    @SerialName("Kind") val kind: String = "",
    /** "app", "plugin", "homeassistant", "other" or "unknown" (the caller did not say). */
    @SerialName("Source") val source: String = "unknown",
    /** A short reason the caller gave, such as a chore name. Empty when none. */
    @SerialName("Reason") val reason: String = "",
)

/** One limited user as the plugin reports it (a row of `Public/Status`, or of the live push). Newer fields are optional. */
@Serializable
data class UserStatus(
    @SerialName("UserId") val userId: String = "",
    @SerialName("Username") val username: String = "",
    @SerialName("DailyLimitMinutes") val dailyLimitMinutes: Int = 0,
    @SerialName("SecondsWatchedDaily") val secondsWatchedDaily: Double = 0.0,
    @SerialName("SecondsWatchedWeekly") val secondsWatchedWeekly: Double = 0.0,
    @SerialName("SecondsWatchedMonthly") val secondsWatchedMonthly: Double = 0.0,
    @SerialName("CreditSecondsDaily") val creditSecondsDaily: Double = 0.0,
    @SerialName("TimeOutUntil") val timeOutUntil: String? = null,
    @SerialName("EffectiveDailyLimitMinutes") val effectiveDailyLimitMinutes: Int? = null,
    @SerialName("IsEnabled") val isEnabled: Boolean? = null,
    @SerialName("BlockReason") val blockReason: String? = null,
    @SerialName("SecondsRemaining") val secondsRemaining: Double? = null,
    @SerialName("LimitingPeriod") val limitingPeriod: String? = null,
    @SerialName("LimitingAllowedSeconds") val limitingAllowedSeconds: Double? = null,
    @SerialName("NowPlaying") val nowPlaying: NowPlaying? = null,
    /** Plugin 2.1 and newer: how long this person has really watched, kept apart from the limiter (a reset or an extension never changes these). */
    @SerialName("WatchedTodaySeconds") val watchedTodaySeconds: Double? = null,
    @SerialName("WatchedWeekSeconds") val watchedWeekSeconds: Double? = null,
    @SerialName("WatchedMonthSeconds") val watchedMonthSeconds: Double? = null,
    @SerialName("WatchedYearSeconds") val watchedYearSeconds: Double? = null,
    /** The first day (yyyy-MM-dd) the plugin has watched time for: totals before it were not recorded. */
    @SerialName("WatchedTrackingSince") val watchedTrackingSince: String? = null,
    /** Plugin 2.2 and newer: every enabled limit with its allowance, what was counted and the per cent used. Null from an older plugin, which reports only the closest limit above. */
    @SerialName("Limits") val limits: List<LimitStatus>? = null,
    @SerialName("ApiLevel") val apiLevel: Int? = null,
    /** Plugin 2.5 and newer: the latest extra-time changes with why each happened. Null from an older plugin. */
    @SerialName("RecentTimeChanges") val recentTimeChanges: List<TimeChange>? = null,
    /** Plugin 2.6 and newer: UTC time when "limit off for the rest of the day" ends; 0001-01-01 or missing means not suspended. */
    @SerialName("LimitsSuspendedUntil") val limitsSuspendedUntil: String? = null,
) {
    /** 8 or higher (plugin 2.6): the plugin can switch a user's amount limits off until the next daily reset. */
    val supportsSuspend: Boolean get() = (apiLevel ?: 0) >= 8

    /** When the suspension ends, or null when the limits are on, it has ended, or the text is unusable. */
    fun suspendedUntil(now: Instant): Instant? = parseUtc(limitsSuspendedUntil)?.takeIf { it.isAfter(now) }

    /** True while the user's amount limits are switched off (time windows and time-outs still apply). */
    fun limitsSuspended(now: Instant): Boolean = suspendedUntil(now) != null

    /** True unless the plugin says this user's limit is switched off. */
    val enabled: Boolean get() = isEnabled != false

    /** 2 or higher: the plugin itself says what is playing, so a missing [nowPlaying] really means "not playing". */
    val reportsNowPlaying: Boolean get() = (apiLevel ?: 0) >= 2

    /** 3 or higher (plugin 2.1): the watched-time totals are there, and the plugin's Reset only gives a fresh day instead of wiping the totals. */
    val reportsWatchedTotals: Boolean get() = (apiLevel ?: 0) >= 3 && watchedTodaySeconds != null

    /** The end of a running time-out, or null when there is none, it has ended, or the text is unusable. */
    fun activeTimeOutEnd(now: Instant): Instant? {
        val text = timeOutUntil?.trim().orEmpty()
        if (text.isEmpty() || text.startsWith("0001-01-01")) return null
        return try {
            Instant.parse(text).takeIf { it.isAfter(now) }
        } catch (e: Exception) {
            null
        }
    }

    /** Why playback is blocked right now ("Allowed" when it is not). An older plugin does not say, so a time-out is detected from its end. */
    fun block(now: Instant): String = blockReason?.takeIf { it.isNotEmpty() } ?: if (activeTimeOutEnd(now) != null) "TimedOut" else "Allowed"

    /** Seconds left before the closest limit, or -1 when the user has no limit. Falls back to the daily limit for an older plugin. */
    val remainingSeconds: Double
        get() {
            secondsRemaining?.let { return if (it < 0) -1.0 else it }
            val allowed = dailyAllowedSeconds
            return if (allowed <= 0) -1.0 else maxOf(0.0, allowed - secondsWatchedDaily)
        }

    private val dailyAllowedSeconds: Long
        get() {
            val minutes = effectiveDailyLimitMinutes ?: dailyLimitMinutes
            return if (minutes <= 0) 0L else minutes * 60L + creditSecondsDaily.toLong()
        }

    /** Total seconds allowed in the closest limit's period (0 when there is no limit). */
    val allowedSeconds: Double get() = limitingAllowedSeconds ?: dailyAllowedSeconds.toDouble()

    /** "daily", "weekly", ... */
    val periodLabel: String get() = limitingPeriod?.takeIf { it.isNotEmpty() }?.lowercase() ?: "daily"
}

/** Parses an ISO UTC time from the plugin; null for empty, the "not set" date 0001-01-01, or unusable text. */
internal fun parseUtc(text: String?): Instant? {
    val t = text?.trim().orEmpty()
    if (t.isEmpty() || t.startsWith("0001-01-01")) return null
    return try {
        Instant.parse(t)
    } catch (e: Exception) {
        try {
            java.time.LocalDateTime.parse(t).toInstant(java.time.ZoneOffset.UTC)
        } catch (e2: Exception) {
            null
        }
    }
}

/** A [UserStatus] with the moment it was received, so the countdown and the playback position can move between updates. */
data class UserCard(
    val status: UserStatus,
    val receivedAtMs: Long,
) {
    val playing: Boolean get() = status.nowPlaying != null
    val paused: Boolean get() = status.nowPlaying?.isPaused == true

    /** True while the plugin is counting this user's time: limited, not blocked, and actually playing. */
    fun counting(now: Instant): Boolean = playing && !paused && status.enabled && status.block(now) == "Allowed"

    /** Seconds left right now (the last report minus the time since, while counting); -1 when unlimited. */
    fun remainingNow(nowMs: Long): Double {
        val base = status.remainingSeconds
        if (base < 0) return -1.0
        val elapsed = maxOf(0L, nowMs - receivedAtMs) / 1000.0
        return maxOf(0.0, if (counting(Instant.ofEpochMilli(nowMs))) base - elapsed else base)
    }

    /** Playback position in ticks right now. */
    fun positionTicksNow(nowMs: Long): Long {
        val np = status.nowPlaying ?: return 0L
        val base = np.positionTicks
        return if (np.isPaused) base else base + maxOf(0L, nowMs - receivedAtMs) * 10_000L
    }
}

/** Plain-language texts for the Hall Monitor cards. */
object WatchText {
    /** "1 h 05 min", "42 min", "9 min 30 s", "45 s". Negative counts as zero. */
    fun duration(seconds: Double): String {
        val total = maxOf(0.0, Math.floor(seconds)).toLong()
        val hours = total / 3600
        val minutes = (total % 3600) / 60
        val secs = total % 60
        return when {
            hours > 0 -> "%d h %02d min".format(java.util.Locale.ROOT, hours, minutes)
            minutes >= 10 -> "$minutes min"
            minutes >= 1 && secs == 0L -> "$minutes min"
            minutes >= 1 -> "%d min %02d s".format(java.util.Locale.ROOT, minutes, secs)
            else -> "$secs s"
        }
    }

    /**
     * Time LEFT. Below 10 minutes it counts down in seconds like [duration]; from 10 minutes up the minutes round UP, so a limit that
     * was just extended by 15 minutes reads "15 min" and not "14 min" (playback can run a moment past the limit, which leaves
     * 14 min 59 s). Time used and totals keep rounding down ([duration]), because that is the honest direction for them.
     */
    fun durationLeft(seconds: Double): String {
        val total = maxOf(0.0, seconds)
        if (total < 600.0) return duration(total)
        val minutes = Math.ceil(total / 60.0).toLong()
        val hours = minutes / 60
        val rest = minutes % 60
        return if (hours > 0) "%d h %02d min".format(java.util.Locale.ROOT, hours, rest) else "$rest min"
    }

    /** Playback position like Emby shows it: "7:05" or "1:02:03". */
    fun clock(ticks: Long): String {
        val total = maxOf(0L, ticks) / 10_000_000L
        val hours = total / 3600
        val minutes = (total % 3600) / 60
        val secs = total % 60
        return if (hours > 0) "%d:%02d:%02d".format(java.util.Locale.ROOT, hours, minutes, secs)
        else "%d:%02d".format(java.util.Locale.ROOT, minutes, secs)
    }

    /** A total for a day, week, month or year: "0 min", "42 min", "3 h 05 min". Seconds are noise at this size. Negative counts as zero. */
    fun total(seconds: Double): String {
        val minutes = maxOf(0.0, Math.floor(seconds / 60.0)).toLong()
        val hours = minutes / 60
        return if (hours > 0) "%d h %02d min".format(java.util.Locale.ROOT, hours, minutes % 60) else "$minutes min"
    }

    /** "today", "this week", ... for the limiting period name. */
    fun periodPhrase(period: String?): String = when (period?.lowercase()) {
        "weekly" -> "this week"
        "monthly" -> "this month"
        "yearly" -> "this year"
        else -> "today"
    }

    /** Plain-language explanation for an HTTP error from the plugin (its error responses carry no text). */
    fun describeFailure(what: String, code: Int): String = when (code) {
        400 -> "$what: the plugin rejected the request. Minutes must be 1-43200, and the user must be an enabled limited user (time-outs also need the limiter turned on)."
        401 -> "$what: Emby did not accept your sign-in. Sign in again."
        403 -> "$what: refused. Check that \"Enable Public API\" is ticked on the plugin page and that the Hall Monitor key matches. Repeated wrong keys lock the plugin API for 5 minutes."
        404 -> "$what: not found. Is the Hall Monitor plugin installed (version 2.0 or newer), and is the server address right?"
        else -> "$what failed: HTTP $code"
    }
}

/** The most minutes the plugin accepts in one request (30 days). */
const val MAX_MINUTES = 43200

/** What the app tells the plugin as the source of a manual add or take-away, so notifications can say a parent did it. */
const val SOURCE_APP = "app"

/** The "-30 min" button: how many minutes to take away. */
object TakeAway {
    /** Hall Monitor 2.3 (API level 5) can take time from the limit itself; older plugins can only take back extra time that was added. */
    const val LEVEL_FOR_LIMIT = 5

    /**
     * [stepMinutes], or all that is left (rounded up to a whole minute) when less than that remains, so the time never goes below zero. 0 when there is
     * nothing to take away. Before plugin 2.3 the amount is also capped at the extra time that was added ([extraSeconds]).
     */
    fun minutes(stepMinutes: Int, remainingSeconds: Double, apiLevel: Int, extraSeconds: Double): Int {
        if (remainingSeconds <= 0.0) return 0
        val wanted = minOf(stepMinutes, Math.ceil(remainingSeconds / 60.0).toInt()).coerceAtLeast(1)
        if (apiLevel >= LEVEL_FOR_LIMIT) return wanted
        return minOf(wanted, (extraSeconds / 60.0).toInt()).coerceAtLeast(0)
    }
}

/** Texts for "limit off for the rest of the day". */
object SuspendText {
    /** "Limit off until 4:00 AM", or with the weekday when that is not today (in the phone's time zone). */
    fun chip(end: Instant, now: Instant, zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): String {
        val local = end.atZone(zone)
        val time = java.time.format.DateTimeFormatter.ofLocalizedTime(java.time.format.FormatStyle.SHORT).format(local)
        val sameDay = local.toLocalDate() == now.atZone(zone).toLocalDate()
        return "Limit off until " + if (sameDay) time else java.time.format.DateTimeFormatter.ofPattern("EEE").format(local) + " " + time
    }

    fun confirmOff(name: String) =
        "Lifts $name's daily, weekly, monthly and yearly limits until the reset time. Time windows and time-outs still apply."

    fun confirmOn(name: String) =
        "The limits count again at once. If $name has already used up a limit, playback is blocked right away."
}
