package com.yeshandev.bytetelly.core

import java.util.Calendar
import java.util.TimeZone

/** The days of one calendar month that fall inside a daily series. [month] is 0-based, as in [Calendar]. */
data class MonthUsage(val year: Int, val month: Int, val days: List<DailyUsage>) {
    val total: Traffic get() = days.fold(Traffic.ZERO) { a, d -> a + d.traffic }
    val averagePerDay: Long get() = if (days.isEmpty()) 0 else total.totalBytes / days.size

    /** Day of the month of the first and last day in the series. */
    fun firstDay(zone: TimeZone): Int = dayOfMonth(days.first().day.startMillis, zone)
    fun lastDay(zone: TimeZone): Int = dayOfMonth(days.last().day.startMillis, zone)

    private fun dayOfMonth(millis: Long, zone: TimeZone) =
        Calendar.getInstance(zone).run { timeInMillis = millis; get(Calendar.DAY_OF_MONTH) }
}

object Months {
    /** Splits [days], oldest first, into calendar months in [zone], keeping their order. */
    fun split(days: List<DailyUsage>, zone: TimeZone): List<MonthUsage> {
        val cal = Calendar.getInstance(zone)
        val out = mutableListOf<MonthUsage>()
        var key: Pair<Int, Int>? = null
        var current = mutableListOf<DailyUsage>()
        for (d in days) {
            cal.timeInMillis = d.day.startMillis
            val k = cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
            if (k != key) {
                key?.let { out += MonthUsage(it.first, it.second, current) }
                key = k
                current = mutableListOf()
            }
            current += d
        }
        key?.let { out += MonthUsage(it.first, it.second, current) }
        return out
    }
}
