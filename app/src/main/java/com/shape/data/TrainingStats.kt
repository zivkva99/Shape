package com.shape.data

import java.time.LocalDate
import java.time.format.DateTimeParseException

object TrainingStats {

    // onMalformedEntry defaults to a no-op so this stays a pure, Android-free function
    // (android.util.Log throws when called from a plain JVM unit test). Android call
    // sites pass a Log-based callback so a dropped entry is at least observable,
    // instead of being silently and permanently lost on the next addDate() write.
    fun parseDateSet(raw: String?, onMalformedEntry: (String) -> Unit = {}): Set<LocalDate> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(",")
            .mapNotNull { entry ->
                try {
                    LocalDate.parse(entry.trim())
                } catch (e: DateTimeParseException) {
                    onMalformedEntry(entry)
                    null
                }
            }
            .toSet()
    }

    fun addDate(raw: String?, date: LocalDate, onMalformedEntry: (String) -> Unit = {}): String =
        (parseDateSet(raw, onMalformedEntry) + date).sorted().joinToString(",")

    // Single source of truth for record-callout wording, shared by the notification
    // and the stats screen so they can't silently drift apart (code-review finding).
    fun recordSuffix(isRecord: Boolean, label: String): String =
        if (isRecord) " — new $label!" else ""

    // Builds the full Saturday notification text. Previously this was hand-built
    // separately in WeeklySummaryReceiver and ran two clauses together with no
    // punctuation when both a streak and a month record fired in the same week.
    fun weeklySummaryText(
        weekCount: Int,
        monthCount: Int,
        streak: Int,
        isStreakRecord: Boolean,
        isMonthRecord: Boolean
    ): String {
        val streakClause = "Streak: $streak day${if (streak == 1) "" else "s"}" + recordSuffix(isStreakRecord, "record")
        val tail = when {
            !isMonthRecord -> streakClause
            streakClause.endsWith("!") -> "$streakClause New best month!"
            else -> "$streakClause. New best month!"
        }
        return "$weekCount day${if (weekCount == 1) "" else "s"} this week, $monthCount this month. $tail"
    }

    // Sunday-start, hardcoded regardless of device locale (Premise 5) — never derive
    // from WeekFields.of(Locale.getDefault()), which would silently shift week
    // boundaries on non-US-locale devices.
    fun weekCount(dates: Set<LocalDate>, today: LocalDate): Int {
        val daysSinceSunday = today.dayOfWeek.value % 7 // Mon=1..Sun=7 -> Sun=0..Sat=6
        val weekStart = today.minusDays(daysSinceSunday.toLong())
        val weekEnd = weekStart.plusDays(6)
        return dates.count { it in weekStart..weekEnd }
    }

    fun monthCount(dates: Set<LocalDate>, today: LocalDate): Int =
        dates.count { it.year == today.year && it.month == today.month }

    // If today hasn't been hit yet, the day isn't over — the streak counts through
    // yesterday and isn't broken until midnight passes without today being hit.
    fun currentStreak(dates: Set<LocalDate>, today: LocalDate): Int =
        currentStreakDates(dates, today).size

    private fun currentStreakDates(dates: Set<LocalDate>, today: LocalDate): Set<LocalDate> {
        val anchor = if (today in dates) today else today.minusDays(1)
        val result = mutableSetOf<LocalDate>()
        var cursor = anchor
        while (cursor in dates) {
            result += cursor
            cursor = cursor.minusDays(1)
        }
        return result
    }

    fun longestStreak(dates: Set<LocalDate>): Int {
        var longest = 0
        var current = 0
        var previous: LocalDate? = null
        for (date in dates.sorted()) {
            current = if (previous != null && date == previous.plusDays(1)) current + 1 else 1
            longest = maxOf(longest, current)
            previous = date
        }
        return longest
    }

    fun bestMonth(dates: Set<LocalDate>): Int =
        dates.groupingBy { it.year to it.month }.eachCount().values.maxOrNull() ?: 0

    // "New record" (Premise 6, strictly greater) must be judged against a baseline
    // that EXCLUDES the currently in-progress streak/month. Comparing against a
    // baseline computed from the full date set is self-referential — the in-progress
    // run is included on both sides, so the comparison can never be true on the exact
    // day a record is actually set (see Eng Review Findings bug #1).
    fun isNewStreakRecord(dates: Set<LocalDate>, today: LocalDate): Boolean {
        val inProgress = currentStreakDates(dates, today)
        val baseline = longestStreak(dates - inProgress)
        return currentStreak(dates, today) > baseline
    }

    fun isNewMonthRecord(dates: Set<LocalDate>, today: LocalDate): Boolean {
        val currentMonthDates = dates.filter { it.year == today.year && it.month == today.month }.toSet()
        val baseline = bestMonth(dates - currentMonthDates)
        return monthCount(dates, today) > baseline
    }
}
