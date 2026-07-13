package com.shape.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TrainingStatsTest {

    @Test
    fun `parseDateSet returns empty set for null`() {
        assertEquals(emptySet<LocalDate>(), TrainingStats.parseDateSet(null))
    }

    @Test
    fun `parseDateSet returns empty set for blank string`() {
        assertEquals(emptySet<LocalDate>(), TrainingStats.parseDateSet(""))
    }

    @Test
    fun `parseDateSet parses a single valid date`() {
        assertEquals(setOf(LocalDate.of(2026, 7, 1)), TrainingStats.parseDateSet("2026-07-01"))
    }

    @Test
    fun `parseDateSet parses multiple comma-joined dates`() {
        val result = TrainingStats.parseDateSet("2026-07-01,2026-07-02,2026-07-03")
        assertEquals(
            setOf(LocalDate.of(2026, 7, 1), LocalDate.of(2026, 7, 2), LocalDate.of(2026, 7, 3)),
            result
        )
    }

    @Test
    fun `parseDateSet skips malformed entries without throwing`() {
        val result = TrainingStats.parseDateSet("2026-07-01,not-a-date,2026-07-03")
        assertEquals(setOf(LocalDate.of(2026, 7, 1), LocalDate.of(2026, 7, 3)), result)
    }

    @Test
    fun `addDate appends to null raw value`() {
        val result = TrainingStats.addDate(null, LocalDate.of(2026, 7, 1))
        assertEquals(setOf(LocalDate.of(2026, 7, 1)), TrainingStats.parseDateSet(result))
    }

    @Test
    fun `addDate appends to existing raw value`() {
        val result = TrainingStats.addDate("2026-07-01", LocalDate.of(2026, 7, 2))
        assertEquals(
            setOf(LocalDate.of(2026, 7, 1), LocalDate.of(2026, 7, 2)),
            TrainingStats.parseDateSet(result)
        )
    }

    @Test
    fun `addDate is idempotent for a date already present`() {
        val result = TrainingStats.addDate("2026-07-01", LocalDate.of(2026, 7, 1))
        assertEquals(setOf(LocalDate.of(2026, 7, 1)), TrainingStats.parseDateSet(result))
    }

    // 2026-07-11 is a Saturday. Sunday-start week = 2026-07-05 (Sun) .. 2026-07-11 (Sat).
    @Test
    fun `weekCount counts only dates within the Sunday-start week`() {
        val dates = setOf(
            LocalDate.of(2026, 7, 4),  // Saturday, previous week — excluded
            LocalDate.of(2026, 7, 5),  // Sunday, this week starts
            LocalDate.of(2026, 7, 8),  // Wednesday, this week
            LocalDate.of(2026, 7, 11), // Saturday, this week (today)
            LocalDate.of(2026, 7, 12)  // Sunday, next week — excluded
        )
        assertEquals(3, TrainingStats.weekCount(dates, today = LocalDate.of(2026, 7, 11)))
    }

    @Test
    fun `weekCount is zero for an empty set`() {
        assertEquals(0, TrainingStats.weekCount(emptySet(), today = LocalDate.of(2026, 7, 11)))
    }

    @Test
    fun `monthCount counts only dates within the current calendar month`() {
        val dates = setOf(
            LocalDate.of(2026, 6, 30), // previous month — excluded
            LocalDate.of(2026, 7, 1),
            LocalDate.of(2026, 7, 15),
            LocalDate.of(2026, 8, 1)   // next month — excluded
        )
        assertEquals(2, TrainingStats.monthCount(dates, today = LocalDate.of(2026, 7, 20)))
    }

    @Test
    fun `currentStreak counts consecutive days ending today when today is hit`() {
        val dates = setOf(
            LocalDate.of(2026, 7, 9),
            LocalDate.of(2026, 7, 10),
            LocalDate.of(2026, 7, 11) // today
        )
        assertEquals(3, TrainingStats.currentStreak(dates, today = LocalDate.of(2026, 7, 11)))
    }

    @Test
    fun `currentStreak counts through yesterday when today is not yet hit`() {
        val dates = setOf(
            LocalDate.of(2026, 7, 9),
            LocalDate.of(2026, 7, 10) // yesterday, today (7-11) not in set
        )
        assertEquals(2, TrainingStats.currentStreak(dates, today = LocalDate.of(2026, 7, 11)))
    }

    @Test
    fun `currentStreak is zero when yesterday was also missed`() {
        val dates = setOf(LocalDate.of(2026, 7, 5))
        assertEquals(0, TrainingStats.currentStreak(dates, today = LocalDate.of(2026, 7, 11)))
    }

    @Test
    fun `currentStreak is zero for an empty set`() {
        assertEquals(0, TrainingStats.currentStreak(emptySet(), today = LocalDate.of(2026, 7, 11)))
    }

    @Test
    fun `longestStreak finds the longest run in the whole history`() {
        val dates = setOf(
            LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 2), // run of 2
            LocalDate.of(2026, 7, 1), LocalDate.of(2026, 7, 2), LocalDate.of(2026, 7, 3) // run of 3
        )
        assertEquals(3, TrainingStats.longestStreak(dates))
    }

    @Test
    fun `longestStreak is zero for an empty set`() {
        assertEquals(0, TrainingStats.longestStreak(emptySet()))
    }

    @Test
    fun `bestMonth finds the month with the most hit-days across all history`() {
        val dates = setOf(
            LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 2), // June: 2
            LocalDate.of(2026, 7, 1), LocalDate.of(2026, 7, 2), LocalDate.of(2026, 7, 3) // July: 3
        )
        assertEquals(3, TrainingStats.bestMonth(dates))
    }

    @Test
    fun `bestMonth is zero for an empty set`() {
        assertEquals(0, TrainingStats.bestMonth(emptySet()))
    }

    // Regression guard for the self-referential record bug found in Eng review:
    // comparing currentStreak() to longestStreak() over the SAME dates can never be
    // true, because the in-progress run is baked into both sides of the comparison.
    // A first-ever streak reaching day 5 must be flagged as a new record.
    @Test
    fun `isNewStreakRecord is true for a first-ever in-progress streak`() {
        val dates = setOf(
            LocalDate.of(2026, 7, 7), LocalDate.of(2026, 7, 8), LocalDate.of(2026, 7, 9),
            LocalDate.of(2026, 7, 10), LocalDate.of(2026, 7, 11) // today, streak of 5
        )
        assertTrue(TrainingStats.isNewStreakRecord(dates, today = LocalDate.of(2026, 7, 11)))
    }

    @Test
    fun `isNewStreakRecord is false when the in-progress streak has not beaten a prior completed streak`() {
        val dates = setOf(
            // completed prior streak of 5, well before today, with a gap
            LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 2), LocalDate.of(2026, 6, 3),
            LocalDate.of(2026, 6, 4), LocalDate.of(2026, 6, 5),
            // in-progress streak of 3 ending today
            LocalDate.of(2026, 7, 9), LocalDate.of(2026, 7, 10), LocalDate.of(2026, 7, 11)
        )
        assertFalse(TrainingStats.isNewStreakRecord(dates, today = LocalDate.of(2026, 7, 11)))
    }

    @Test
    fun `isNewStreakRecord is true when the in-progress streak exceeds a prior completed streak`() {
        val dates = setOf(
            LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 2), LocalDate.of(2026, 6, 3), // prior streak of 3
            LocalDate.of(2026, 7, 8), LocalDate.of(2026, 7, 9), LocalDate.of(2026, 7, 10),
            LocalDate.of(2026, 7, 11) // in-progress streak of 4, today
        )
        assertTrue(TrainingStats.isNewStreakRecord(dates, today = LocalDate.of(2026, 7, 11)))
    }

    @Test
    fun `isNewStreakRecord is false on a tie, per strictly-greater Premise 6`() {
        val dates = setOf(
            LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 2),
            LocalDate.of(2026, 6, 3), LocalDate.of(2026, 6, 4), // prior streak of 4
            LocalDate.of(2026, 7, 8), LocalDate.of(2026, 7, 9),
            LocalDate.of(2026, 7, 10), LocalDate.of(2026, 7, 11) // in-progress streak of 4, today
        )
        assertFalse(TrainingStats.isNewStreakRecord(dates, today = LocalDate.of(2026, 7, 11)))
    }

    // Same self-referential bug class, for best-month.
    @Test
    fun `isNewMonthRecord is true for a first-ever month with any hits`() {
        val dates = setOf(LocalDate.of(2026, 7, 1), LocalDate.of(2026, 7, 2))
        assertTrue(TrainingStats.isNewMonthRecord(dates, today = LocalDate.of(2026, 7, 20)))
    }

    @Test
    fun `isNewMonthRecord is false when current month has not beaten a prior month`() {
        val dates = (1..10).map { LocalDate.of(2026, 6, it) }.toSet() + // June: 10 hits
            setOf(LocalDate.of(2026, 7, 1), LocalDate.of(2026, 7, 2)) // July so far: 2
        assertFalse(TrainingStats.isNewMonthRecord(dates, today = LocalDate.of(2026, 7, 20)))
    }

    @Test
    fun `isNewMonthRecord is false on a tie, per strictly-greater Premise 6`() {
        val dates = (1..4).map { LocalDate.of(2026, 6, it) }.toSet() + // June: 4 hits
            (1..4).map { LocalDate.of(2026, 7, it) }.toSet() // July so far: 4 hits
        assertFalse(TrainingStats.isNewMonthRecord(dates, today = LocalDate.of(2026, 7, 20)))
    }

    // Code-review fix: a malformed entry was being silently AND permanently dropped —
    // parseDateSet skipped it on read, then the next addDate() re-serialized only the
    // filtered set, erasing it forever with no way to observe the loss. This callback
    // lets Android call sites log it, while parseDateSet itself stays pure/testable.
    @Test
    fun `parseDateSet reports each malformed entry via the callback`() {
        val reported = mutableListOf<String>()
        TrainingStats.parseDateSet("2026-07-01,not-a-date,also-bad") { reported += it }
        assertEquals(listOf("not-a-date", "also-bad"), reported)
    }

    @Test
    fun `parseDateSet does not invoke the callback when everything parses`() {
        val reported = mutableListOf<String>()
        TrainingStats.parseDateSet("2026-07-01,2026-07-02") { reported += it }
        assertEquals(emptyList<String>(), reported)
    }

    @Test
    fun `addDate forwards malformed-entry reports from the underlying parse`() {
        val reported = mutableListOf<String>()
        TrainingStats.addDate("2026-07-01,garbage", LocalDate.of(2026, 7, 2)) { reported += it }
        assertEquals(listOf("garbage"), reported)
    }

    // Code-review fix: the notification text ran two clauses together with no
    // punctuation when both a streak and a month record fired, and the exact wording
    // had already drifted from what StatsScreen shows for the same event. One shared,
    // tested function is now the single source of truth for this text.
    @Test
    fun `recordSuffix is empty when not a record`() {
        assertEquals("", TrainingStats.recordSuffix(isRecord = false, label = "record"))
    }

    @Test
    fun `recordSuffix names the record type`() {
        assertEquals(" — new record!", TrainingStats.recordSuffix(isRecord = true, label = "record"))
        assertEquals(" — new best month!", TrainingStats.recordSuffix(isRecord = true, label = "best month"))
    }

    @Test
    fun `weeklySummaryText has no record callouts when nothing is a record`() {
        val text = TrainingStats.weeklySummaryText(
            weekCount = 4, monthCount = 12, streak = 4, isStreakRecord = false, isMonthRecord = false
        )
        assertEquals("4 days this week, 12 this month. Streak: 4 days", text)
    }

    @Test
    fun `weeklySummaryText pluralizes a single day correctly`() {
        val text = TrainingStats.weeklySummaryText(
            weekCount = 1, monthCount = 1, streak = 1, isStreakRecord = false, isMonthRecord = false
        )
        assertEquals("1 day this week, 1 this month. Streak: 1 day", text)
    }

    @Test
    fun `weeklySummaryText joins a month record onto the streak clause with a period, not a run-on`() {
        val text = TrainingStats.weeklySummaryText(
            weekCount = 4, monthCount = 12, streak = 4, isStreakRecord = false, isMonthRecord = true
        )
        assertEquals("4 days this week, 12 this month. Streak: 4 days. New best month!", text)
    }

    @Test
    fun `weeklySummaryText handles both a streak record and a month record without double punctuation`() {
        val text = TrainingStats.weeklySummaryText(
            weekCount = 5, monthCount = 20, streak = 9, isStreakRecord = true, isMonthRecord = true
        )
        assertEquals("5 days this week, 20 this month. Streak: 9 days — new record! New best month!", text)
    }
}
