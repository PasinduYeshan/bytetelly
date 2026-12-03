package com.yeshandev.bytetelly.ui.apps

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.DenseListItem
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.FilterChip
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.yeshandev.bytetelly.AppContainer
import com.yeshandev.bytetelly.core.DailyUsage
import com.yeshandev.bytetelly.core.Owner
import com.yeshandev.bytetelly.core.Traffic
import com.yeshandev.bytetelly.core.Units
import com.yeshandev.bytetelly.ui.components.AppIcon
import com.yeshandev.bytetelly.ui.components.ErrorBox
import com.yeshandev.bytetelly.ui.components.Label
import com.yeshandev.bytetelly.ui.components.Load
import com.yeshandev.bytetelly.ui.components.Note
import com.yeshandev.bytetelly.ui.components.UsageAccessPrompt
import com.yeshandev.bytetelly.ui.components.focusItem
import com.yeshandev.bytetelly.ui.dashboard.OwnerRow
import com.yeshandev.bytetelly.ui.dashboard.coverageCaption
import com.yeshandev.bytetelly.ui.theme.Palette
import java.text.SimpleDateFormat
import java.util.Date

// FilterChip is the TV-native chip; it is still marked experimental in tv-material 1.0.
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun AppsScreen(
    c: AppContainer,
    vm: AppsViewModel,
    settingsMissing: Boolean,
    onOpenUsageSettings: () -> Unit,
    restoreFocusTo: Owner?,
    onRestored: (found: Boolean) -> Unit,
    onOpenOwner: (Owner.App) -> Unit,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val period by vm.period.collectAsStateWithLifecycle()
    val sort by vm.sort.collectAsStateWithLifecycle()
    val showSystem by vm.showSystem.collectAsStateWithLifecycle()
    val focused by vm.focused.collectAsStateWithLifecycle()
    val week by vm.week.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    // A new period, sort or filter shows a different list: start it from the top. Skipped on first
    // composition so returning to the tab keeps the scroll position.
    var lastFilters by remember { mutableStateOf(Triple(period, sort, showSystem)) }
    LaunchedEffect(period, sort, showSystem) {
        val filters = Triple(period, sort, showSystem)
        if (filters != lastFilters) {
            lastFilters = filters
            listState.scrollToItem(0)
        }
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Period.entries.forEach { p ->
                FilterChip(selected = p == period, onClick = { vm.period.value = p }) { Text(p.label) }
            }
            Spacer(Modifier.width(24.dp))
            // One chip that cycles keeps the row short enough for a TV with five periods.
            FilterChip(selected = true, onClick = { vm.sort.value = sort.next() }) { Text("Sort: ${sort.label}") }
            Spacer(Modifier.width(8.dp))
            FilterChip(selected = showSystem, onClick = { vm.showSystem.value = !showSystem }) {
                Text("System apps: " + if (showSystem) "shown" else "hidden")
            }
        }
        when (val s = state) {
            Load.Loading -> Note("Reading Android's network history…")
            Load.NeedsAccess -> UsageAccessPrompt(c.usageAccess.adbCommand, settingsMissing, onOpenUsageSettings)
            is Load.Failed -> ErrorBox(s.message, vm::refresh)
            is Load.Ready -> {
                val rows = s.value.rows
                val all = rows.fold(Traffic.ZERO) { a, r -> a + r.usage.traffic }
                // The pane follows the focused row; before any row has focus it shows the first one.
                val shown = rows.firstOrNull { it.usage.owner == focused } ?: rows.firstOrNull()
                val shownOwner = shown?.usage?.owner
                LaunchedEffect(shownOwner) { vm.previewed.value = shownOwner }
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val hidden = if (s.value.hiddenSystem > 0) " · ${s.value.hiddenSystem} system hidden" else ""
                        Note("${rows.size} apps · ${Units.bytes(all.totalBytes)} · ${coverageCaption(s.value.coverage)}$hidden")
                        if (rows.isEmpty()) Note("No app traffic recorded for this period yet.")
                        val restore = remember { FocusRequester() }
                        LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            items(rows, key = { "owner-${it.usage.owner}" }) { row ->
                                val owner = row.usage.owner
                                val m = if (owner == restoreFocusTo) Modifier.focusRequester(restore) else Modifier
                                AppRow(
                                    c, row,
                                    onClick = { (owner as? Owner.App)?.let(onOpenOwner) },
                                    modifier = m.onFocusChanged { if (it.isFocused) vm.focused.value = owner },
                                )
                            }
                        }
                        if (restoreFocusTo != null) {
                            LaunchedEffect(restoreFocusTo) {
                                val index = rows.indexOfFirst { it.usage.owner == restoreFocusTo }
                                onRestored(index >= 0 && focusItem(listState, index, restore))
                            }
                        }
                    }
                    if (shown != null) {
                        PreviewPane(
                            c, shown, period,
                            days = week.days.takeIf { week.owner == shown.usage.owner },
                            modifier = Modifier.width(340.dp).fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppRow(c: AppContainer, row: OwnerRow, onClick: () -> Unit, modifier: Modifier) {
    DenseListItem(
        selected = false,
        onClick = onClick,
        modifier = modifier,
        leadingContent = { AppIcon(c.catalog, row.info, size = 28.dp) },
        headlineContent = { Text(row.info.label, maxLines = 1) },
        trailingContent = { Text(Units.bytes(row.usage.traffic.totalBytes), style = MaterialTheme.typography.titleSmall) },
    )
}

/** Summary of the focused row: total, download/upload split, share, and the last 7 days. */
@Composable
private fun PreviewPane(c: AppContainer, row: OwnerRow, period: Period, days: List<DailyUsage>?, modifier: Modifier) {
    val traffic = row.usage.traffic
    val isApp = row.usage.owner is Owner.App
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Palette.surface)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AppIcon(c.catalog, row.info, size = 40.dp)
            Column {
                Text(row.info.label, style = MaterialTheme.typography.titleMedium, color = Palette.text, maxLines = 1)
                Note("${period.label} · ${Units.percent(row.usage.share)} of all app data")
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                Units.bytes(traffic.totalBytes),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Medium,
                color = Palette.text,
            )
            SplitBar(traffic)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${Units.bytes(traffic.rxBytes)} download", style = MaterialTheme.typography.bodySmall, color = Palette.download)
                Text("${Units.bytes(traffic.txBytes)} upload", style = MaterialTheme.typography.bodySmall, color = Palette.upload)
            }
        }
        when {
            !isApp -> Note("Android keeps no daily breakdown for this group.")
            days == null -> Note("Loading the last ${AppsViewModel.PREVIEW_DAYS} days…")
            else -> WeekBars(days)
        }
        Spacer(Modifier.weight(1f))
        Note(if (isApp) "Press OK for 90-day history" else "No details page: this is not a single app.")
    }
}

