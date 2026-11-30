package com.yeshandev.bytetelly.data

import com.yeshandev.bytetelly.core.Coverage
import com.yeshandev.bytetelly.core.DailySeries
import com.yeshandev.bytetelly.core.DailyUsage
import com.yeshandev.bytetelly.core.DeviceUsage
import com.yeshandev.bytetelly.core.LiveThroughput
import com.yeshandev.bytetelly.core.MonitoringMode
import com.yeshandev.bytetelly.core.Owner
import com.yeshandev.bytetelly.core.TimeRange
import com.yeshandev.bytetelly.core.TimeRanges
import com.yeshandev.bytetelly.core.Traffic
import com.yeshandev.bytetelly.core.Transport
import com.yeshandev.bytetelly.core.UsageAggregator
import com.yeshandev.bytetelly.core.UsageMonitor
import com.yeshandev.bytetelly.core.UsageReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.TimeZone

/**
 * Passive Mode: no VPN, no traffic interception. Per-app numbers come from Android's network
 * history; the live rate is device-wide only. Nothing here runs unless the UI asks for it.
 */
class PassiveMonitor(
    private val reader: SystemUsageReader,
    private val sampler: DeviceThroughputSampler,
) : UsageMonitor {

    override val mode = MonitoringMode.PASSIVE

    override fun throughput(): Flow<LiveThroughput> = sampler.samples()

    override suspend fun ownerUsage(range: TimeRange): UsageReport = withContext(Dispatchers.IO) {
        val (entries, coverage) = reader.perUid(range)
        val owners = UsageAggregator.aggregate(entries)
        UsageReport(range, owners, owners.fold(Traffic.ZERO) { a, o -> a + o.traffic }, coverage)
    }

    override suspend fun deviceUsage(range: TimeRange): DeviceUsage = withContext(Dispatchers.IO) {
        reader.device(range)
    }

    override suspend fun dailyDeviceUsage(days: Int, now: Long, zone: TimeZone): DailySeries =
        withContext(Dispatchers.IO) {
            val measured = LinkedHashSet<Transport>()
            val unavailable = LinkedHashSet<Transport>()
            val series = TimeRanges.dailyRanges(days, now, zone).map { day ->
                val usage = reader.device(day)
                measured += usage.coverage.measured
                unavailable += usage.coverage.unavailable
                DailyUsage(day, usage.total)
            }
            DailySeries(series, Coverage(measured, unavailable - measured))
        }

    override suspend fun dailyOwnerUsage(owner: Owner.App, days: Int, now: Long, zone: TimeZone): DailySeries =
        withContext(Dispatchers.IO) {
            val ranges = TimeRanges.dailyRanges(days, now, zone)
            // Android's time-series query only returns buckets that end before the query's end time, so
            // asking up to "now" drops the bucket in progress (today's latest traffic). Query past now;
            // buckets cannot start in the future, and dailyTotals() still assigns them to today.
            val (buckets, coverage) = reader.uidSeries(owner.uid, TimeRange(ranges.first().startMillis, now + SERIES_LOOKAHEAD_MILLIS))
            DailySeries(
                days = UsageAggregator.dailyTotals(ranges, buckets),
                coverage = coverage,
                lastActivityMillis = buckets.filter { it.second.totalBytes > 0 }.maxOfOrNull { it.first },
            )
        }

    private companion object {
        /** Longer than Android's per-UID bucket (2 h), so the current bucket is always included. */
        const val SERIES_LOOKAHEAD_MILLIS = 6 * 60 * 60 * 1000L
    }
}
