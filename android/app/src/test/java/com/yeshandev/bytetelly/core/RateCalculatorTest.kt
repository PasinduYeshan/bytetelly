package com.yeshandev.bytetelly.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RateCalculatorTest {
    private val second = 1_000_000_000L

    @Test fun firstSampleHasNoRate() {
        assertNull(RateCalculator().update(CounterSample(0, 100, 100)))
    }

    @Test fun rateUsesActualElapsedTime() {
        val calc = RateCalculator()
        calc.update(CounterSample(0, 0, 0))
        // Timer fired late: 2 s elapsed, 4 MB received -> 2 MB/s, not 4 MB/s.
        val r = calc.update(CounterSample(2 * second, 4_000_000, 1_000))!!
        assertEquals(2_000_000.0, r.rxBytesPerSecond, 0.001)
        assertEquals(500.0, r.txBytesPerSecond, 0.001)
    }

    @Test fun counterGoingBackwardsReportsZeroAndRebases() {
        val calc = RateCalculator()
        calc.update(CounterSample(0, 10_000, 10_000))
        val reset = calc.update(CounterSample(second, 50, 20_000))!!
        assertEquals(0.0, reset.rxBytesPerSecond, 0.0)
        assertEquals(10_000.0, reset.txBytesPerSecond, 0.001)
        val next = calc.update(CounterSample(2 * second, 1_050, 20_000))!!
        assertEquals(1_000.0, next.rxBytesPerSecond, 0.001)
    }

    @Test fun nonAdvancingClockIsIgnored() {
        val calc = RateCalculator()
        calc.update(CounterSample(5 * second, 0, 0))
        assertNull(calc.update(CounterSample(5 * second, 100, 100)))
        assertNull(calc.update(CounterSample(4 * second, 100, 100)))
        // Baseline is still the first sample.
        assertEquals(100.0, calc.update(CounterSample(6 * second, 100, 0))!!.rxBytesPerSecond, 0.001)
    }

    @Test fun historyKeepsNewestWithinCapacity() {
        val h = RateHistory(3)
        repeat(5) { h.add(Rate(it.toDouble(), 0.0)) }
        assertEquals(listOf(3.0, 4.0, 5.0), h.add(Rate(5.0, 0.0)).map { it.rxBytesPerSecond })
    }
}
