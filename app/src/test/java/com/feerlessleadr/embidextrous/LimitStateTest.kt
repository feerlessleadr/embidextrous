package com.feerlessleadr.embidextrous

import com.feerlessleadr.embidextrous.data.AppJson
import com.feerlessleadr.embidextrous.data.INFINITY
import com.feerlessleadr.embidextrous.data.LimitKind
import com.feerlessleadr.embidextrous.data.SuspendText
import com.feerlessleadr.embidextrous.data.UserStatus
import com.feerlessleadr.embidextrous.data.friendlyWhen
import com.feerlessleadr.embidextrous.data.limitView
import com.feerlessleadr.embidextrous.data.timeLeftText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class LimitStateTest {
    private val now = Instant.parse("2026-10-10T12:00:00Z")
    private val utc = ZoneId.of("UTC")

    private fun row(extra: String = "", enabled: Boolean = true) = AppJson.decodeFromString(
        UserStatus.serializer(),
        """{"UserId":"u1","Username":"Kid","IsEnabled":$enabled,"BlockReason":"Allowed","LimitingAllowedSeconds":3600,"LimitingPeriod":"Daily","ApiLevel":8$extra}""",
    )

    @Test fun okLowUsedUp() {
        assertEquals(LimitKind.Ok, limitView(row(), 1800.0, now).kind)
        assertEquals(LimitKind.Low, limitView(row(), 120.0, now).kind)
        assertEquals(LimitKind.UsedUp, limitView(row(), 0.0, now).kind)
        assertEquals(LimitKind.NoLimit, limitView(row(), -1.0, now).kind)
        assertEquals(LimitKind.SwitchedOff, limitView(row(enabled = false), 0.0, now).kind)
    }

    @Test fun limitOffWinsOverUsedUpAndShowsInfinity() {
        val u = row(""","LimitsSuspendedUntil":"2026-10-11T08:00:00Z"""")
        val v = limitView(u, 0.0, now)
        assertEquals(LimitKind.LimitOff, v.kind)
        assertNotNull(v.offUntil)
        assertEquals(INFINITY, timeLeftText(v, 0.0))
    }

    @Test fun expiredOffIsUsedUpAgain() {
        val u = row(""","LimitsSuspendedUntil":"2026-10-10T11:00:00Z"""")
        assertEquals(LimitKind.UsedUp, limitView(u, 0.0, now).kind)
        assertEquals("No time left", timeLeftText(limitView(u, 0.0, now), 0.0))
    }

    @Test fun blockersStayVisibleWhileOff() {
        val window = row(""","LimitsSuspendedUntil":"2026-10-11T08:00:00Z"""").copy(blockReason = "OutsideTimeWindow")
        val v = limitView(window, 0.0, now)
        assertEquals(LimitKind.LimitOff, v.kind)
        assertTrue(v.outsideWindow)
        val timedOut = row(""","LimitsSuspendedUntil":"2026-10-11T08:00:00Z","TimeOutUntil":"2026-10-10T13:00:00Z"""")
        assertNotNull(limitView(timedOut, 0.0, now).timeOutUntil)
    }

    @Test fun noDateGarbageWhenNotOff() {
        assertNull(limitView(row(), 600.0, now).offUntil)
        assertEquals("10 min left", timeLeftText(limitView(row(), 600.0, now), 600.0))
    }

    @Test fun friendlyDates() {
        assertEquals("today 8:00 PM", friendlyWhen(Instant.parse("2026-10-10T20:00:00Z"), now, utc).replace('\u202F', ' '))
        assertEquals("tomorrow 3:00 AM", friendlyWhen(Instant.parse("2026-10-11T03:00:00Z"), now, utc).replace('\u202F', ' '))
        assertTrue(friendlyWhen(Instant.parse("2026-10-13T03:00:00Z"), now, utc).startsWith("Tue"))
        assertTrue(SuspendText.chip(Instant.parse("2026-10-11T03:00:00Z"), now, utc).startsWith("Limit off until tomorrow"))
    }
}
