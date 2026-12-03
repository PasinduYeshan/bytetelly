package com.yeshandev.bytetelly.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.TimeZone

class MonthsTest {
    private val ny = TimeZone.getTimeZone("America/New_York")

    @Test fun splitsNinetyDaysIntoCalendarMonths() {
        // 2026-12-03 15:00 local: 90 days run from 5 September to 3 December.
        val now = java.util.Calendar.getInstance(ny).run { clear(); set(2026, 11, 3, 15, 0, 0); timeInMillis }
        val days = TimeRanges.dailyRanges(90, now, ny).map { DailyUsage(it, Traffic(1_000, 100)) }

        val months = Months.split(days, ny)

        assertEquals(listOf(8, 9, 10, 11), months.map { it.month })
        assertEquals(listOf(26, 31, 30, 3), months.map { it.days.size })
        assertEquals(5, months.first().firstDay(ny))
        assertEquals(30, months.first().lastDay(ny))
        assertEquals(Traffic(3_000, 300), months.last().total)
        assertEquals(1_100L, months.last().averagePerDay)
    }

    @Test fun emptySeriesHasNoMonths() {
        assertEquals(emptyList<MonthUsage>(), Months.split(emptyList(), ny))
    }
}
