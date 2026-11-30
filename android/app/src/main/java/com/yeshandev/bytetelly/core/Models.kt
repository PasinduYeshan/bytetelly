package com.yeshandev.bytetelly.core

/** Bytes moved in each direction. Values are never negative. */
data class Traffic(val rxBytes: Long, val txBytes: Long) {
    val totalBytes: Long get() = rxBytes + txBytes

    operator fun plus(other: Traffic) = Traffic(rxBytes + other.rxBytes, txBytes + other.txBytes)

    companion object {
        val ZERO = Traffic(0, 0)
    }
}

/** Half-open wall-clock interval [startMillis, endMillis). */
data class TimeRange(val startMillis: Long, val endMillis: Long) {
    init {
        require(endMillis >= startMillis) { "endMillis must not precede startMillis" }
    }
}

enum class Transport(val label: String) {
    WIFI("Wi-Fi"),
    ETHERNET("Ethernet"),
    CELLULAR("Mobile"),
    VPN("VPN"),
    OTHER("Other"),
    NONE("Offline"),
}

enum class MonitoringMode(val label: String) {
    PASSIVE("Passive monitoring"),
    LIVE("Live monitoring"),
}

/**
 * Where a number came from. The UI shows this so delayed history is never presented as live data,
 * and so totals from different sources are never silently added together.
 */
enum class DataSource(val description: String) {
    /** NetworkStatsManager: per-app history kept by Android. Delayed; bucketed (often 2 h per bucket). */
    ANDROID_HISTORY("Android network history (may be delayed)"),

    /** TrafficStats: device-wide counters since boot, all interfaces. Live but not per app. */
    DEVICE_COUNTERS("Live device counters (all interfaces)"),
}

/** Who a UID's traffic is attributed to. Unresolvable traffic is never assigned to a guessed app. */
sealed interface Owner {
    /** An application UID. Several packages can share one UID. */
    data class App(val uid: Int) : Owner

    /** Platform UIDs below the first application UID (system server, media, DNS, etc.). */
    data object System : Owner

    /** Traffic Android recorded for apps that have since been uninstalled. */
    data object RemovedApps : Owner

    /** Traffic Android recorded for tethering clients. */
    data object Tethering : Owner
}

data class OwnerUsage(val owner: Owner, val traffic: Traffic, val share: Float)

/** Which transports could be read for a query. Unavailable ones are shown to the user, not hidden. */
data class Coverage(val measured: Set<Transport>, val unavailable: Set<Transport>) {
    companion object {
        val NONE = Coverage(emptySet(), emptySet())
    }
}

data class UsageReport(
    val range: TimeRange,
    val owners: List<OwnerUsage>,
    val total: Traffic,
    val coverage: Coverage,
    val source: DataSource = DataSource.ANDROID_HISTORY,
)

data class DeviceUsage(
    val range: TimeRange,
    val byTransport: Map<Transport, Traffic>,
    val coverage: Coverage,
    val source: DataSource = DataSource.ANDROID_HISTORY,
) {
    val total: Traffic get() = byTransport.values.fold(Traffic.ZERO, Traffic::plus)
}

data class DailyUsage(val day: TimeRange, val traffic: Traffic)

/** Device-wide transfer rate in bytes per second. */
data class Rate(val rxBytesPerSecond: Double, val txBytesPerSecond: Double)

sealed interface LiveThroughput {
    /** The device does not expose aggregate counters (TrafficStats returned UNSUPPORTED). */
    data object Unsupported : LiveThroughput

    data class Sample(val rate: Rate) : LiveThroughput
}
