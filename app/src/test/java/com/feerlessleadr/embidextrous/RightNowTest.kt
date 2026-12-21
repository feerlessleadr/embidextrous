package com.feerlessleadr.embidextrous

import com.feerlessleadr.embidextrous.data.AppJson
import com.feerlessleadr.embidextrous.data.UserCard
import com.feerlessleadr.embidextrous.data.UserStatus
import com.feerlessleadr.embidextrous.data.usersNow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class RightNowTest {
    private val nowMs = Instant.parse("2026-10-10T12:00:00Z").toEpochMilli()

    private fun card(name: String, remaining: Int, extra: String = ""): UserCard {
        val s = AppJson.decodeFromString(
            UserStatus.serializer(),
            """{"UserId":"$name","Username":"$name","IsEnabled":true,"BlockReason":"Allowed","LimitingAllowedSeconds":3600,"SecondsRemaining":$remaining,"ApiLevel":8$extra}""",
        )
        return UserCard(s, nowMs)
    }

    @Test fun nobodyMeansEmpty() {
        assertTrue(usersNow(emptyList(), nowMs).isEmpty)
        assertTrue(usersNow(listOf(card("a", 1800)), nowMs).isEmpty)
    }

    @Test fun sortsIntoSituations() {
        val used = card("used", 0)
        val off = card("off", 0, ""","LimitsSuspendedUntil":"2026-10-11T08:00:00Z"""")
        val timed = card("timed", 900, ""","TimeOutUntil":"2026-10-10T13:00:00Z"""")
        val u = usersNow(listOf(used, off, timed), nowMs)
        assertEquals(listOf("used"), u.usedUp.map { it.status.username })
        assertEquals(listOf("off"), u.limitOff.map { it.status.username })
        assertEquals(listOf("timed"), u.timedOut.map { it.status.username })
    }

    @Test fun limitOffIsNotUsedUp() {
        val off = card("off", 0, ""","LimitsSuspendedUntil":"2026-10-11T08:00:00Z"""")
        assertTrue(usersNow(listOf(off), nowMs).usedUp.isEmpty())
    }
}
