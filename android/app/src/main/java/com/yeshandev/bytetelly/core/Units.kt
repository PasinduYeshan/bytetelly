package com.yeshandev.bytetelly.core

import java.util.Locale

/**
 * Formats sizes and speeds the way Android Settings does: decimal (SI) units,
 * about three significant digits. Speeds are shown in bits per second, sizes in bytes.
 */
object Units {
    private val byteUnits = arrayOf("B", "kB", "MB", "GB", "TB", "PB")
    private val bitUnits = arrayOf("bps", "kbps", "Mbps", "Gbps", "Tbps")

    fun bytes(value: Long): String = scaled(value.coerceAtLeast(0).toDouble(), byteUnits)

    fun bitsPerSecond(bytesPerSecond: Double): String =
        scaled((bytesPerSecond * 8).coerceAtLeast(0.0), bitUnits)

    fun percent(share: Float): String = when {
        share <= 0f -> "0%"
        share < 0.001f -> "<0.1%"
        share < 0.1f -> String.format(Locale.US, "%.1f%%", share * 100)
        else -> String.format(Locale.US, "%.0f%%", share * 100)
    }

    private fun scaled(value: Double, units: Array<String>): String {
        var v = value
        var i = 0
        while (v >= 1000 && i < units.lastIndex) {
            v /= 1000
            i++
        }
        // Avoid "1000 kB": rounding can push a value over the next boundary.
        if (i < units.lastIndex && round(v, decimalsFor(v)) >= 1000) {
            v /= 1000
            i++
        }
        if (i == 0) return "${v.toLong()} ${units[0]}"
        return String.format(Locale.US, "%.${decimalsFor(v)}f %s", v, units[i])
    }

    private fun decimalsFor(v: Double) = when {
        v < 10 -> 2
        v < 100 -> 1
        else -> 0
    }

    private fun round(v: Double, decimals: Int): Double {
        var f = 1.0
        repeat(decimals) { f *= 10 }
        return Math.round(v * f) / f
    }
}
