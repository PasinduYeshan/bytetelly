package com.yeshandev.bytetelly.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.yeshandev.bytetelly.core.DailyUsage
import com.yeshandev.bytetelly.core.Rate
import com.yeshandev.bytetelly.core.Units
import com.yeshandev.bytetelly.ui.theme.Palette
import java.text.SimpleDateFormat
import java.util.Date

/**
 * Download and upload rate over the last [capacity] samples, newest on the right.
 * Draws only when [history] changes; when the screen is not visible nothing is collected or drawn.
 */
@Composable
fun ActivityGraph(history: List<Rate>, capacity: Int, modifier: Modifier = Modifier) {
    val peak = history.maxOfOrNull { maxOf(it.rxBytesPerSecond, it.txBytesPerSecond) } ?: 0.0
    val scale = niceCeiling(maxOf(peak, 1_000.0 / 8)) // at least 1 kbps so idle noise stays flat
    Column(modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Label("Network activity · last ${capacity}s · device total")
            Label("Scale ${Units.bitsPerSecond(scale)}")
        }
        Canvas(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .semantics { contentDescription = "Network activity graph" },
        ) {
            drawLine(Palette.outline, Offset(0f, size.height - 1), Offset(size.width, size.height - 1), 1.dp.toPx())
            drawLine(Palette.outline.copy(alpha = 0.4f), Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 1.dp.toPx())
            if (history.size >= 2) {
                drawSeries(history.map { it.txBytesPerSecond }, capacity, scale, Palette.upload)
                drawSeries(history.map { it.rxBytesPerSecond }, capacity, scale, Palette.download)
            }
        }
    }
}

private fun DrawScope.drawSeries(values: List<Double>, capacity: Int, scale: Double, color: androidx.compose.ui.graphics.Color) {
    val step = size.width / (capacity - 1)
    val offset = capacity - values.size
    val path = Path()
    values.forEachIndexed { i, v ->
        val x = (offset + i) * step
        val y = size.height - (v / scale * size.height).toFloat().coerceIn(0f, size.height)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(path, color, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** Stacked daily bars: download at the bottom, upload on top. */
@Composable
fun DailyBars(days: List<DailyUsage>, modifier: Modifier = Modifier) {
    val peak = days.maxOfOrNull { it.traffic.totalBytes } ?: 0L
    val locale = LocalLocale.current.platformLocale
    val fmt = remember(locale) { SimpleDateFormat("d MMM", locale) }
    Column(modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Label("Per day")
            Label("Highest day ${Units.bytes(peak)}")
        }
        Canvas(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .semantics { contentDescription = "Daily usage chart, ${days.size} days" },
        ) {
            drawLine(Palette.outline, Offset(0f, size.height - 1), Offset(size.width, size.height - 1), 1.dp.toPx())
            if (days.isEmpty() || peak <= 0) return@Canvas
            val slot = size.width / days.size
            val barWidth = (slot * 0.7f).coerceAtLeast(2f)
            val radius = CornerRadius(2.dp.toPx())
            days.forEachIndexed { i, d ->
                val x = i * slot + (slot - barWidth) / 2
                val rxH = d.traffic.rxBytes.toFloat() / peak * size.height
                val txH = d.traffic.txBytes.toFloat() / peak * size.height
                if (rxH > 0) drawRoundRect(Palette.download, Offset(x, size.height - rxH), Size(barWidth, rxH), radius)
                if (txH > 0) drawRoundRect(Palette.upload, Offset(x, size.height - rxH - txH), Size(barWidth, txH), radius)
            }
        }
        if (days.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Label(fmt.format(Date(days.first().day.startMillis)))
                Label("Today")
            }
        }
    }
}

/** Rounds up to 1, 2 or 5 × 10^n bits per second, expressed back in bytes per second. */
internal fun niceCeiling(bytesPerSecond: Double): Double {
    val bits = bytesPerSecond * 8
    var magnitude = 1.0
    while (magnitude * 10 <= bits) magnitude *= 10
    val nice = listOf(1.0, 2.0, 5.0, 10.0).first { it * magnitude >= bits } * magnitude
    return nice / 8
}
