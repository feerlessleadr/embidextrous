package com.feerlessleadr.embidextrous.data

import java.time.Instant

/**
 * What the "Right now" panel says about the limited users: sorted into the few situations a parent can act on, so the panel shows situations and
 * not a list of everyone. A user can be in more than one (playing and limit off), but is only "used up" or "timed out" when that really blocks.
 */
data class UsersNow(
    val playing: List<UserCard>,
    val usedUp: List<UserCard>,
    val timedOut: List<UserCard>,
    val limitOff: List<UserCard>,
) {
    val isEmpty: Boolean get() = playing.isEmpty() && usedUp.isEmpty() && timedOut.isEmpty() && limitOff.isEmpty()
}

fun usersNow(cards: List<UserCard>, nowMs: Long): UsersNow {
    val now = Instant.ofEpochMilli(nowMs)
    val views = cards.map { it to limitView(it.status, it.remainingNow(nowMs), now) }
    return UsersNow(
        playing = cards.filter { it.playing },
        usedUp = views.filter { (card, v) -> v.kind == LimitKind.UsedUp && v.timeOutUntil == null && card.status.enabled }.map { it.first },
        timedOut = views.filter { (_, v) -> v.timeOutUntil != null }.map { it.first },
        limitOff = views.filter { (_, v) -> v.kind == LimitKind.LimitOff }.map { it.first },
    )
}
