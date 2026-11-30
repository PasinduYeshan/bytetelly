package com.yeshandev.bytetelly.data

import android.net.TrafficStats
import android.os.SystemClock
import com.yeshandev.bytetelly.core.CounterSample
import com.yeshandev.bytetelly.core.LiveThroughput
import com.yeshandev.bytetelly.core.RateCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

/**
 * Live device-wide transfer rate from [TrafficStats] totals (all interfaces, since boot).
 *
 * The flow is cold: counters are read only while someone collects it (the dashboard while visible).
 * These counters are not split by transport or by app, and while any VPN is active, traffic can be
 * counted on both the tunnel and the underlying interface.
 */
class DeviceThroughputSampler(private val intervalMillis: Long = 1_000) {

    fun samples(): Flow<LiveThroughput> = flow {
        val calculator = RateCalculator()
        while (true) {
            val rx = TrafficStats.getTotalRxBytes()
            val tx = TrafficStats.getTotalTxBytes()
            if (rx == TrafficStats.UNSUPPORTED.toLong() || tx == TrafficStats.UNSUPPORTED.toLong()) {
                emit(LiveThroughput.Unsupported)
                return@flow
            }
            calculator.update(CounterSample(SystemClock.elapsedRealtimeNanos(), rx, tx))
                ?.let { emit(LiveThroughput.Sample(it)) }
            delay(intervalMillis)
        }
    }.flowOn(Dispatchers.Default)
}
