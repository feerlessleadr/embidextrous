package com.feerlessleadr.embidextrous

import com.feerlessleadr.embidextrous.data.AppJson
import com.feerlessleadr.embidextrous.data.HallMonitorClient
import com.feerlessleadr.embidextrous.data.SuspendText
import com.feerlessleadr.embidextrous.data.UserStatus
import com.feerlessleadr.embidextrous.data.parseUtc
import com.feerlessleadr.embidextrous.notifications.percentUsed
import com.feerlessleadr.embidextrous.notifications.periodPercents
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

/** "Limit off for the rest of the day" (plugin 2.6.0.0, ApiLevel 8). */
class SuspendLimitsTest {
    private val now = Instant.parse("2026-10-10T12:00:00Z")

    private fun row(extra: String = "") =
        AppJson.decodeFromString(
            UserStatus.serializer(),
            """{"UserId":"u1","Username":"Kid","BlockReason":"Allowed","IsEnabled":true,"LimitingAllowedSeconds":3600,"SecondsRemaining":600,"LimitingPeriod":"Daily"$extra}""",
        )

    @Test
    fun missingFieldMeansNotSuspended() {
        val u = row(""","ApiLevel":7""")
        assertNull(u.limitsSuspendedUntil)
        assertFalse(u.limitsSuspended(now))
        assertFalse(u.supportsSuspend)
    }

    @Test
    fun zeroDateMeansNotSuspended() {
        val u = row(""","ApiLevel":8,"LimitsSuspendedUntil":"0001-01-01T00:00:00"""")
        assertTrue(u.supportsSuspend)
        assertFalse(u.limitsSuspended(now))
        assertNull(u.suspendedUntil(now))
    }

    @Test
    fun futureTimeIsSuspendedWithOrWithoutZone() {
        val withZ = row(""","ApiLevel":8,"LimitsSuspendedUntil":"2026-10-11T08:00:00Z"""")
        val bare = row(""","ApiLevel":8,"LimitsSuspendedUntil":"2026-10-11T08:00:00"""")
        assertEquals(Instant.parse("2026-10-11T08:00:00Z"), withZ.suspendedUntil(now))
        assertEquals(Instant.parse("2026-10-11T08:00:00Z"), bare.suspendedUntil(now))
        assertTrue(bare.limitsSuspended(now))
    }

    @Test
    fun expiryBoundary() {
        val u = row(""","ApiLevel":8,"LimitsSuspendedUntil":"2026-10-10T12:00:00Z"""")
        assertFalse(u.limitsSuspended(now)) // exactly now: over
        assertTrue(u.limitsSuspended(now.minusSeconds(1)))
    }

    @Test
    fun garbageIsNotSuspended() {
        assertNull(parseUtc("tomorrow"))
        assertNull(parseUtc(""))
        assertNull(parseUtc(null))
    }

    @Test
    fun chipShowsTimeOrWeekdayAndTime() {
        val zone = ZoneId.of("UTC")
        assertEquals("Limit off until", SuspendText.chip(Instant.parse("2026-10-10T20:00:00Z"), now, zone).substring(0, 15))
        assertFalse(SuspendText.chip(Instant.parse("2026-10-10T20:00:00Z"), now, zone).contains("Sun"))
        assertTrue(SuspendText.chip(Instant.parse("2026-10-11T04:00:00Z"), now, zone).contains("Sun"))
    }

    @Test
    fun percentAlertsStayQuietWhileSuspended() {
        val on = row(""","ApiLevel":8,"LimitsSuspendedUntil":"2099-01-01T00:00:00Z"""")
        val off = row(""","ApiLevel":8""")
        assertNull(percentUsed(on))
        assertTrue(periodPercents(on).isEmpty())
        assertNotNull(percentUsed(off))
        assertTrue(periodPercents(off).isNotEmpty())
    }

    @Test
    fun suspendAndResumePostTheUserIdAndSource() = runTest {
        val server = MockWebServer()
        server.start()
        try {
            repeat(2) { server.enqueue(MockResponse().setResponseCode(204)) }
            val c = HallMonitorClient(server.url("/").toString().trimEnd('/'), "tok-123", "plugin-key-abc")
            c.suspendLimits("u1")
            c.resumeLimits("u1")
            val a = server.takeRequest()
            val b = server.takeRequest()
            assertEquals("/emby/HallMonitor/Public/SuspendLimits", a.path)
            assertEquals("/emby/HallMonitor/Public/ResumeLimits", b.path)
            assertEquals("POST", a.method)
            assertEquals("plugin-key-abc", a.getHeader("X-HallMonitor-Api-Key"))
            assertEquals("tok-123", a.getHeader("X-Emby-Token"))
            val body = a.body.readUtf8()
            assertTrue(body.contains("\"UserId\":\"u1\""))
            assertTrue(body.contains("\"Source\":\"app\""))
        } finally {
            server.shutdown()
        }
    }
}
