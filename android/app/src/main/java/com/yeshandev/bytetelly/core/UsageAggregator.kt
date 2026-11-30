package com.yeshandev.bytetelly.core

/** Traffic Android reported for one UID (possibly one of several buckets for that UID). */
data class UidTraffic(val uid: Int, val traffic: Traffic)

object UsageAggregator {
    // Mirrors android.app.usage.NetworkStats.Bucket.UID_REMOVED / UID_TETHERING and
    // android.os.Process.FIRST_APPLICATION_UID / UserHandle.PER_USER_RANGE, kept here so this
    // logic stays plain JVM code that unit tests can run without Android.
    const val UID_REMOVED = -4
    const val UID_TETHERING = -5
    const val FIRST_APPLICATION_UID = 10_000
    private const val PER_USER_RANGE = 100_000

    fun ownerOf(uid: Int): Owner = when {
        uid == UID_REMOVED -> Owner.RemovedApps
        uid == UID_TETHERING -> Owner.Tethering
        uid < 0 -> Owner.System
        uid % PER_USER_RANGE < FIRST_APPLICATION_UID -> Owner.System
        else -> Owner.App(uid)
    }

    /**
     * Groups UID buckets by owner and computes each owner's share of the total.
     * Owners with no traffic are dropped. Sorted by total bytes, largest first;
     * ties are ordered deterministically so the list does not shuffle between refreshes.
     */
    fun aggregate(entries: List<UidTraffic>): List<OwnerUsage> {
        val byOwner = LinkedHashMap<Owner, Traffic>()
        for (e in entries) {
            val owner = ownerOf(e.uid)
            byOwner[owner] = (byOwner[owner] ?: Traffic.ZERO) + e.traffic
        }
        val total = byOwner.values.sumOf { it.totalBytes }
        return byOwner
            .filter { it.value.totalBytes > 0 }
            .map { (owner, traffic) ->
                OwnerUsage(owner, traffic, if (total == 0L) 0f else traffic.totalBytes.toFloat() / total)
            }
            .sortedWith(compareByDescending<OwnerUsage> { it.traffic.totalBytes }.thenBy { stableKey(it.owner) })
    }

    /** Assigns time-series buckets to the day in which each bucket starts. */
    fun dailyTotals(days: List<TimeRange>, buckets: List<Pair<Long, Traffic>>): List<DailyUsage> {
        val sums = Array(days.size) { Traffic.ZERO }
        for ((start, traffic) in buckets) {
            val i = TimeRanges.indexOfDay(days, start)
            if (i >= 0) sums[i] = sums[i] + traffic
        }
        return days.mapIndexed { i, d -> DailyUsage(d, sums[i]) }
    }

    fun stableKey(owner: Owner): Long = when (owner) {
        is Owner.App -> owner.uid.toLong()
        Owner.System -> -1
        Owner.RemovedApps -> -4
        Owner.Tethering -> -5
    }
}
