package com.yeshandev.bytetelly.core

import org.junit.Assert.assertEquals
import org.junit.Test

class UnitsTest {
    @Test fun bytesUseDecimalUnitsAndThreeSignificantDigits() {
        assertEquals("0 B", Units.bytes(0))
        assertEquals("999 B", Units.bytes(999))
        assertEquals("1.00 kB", Units.bytes(1_000))
        assertEquals("540 MB", Units.bytes(540_000_000))
        assertEquals("8.42 GB", Units.bytes(8_420_000_000))
        assertEquals("12.5 GB", Units.bytes(12_490_000_000))
    }

    @Test fun roundingNeverShowsAThousandOfAUnit() {
        assertEquals("1.00 MB", Units.bytes(999_999))
        assertEquals("1.00 GB", Units.bytes(999_600_000))
    }

    @Test fun negativeBytesClampToZero() {
        assertEquals("0 B", Units.bytes(-5))
    }

    @Test fun speedsAreBitsPerSecond() {
        assertEquals("0 bps", Units.bitsPerSecond(0.0))
        assertEquals("24.8 Mbps", Units.bitsPerSecond(3_100_000.0))
        assertEquals("1.20 Mbps", Units.bitsPerSecond(150_000.0))
        assertEquals("800 bps", Units.bitsPerSecond(100.0))
    }

    @Test fun percentages() {
        assertEquals("0%", Units.percent(0f))
        assertEquals("<0.1%", Units.percent(0.0005f))
        assertEquals("5.5%", Units.percent(0.055f))
        assertEquals("38%", Units.percent(0.38f))
    }
}
