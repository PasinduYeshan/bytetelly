package com.yeshandev.bytetelly.data

import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.net.ConnectivityManager
import com.yeshandev.bytetelly.core.Coverage
import com.yeshandev.bytetelly.core.DeviceUsage
import com.yeshandev.bytetelly.core.TimeRange
import com.yeshandev.bytetelly.core.Traffic
import com.yeshandev.bytetelly.core.Transport
import com.yeshandev.bytetelly.core.UidTraffic
import java.util.concurrent.ConcurrentHashMap

/** Thrown when Usage Access has not been granted (NetworkStatsManager refused the query). */
class UsageAccessRequiredException(cause: Throwable) : Exception(cause)

/**
 * Reads Android's own network history through [NetworkStatsManager].
 *
 * Android records this data in time buckets (commonly two hours) and persists it periodically, so
 * the most recent activity can be missing or late. It is history, never live speed.
 *
 * Only Wi-Fi and Ethernet are queried. Some Android versions reject [ConnectivityManager.TYPE_ETHERNET]
 * here; such a transport is reported as unavailable in [Coverage] instead of being skipped silently.
 * Calls block on binder and disk I/O: call them off the main thread.
 */
class SystemUsageReader(context: Context) {

    private val nsm = context.getSystemService(NetworkStatsManager::class.java)

    /** Transports this OS build does not accept in NetworkStatsManager queries. */
    private val rejected = ConcurrentHashMap.newKeySet<Transport>()

    @Suppress("DEPRECATION") // NetworkStatsManager's query methods still take the legacy TYPE_* constants.
    private val queried = listOf(
        Transport.WIFI to ConnectivityManager.TYPE_WIFI,
        Transport.ETHERNET to ConnectivityManager.TYPE_ETHERNET,
    )

    /** Per-UID totals for [range], summed over the queried transports. Several entries may share a UID. */
    fun perUid(range: TimeRange): Pair<List<UidTraffic>, Coverage> {
        val out = ArrayList<UidTraffic>()
        val coverage = forEachTransport { _, type ->
            nsm.querySummary(type, null, range.startMillis, range.endMillis).use { stats ->
                val b = NetworkStats.Bucket()
                while (stats.hasNextBucket()) {
                    stats.getNextBucket(b)
                    out += UidTraffic(b.uid, Traffic(b.rxBytes.coerceAtLeast(0), b.txBytes.coerceAtLeast(0)))
                }
            }
        }
        return out to coverage
    }

    fun device(range: TimeRange): DeviceUsage {
        val byTransport = LinkedHashMap<Transport, Traffic>()
        val coverage = forEachTransport { transport, type ->
            val b: NetworkStats.Bucket? = nsm.querySummaryForDevice(type, null, range.startMillis, range.endMillis)
            byTransport[transport] = if (b == null) Traffic.ZERO
            else Traffic(b.rxBytes.coerceAtLeast(0), b.txBytes.coerceAtLeast(0))
        }
        return DeviceUsage(range, byTransport, coverage)
    }

    /** Time series for one UID: (bucket start, traffic) across the queried transports. */
    fun uidSeries(uid: Int, range: TimeRange): Pair<List<Pair<Long, Traffic>>, Coverage> {
        val out = ArrayList<Pair<Long, Traffic>>()
        val coverage = forEachTransport { _, type ->
            nsm.queryDetailsForUid(type, null, range.startMillis, range.endMillis, uid).use { stats ->
                val b = NetworkStats.Bucket()
                while (stats.hasNextBucket()) {
                    stats.getNextBucket(b)
                    out += b.startTimeStamp to Traffic(b.rxBytes.coerceAtLeast(0), b.txBytes.coerceAtLeast(0))
                }
            }
        }
        return out to coverage
    }

    private inline fun forEachTransport(block: (Transport, Int) -> Unit): Coverage {
        val measured = LinkedHashSet<Transport>()
        val unavailable = LinkedHashSet<Transport>()
        for ((transport, type) in queried) {
            if (transport in rejected) {
                unavailable += transport
                continue
            }
            try {
                block(transport, type)
                measured += transport
            } catch (e: SecurityException) {
                throw UsageAccessRequiredException(e)
            } catch (e: IllegalArgumentException) {
                // "Cannot create template for network type": this OS build does not support the type here.
                rejected += transport
                unavailable += transport
            } catch (e: RuntimeException) {
                // Binder or service failure: report as unavailable for this query only.
                unavailable += transport
            }
        }
        return Coverage(measured, unavailable)
    }

    private inline fun <T> NetworkStats.use(block: (NetworkStats) -> T): T =
        try {
            block(this)
        } finally {
            close()
        }
}
