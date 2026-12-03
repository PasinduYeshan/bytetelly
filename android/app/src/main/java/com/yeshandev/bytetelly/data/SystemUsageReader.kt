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
 * Only Wi-Fi and Ethernet are queried. The public API accepts only Wi-Fi and mobile: up to Android 12 an
 * unsupported type throws IllegalArgumentException, and from Android 13 querySummary and
 * querySummaryForDevice return null instead. Either way the transport is reported as unavailable in
 * [Coverage] instead of being counted as zero or skipped silently.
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
            val stats: NetworkStats? = nsm.querySummary(type, null, range.startMillis, range.endMillis)
            stats?.use {
                val b = NetworkStats.Bucket()
                while (it.hasNextBucket()) {
                    it.getNextBucket(b)
                    out += UidTraffic(b.uid, Traffic(b.rxBytes.coerceAtLeast(0), b.txBytes.coerceAtLeast(0)))
                }
            }
            stats != null
        }
        return out to coverage
    }

    fun device(range: TimeRange): DeviceUsage {
        val byTransport = LinkedHashMap<Transport, Traffic>()
        val coverage = forEachTransport { transport, type ->
            val b: NetworkStats.Bucket? = nsm.querySummaryForDevice(type, null, range.startMillis, range.endMillis)
            if (b != null) byTransport[transport] = Traffic(b.rxBytes.coerceAtLeast(0), b.txBytes.coerceAtLeast(0))
            b != null
        }
        return DeviceUsage(range, byTransport, coverage)
    }

    /** Time series for one UID: (bucket start, traffic) across the queried transports. */
    fun uidSeries(uid: Int, range: TimeRange): Pair<List<Pair<Long, Traffic>>, Coverage> {
        val out = ArrayList<Pair<Long, Traffic>>()
        val coverage = forEachTransport { _, type ->
            val stats: NetworkStats? = nsm.queryDetailsForUid(type, null, range.startMillis, range.endMillis, uid)
            stats?.use {
                val b = NetworkStats.Bucket()
                while (it.hasNextBucket()) {
                    it.getNextBucket(b)
                    out += b.startTimeStamp to Traffic(b.rxBytes.coerceAtLeast(0), b.txBytes.coerceAtLeast(0))
                }
            }
            stats != null
        }
        return out to coverage
    }

    /** Runs [block] per transport. [block] returns false when Android gave no answer (null). */
    private inline fun forEachTransport(block: (Transport, Int) -> Boolean): Coverage {
        val measured = LinkedHashSet<Transport>()
        val unavailable = LinkedHashSet<Transport>()
        for ((transport, type) in queried) {
            if (transport in rejected) {
                unavailable += transport
                continue
            }
            try {
                if (block(transport, type)) {
                    measured += transport
                } else if (transport == Transport.WIFI) {
                    // Wi-Fi is always supported, so no answer means no recorded traffic.
                    measured += transport
                } else {
                    // Android 13+: null means this network type is not supported by the public API.
                    rejected += transport
                    unavailable += transport
                }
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
