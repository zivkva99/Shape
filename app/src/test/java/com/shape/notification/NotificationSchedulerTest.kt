package com.shape.notification

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDateTime

class NotificationSchedulerTest {

    // 2026-07-11 is a Saturday (consistent with TrainingStatsTest).

    @Test
    fun `nextSaturdayOccurrence returns later today when now is Saturday before target time`() {
        val now = LocalDateTime.of(2026, 7, 11, 15, 0)
        val expected = LocalDateTime.of(2026, 7, 11, 20, 0)
        assertEquals(expected, NotificationScheduler.nextSaturdayOccurrence(now, hour = 20, minute = 0))
    }

    @Test
    fun `nextSaturdayOccurrence rolls to next week when now is exactly the target time on Saturday`() {
        val now = LocalDateTime.of(2026, 7, 11, 20, 0)
        val expected = LocalDateTime.of(2026, 7, 18, 20, 0)
        assertEquals(expected, NotificationScheduler.nextSaturdayOccurrence(now, hour = 20, minute = 0))
    }

    @Test
    fun `nextSaturdayOccurrence rolls to next week when now is just after target time on Saturday`() {
        val now = LocalDateTime.of(2026, 7, 11, 20, 1)
        val expected = LocalDateTime.of(2026, 7, 18, 20, 0)
        assertEquals(expected, NotificationScheduler.nextSaturdayOccurrence(now, hour = 20, minute = 0))
    }

    @Test
    fun `nextSaturdayOccurrence finds the upcoming Saturday from a non-Saturday day`() {
        val now = LocalDateTime.of(2026, 7, 12, 10, 0) // Sunday
        val expected = LocalDateTime.of(2026, 7, 18, 20, 0)
        val result = NotificationScheduler.nextSaturdayOccurrence(now, hour = 20, minute = 0)
        assertEquals(expected, result)
        assertEquals(DayOfWeek.SATURDAY, result.dayOfWeek)
    }
}
