package com.feerlessleadr.embidextrous.data

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** The infinity sign shown instead of a time left while a limit is off for the day. */
const val INFINITY = "\u221E"

/**
 * What a user's limit looks like right now, worked out in ONE place so the Hall Monitor card, Home, the right panel, the widget and the notifications
 * all say the same thing. The plugin keeps reporting the real numbers while a limit is off (so "remaining" can be 0); this is what makes sense of them.
 */
enum class LimitKind { SwitchedOff, NoLimit, LimitOff, UsedUp, Low, Ok }

/**
 * [kind] says what the limit itself is doing. [offUntil] is set while the limit is off for the day. [timeOutUntil] and [outsideWindow] are things that
 * still block while a limit is off, so they are kept apart from [kind] and the screens show them next to it.
 */
data class LimitView(val kind: LimitKind, val offUntil: Instant?, val timeOutUntil: Instant?, val outsideWindow: Boolean) {
    /** True when the user has a limit that counts (not off for the day, not switched off, not unlimited). */
    val counts: Boolean get() = kind == LimitKind.UsedUp || kind == LimitKind.Low || kind == LimitKind.Ok
}

/** [remaining] is the seconds left now (negative when there is no limit), normally `UserCard.remainingNow`. */
fun limitView(status: UserStatus, remaining: Double, now: Instant): LimitView {
    val timeOut = status.activeTimeOutEnd(now)
    val window = status.block(now) == "OutsideTimeWindow"
    if (!status.enabled) return LimitView(LimitKind.SwitchedOff, null, timeOut, window)
    val off = status.suspendedUntil(now)
    val kind = when {
        off != null -> LimitKind.LimitOff
        remaining < 0 -> LimitKind.NoLimit
        remaining <= 0 -> LimitKind.UsedUp
        remaining < 300 -> LimitKind.Low
        else -> LimitKind.Ok
    }
    return LimitView(kind, off, timeOut, window)
}

/** The short text for the time left: "1 h 20 min", the infinity sign while the limit is off, "No limit". Used wherever space is tight (Home, panel, widget). */
fun timeLeftText(view: LimitView, remaining: Double): String = when (view.kind) {
    LimitKind.LimitOff -> INFINITY
    LimitKind.SwitchedOff, LimitKind.NoLimit -> "No limit"
    LimitKind.UsedUp -> "No time left"
    else -> WatchText.durationLeft(remaining) + " left"
}

/** Words for a time that is a few hours to a few days away: "today 11:00 PM", "tomorrow 3:00 AM", "Sat 3:00 AM". */
fun friendlyWhen(end: Instant, now: Instant, zone: ZoneId = ZoneId.systemDefault()): String {
    val local = end.atZone(zone)
    val time = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).format(local)
    val days = java.time.temporal.ChronoUnit.DAYS.between(now.atZone(zone).toLocalDate(), local.toLocalDate())
    return when {
        days <= 0L -> "today $time"
        days == 1L -> "tomorrow $time"
        else -> DateTimeFormatter.ofPattern("EEE").format(local) + " " + time
    }
}
