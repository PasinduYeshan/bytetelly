package com.yeshandev.bytetelly.core

/** A reading of cumulative byte counters, taken at a monotonic timestamp (elapsedRealtimeNanos). */
data class CounterSample(val elapsedNanos: Long, val rxBytes: Long, val txBytes: Long)

/**
 * Turns successive cumulative counter readings into rates.
 *
 * - Uses the monotonic clock, so wall-clock changes never produce spikes or negative rates.
 * - Divides by the real elapsed time, so a late timer tick does not inflate the rate.
 * - If a counter goes backwards (interface reset, counter wrap), that interval reports 0 for the
 *   affected direction and the new reading becomes the baseline.
 */
class RateCalculator {
    private var previous: CounterSample? = null

    /** Returns null for the first sample, or when time did not advance. */
    fun update(sample: CounterSample): Rate? {
        val prev = previous
        if (prev != null && sample.elapsedNanos <= prev.elapsedNanos) return null
        previous = sample
        if (prev == null) return null
        val seconds = (sample.elapsedNanos - prev.elapsedNanos) / 1_000_000_000.0
        val rx = (sample.rxBytes - prev.rxBytes).coerceAtLeast(0)
        val tx = (sample.txBytes - prev.txBytes).coerceAtLeast(0)
        return Rate(rx / seconds, tx / seconds)
    }

    fun reset() {
        previous = null
    }
}

/** Fixed-size history of rates for the activity graph. Oldest first. */
class RateHistory(private val capacity: Int) {
    init {
        require(capacity > 0)
    }

    private val items = ArrayDeque<Rate>(capacity)

    fun add(rate: Rate): List<Rate> {
        if (items.size == capacity) items.removeFirst()
        items.addLast(rate)
        return items.toList()
    }
}
