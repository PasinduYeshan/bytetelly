package com.yeshandev.bytetelly.core

import kotlinx.coroutines.flow.Flow
import java.util.TimeZone

/**
 * What the UI and (later) persistence need from a monitoring backend, independent of how the data
 * is collected. Passive Mode implements it with Android's statistics APIs; Live Mode will implement
 * it with the VpnService engine. Every result says which [DataSource] produced it.
 */
interface UsageMonitor {
    val mode: MonitoringMode

    /** Device-wide throughput. Cold: sampling runs only while collected. */
    fun throughput(): Flow<LiveThroughput>

    /** Traffic per owner (app, system, removed, tethering) in [range]. */
    suspend fun ownerUsage(range: TimeRange): UsageReport

    /** Device-wide traffic per transport in [range]. */
    suspend fun deviceUsage(range: TimeRange): DeviceUsage

    /** Device-wide traffic per calendar day, oldest first. */
    suspend fun dailyDeviceUsage(days: Int, now: Long, zone: TimeZone): DailySeries

    /** One app's traffic per calendar day, oldest first. */
    suspend fun dailyOwnerUsage(owner: Owner.App, days: Int, now: Long, zone: TimeZone): DailySeries
}

data class DailySeries(
    val days: List<DailyUsage>,
    val coverage: Coverage,
    /** Start of the newest time bucket with traffic, if known. Bucket-granular, so approximate. */
    val lastActivityMillis: Long? = null,
    val source: DataSource = DataSource.ANDROID_HISTORY,
)
