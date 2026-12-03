package com.yeshandev.bytetelly.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.yeshandev.bytetelly.core.DailyUsage
import com.yeshandev.bytetelly.core.MonthUsage
import com.yeshandev.bytetelly.core.Months
import com.yeshandev.bytetelly.core.Units
import com.yeshandev.bytetelly.ui.theme.Palette
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.TimeZone

/** A band narrower than this many days gets no header, so headers never run into each other. */
private const val MIN_LABELLED_DAYS = 7

/**
 * Daily bars split into calendar-month bands. Each band shows the month's total, its daily
 * average as text and as a dashed line. The newest month is labelled from the right edge.
 */
@Composable
fun MonthBands(days: List<DailyUsage>, modifier: Modifier = Modifier) {
    val zone = remember { TimeZone.getDefault() }
    val months = remember(days) { Months.split(days, zone) }
    val peak = days.maxOfOrNull { it.traffic.totalBytes } ?: 0L
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Label("Per day · dashed line is the month's daily average")
            Row {
                Label("Download", color = Palette.download)
                Label(" · ")
                Label("Upload", color = Palette.upload)
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .semantics { contentDescription = "Daily usage for ${days.size} days, split by month" },
        ) {
            months.forEachIndexed { i, m ->
                MonthBand(
                    m,
                    peak,
                    newest = i == months.lastIndex,
                    shaded = i % 2 == 0,
                    zone = zone,
                    modifier = Modifier.weight(m.days.size.toFloat()).fillMaxHeight(),
                )
            }
        }
    }
}

@Composable
private fun MonthBand(m: MonthUsage, peak: Long, newest: Boolean, shaded: Boolean, zone: TimeZone, modifier: Modifier) {
    // Background without clip: the newest month's header may run past its narrow band.
    Column(
        modifier
            .background(if (shaded) Palette.surfaceRaised else Color.Transparent, RoundedCornerShape(6.dp))
            .padding(start = 2.dp, end = 2.dp, top = 6.dp),
    ) {
        Box(
            Modifier.fillMaxWidth().height(36.dp).padding(horizontal = 4.dp),
            contentAlignment = if (newest) Alignment.TopEnd else Alignment.TopStart,
        ) {
            if (newest || m.days.size >= MIN_LABELLED_DAYS) {
                MonthHeader(m, newest, zone)
            }
        }
        Canvas(Modifier.fillMaxWidth().weight(1f)) {
            if (peak <= 0) return@Canvas
            val slot = size.width / m.days.size
            val gap = 1.dp.toPx()
            val barWidth = (slot - 2 * gap).coerceAtLeast(1f)
            val radius = CornerRadius(1.dp.toPx())
            m.days.forEachIndexed { j, d ->
                val x = j * slot + gap
                val rxH = d.traffic.rxBytes.toFloat() / peak * size.height
                val txH = d.traffic.txBytes.toFloat() / peak * size.height
                if (rxH > 0) drawRoundRect(Palette.download, Offset(x, size.height - rxH), Size(barWidth, rxH), radius)
                if (txH > 0) drawRoundRect(Palette.upload, Offset(x, size.height - rxH - txH), Size(barWidth, txH), radius)
            }
            val y = size.height - m.averagePerDay.toFloat() / peak * size.height
            val dash = 4.dp.toPx()
            drawLine(
                Palette.text.copy(alpha = 0.55f),
                Offset(0f, y),
                Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash * 0.7f)),
            )
        }
    }
}

@Composable
private fun MonthHeader(m: MonthUsage, newest: Boolean, zone: TimeZone) {
    val locale = LocalLocale.current.platformLocale
    val name = remember(m, locale) {
        val start = Calendar.getInstance(zone).apply { timeInMillis = m.days.first().day.startMillis }
        val full = SimpleDateFormat("LLLL", locale).apply { timeZone = zone }.format(start.time)
        val short = SimpleDateFormat("LLL", locale).apply { timeZone = zone }.format(start.time)
        // A month the 90 days start part-way through says which days it covers.
        if (!newest && m.firstDay(zone) != 1) "$short ${m.firstDay(zone)}–${m.lastDay(zone)}" else full
    }
    val soFar = if (newest) " · ${m.days.size} ${if (m.days.size == 1) "day" else "days"} so far" else ""
    val align = if (newest) Alignment.End else Alignment.Start
    Column(Modifier.wrapContentWidth(align, unbounded = true), horizontalAlignment = align) {
        Text(
            "$name · ${Units.bytes(m.total.totalBytes)}",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = Palette.text,
            maxLines = 1,
            softWrap = false,
        )
        Text(
            "${Units.bytes(m.averagePerDay)} a day$soFar",
            style = MaterialTheme.typography.bodySmall,
            color = Palette.textMuted,
            maxLines = 1,
            softWrap = false,
        )
    }
}
