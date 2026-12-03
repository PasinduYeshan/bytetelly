package com.yeshandev.bytetelly.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class TimeRangesTest {
    private val ny = TimeZone.getTimeZone("America/New_York")

    private fun at(y: Int, m: Int, d: Int, h: Int, zone: TimeZone) = Calendar.getInstance(zone).run {
        clear(); set(y, m - 1, d, h, 0, 0); timeInMillis
    }

    @Test fun todayStartsAtLocalMidnight() {
        val now = at(2026, 11, 30, 15, ny)
        assertEquals(TimeRange(at(2026, 11, 30, 0, ny), now), TimeRanges.today(now, ny))
    }

    @Test fun yesterdayIsTheFullPreviousDay() {
        val now = at(2026, 11, 30, 15, ny)
        assertEquals(TimeRange(at(2026, 11, 29, 0, ny), at(2026, 11, 30, 0, ny)), TimeRanges.yesterday(now, ny))
    }

    @Test fun dstDayIsTwentyFiveHoursLong() {
        // US DST ended on 2026-11-01.
        val now = at(2026, 11, 2, 12, ny)
        val days = TimeRanges.dailyRanges(2, now, ny)
        assertEquals(25 * 3_600_000L, days[0].endMillis - days[0].startMillis)
        assertEquals(days[0].endMillis, days[1].startMillis)
        assertEquals(now, days[1].endMillis)
    }

    @Test fun lastDaysIncludesToday() {
        val now = at(2026, 11, 30, 15, ny)
        assertEquals(TimeRanges.today(now, ny), TimeRanges.lastDays(1, now, ny))
        assertEquals(at(2026, 11, 24, 0, ny), TimeRanges.lastDays(7, now, ny).startMillis)
    }

    @Test fun dailyRangesAreContiguousAndOldestFirst() {
        val now = at(2026, 11, 30, 15, ny)
        val days = TimeRanges.dailyRanges(30, now, ny)
        assertEquals(30, days.size)
        days.zipWithNext().forEach { (a, b) -> assertEquals(a.endMillis, b.startMillis) }
        assertEquals(at(2026, 11, 1, 0, ny), days.first().startMillis)
    }

    @Test fun thisMonthStartsOnTheFirst() {
        val now = at(2026, 12, 3, 15, ny)
        assertEquals(TimeRange(at(2026, 12, 1, 0, ny), now), TimeRanges.thisMonth(now, ny))
    }

    @Test fun lastMonthIsTheWholePreviousMonthAcrossAYearBoundary() {
        val now = at(2027, 1, 15, 9, ny)
        assertEquals(TimeRange(at(2026, 12, 1, 0, ny), at(2027, 1, 1, 0, ny)), TimeRanges.lastMonth(now, ny))
    }

    @Test fun ninetyDaysCoversAndroidsRetention() {
        val now = at(2026, 12, 3, 15, ny)
        val days = TimeRanges.dailyRanges(90, now, ny)
        assertEquals(90, days.size)
        assertEquals(at(2026, 9, 5, 0, ny), days.first().startMillis)
    }
}