@Composable
private fun SplitBar(traffic: Traffic) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Palette.surfaceRaised),
    ) {
        if (traffic.rxBytes > 0) Box(Modifier.weight(traffic.rxBytes.toFloat()).fillMaxHeight().background(Palette.download))
        if (traffic.txBytes > 0) Box(Modifier.weight(traffic.txBytes.toFloat()).fillMaxHeight().background(Palette.upload))
    }
}

@Composable
private fun WeekBars(days: List<DailyUsage>) {
    val total = days.fold(Traffic.ZERO) { a, d -> a + d.traffic }
    val peak = days.maxOfOrNull { it.traffic.totalBytes } ?: 0L
    val locale = LocalLocale.current.platformLocale
    val fmt = remember(locale) { SimpleDateFormat("EEE", locale) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Label("Last ${days.size} days · ${Units.bytes(total.totalBytes)}")
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(64.dp)
                .semantics { contentDescription = "Daily usage for the last ${days.size} days" },
        ) {
            if (days.isEmpty() || peak <= 0) return@Canvas
            val slot = size.width / days.size
            val barWidth = slot * 0.7f
            val radius = CornerRadius(3.dp.toPx())
            days.forEachIndexed { i, d ->
                val h = (d.traffic.totalBytes.toFloat() / peak * size.height).coerceAtLeast(2.dp.toPx())
                val color = if (i == days.lastIndex) Palette.download else Palette.download.copy(alpha = 0.45f)
                drawRoundRect(color, Offset(i * slot + (slot - barWidth) / 2, size.height - h), Size(barWidth, h), radius)
            }
        }
        Row(Modifier.fillMaxWidth()) {
            days.forEachIndexed { i, d ->
                Text(
                    if (i == days.lastIndex) "Today" else fmt.format(Date(d.day.startMillis)),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = Palette.textMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}
