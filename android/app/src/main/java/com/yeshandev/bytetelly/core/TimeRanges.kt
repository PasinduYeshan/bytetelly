package com.yeshandev.bytetelly.core

import java.util.Calendar
import java.util.TimeZone

/**
 * Wall-clock ranges for history and reporting. Uses the device time zone and calendar days,
 * so DST days are 23 or 25 hours long. (Transfer rates use monotonic time instead; see [RateCalculator].)
 */
object TimeRanges {

    fun startOfDay(millis: Long, zone: TimeZone): Long =
        Calendar.getInstance(zone).run {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            timeInMillis
        }

    private fun addDays(dayStart: Long, days: Int, zone: TimeZone): Long =
        Calendar.getInstance(zone).run {
            timeInMillis = dayStart
            add(Calendar.DAY_OF_MONTH, days)
            timeInMillis
        }

    fun today(now: Long, zone: TimeZone) = TimeRange(startOfDay(now, zone), now)

    fun yesterday(now: Long, zone: TimeZone): TimeRange {
        val today = startOfDay(now, zone)
        return TimeRange(addDays(today, -1, zone), today)
    }

    /** The last [days] calendar days including today, ending now. `lastDays(1)` equals [today]. */
    fun lastDays(days: Int, now: Long, zone: TimeZone): TimeRange {
        require(days >= 1)
        return TimeRange(addDays(startOfDay(now, zone), -(days - 1), zone), now)
    }

    fun startOfMonth(millis: Long, zone: TimeZone): Long =
        Calendar.getInstance(zone).run {
            timeInMillis = startOfDay(millis, zone)
            set(Calendar.DAY_OF_MONTH, 1)
            timeInMillis
        }

    /** From the first day of the current calendar month until now. */
    fun thisMonth(now: Long, zone: TimeZone) = TimeRange(startOfMonth(now, zone), now)

    /** The whole previous calendar month. */
    fun lastMonth(now: Long, zone: TimeZone): TimeRange {
        val thisStart = startOfMonth(now, zone)
        val lastStart = Calendar.getInstance(zone).run {
            timeInMillis = thisStart
            add(Calendar.MONTH, -1)
            timeInMillis
        }
        return TimeRange(lastStart, thisStart)
    }

    /** One range per calendar day, oldest first; the last one is today and ends at [now]. */
    fun dailyRanges(days: Int, now: Long, zone: TimeZone): List<TimeRange> {
        require(days >= 1)
        val today = startOfDay(now, zone)
        return (days - 1 downTo 0).map { back ->
            val start = addDays(today, -back, zone)
            val end = if (back == 0) now else addDays(start, 1, zone)
            TimeRange(start, end)
        }
    }

    /** Index of the range in [days] containing [millis], or -1. */
    fun indexOfDay(days: List<TimeRange>, millis: Long): Int =
        days.indexOfFirst { millis >= it.startMillis && millis < it.endMillis }
}
