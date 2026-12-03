package com.yeshandev.bytetelly.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.text.font.FontWeight
import com.yeshandev.bytetelly.core.DeviceUsage
import com.yeshandev.bytetelly.ui.components.MonthBands
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.yeshandev.bytetelly.AppContainer
import com.yeshandev.bytetelly.core.Units
import com.yeshandev.bytetelly.ui.components.ErrorBox
import com.yeshandev.bytetelly.ui.components.FocusableBlock
import com.yeshandev.bytetelly.ui.components.Label
import com.yeshandev.bytetelly.ui.components.Load
import com.yeshandev.bytetelly.ui.components.Note
import com.yeshandev.bytetelly.ui.components.UsageAccessPrompt
import com.yeshandev.bytetelly.ui.dashboard.coverageCaption
import com.yeshandev.bytetelly.ui.theme.Palette

@Composable
fun HistoryScreen(c: AppContainer, vm: HistoryViewModel, settingsMissing: Boolean, onOpenUsageSettings: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        when (val s = state) {
            Load.Loading -> item(key = "loading") { Note("Reading Android's network history…") }
            Load.NeedsAccess -> item(key = "access") { UsageAccessPrompt(c.usageAccess.adbCommand, settingsMissing, onOpenUsageSettings) }
            is Load.Failed -> item(key = "error") { ErrorBox(s.message, vm::refresh) }
            is Load.Ready -> {
                item(key = "totals") {
                    FocusableBlock(Modifier.fillMaxWidth()) {
                        Row {
                            TotalsGroup("Recent", s.value.recent, Modifier.weight(4f))
                            Spacer(Modifier.width(24.dp))
                            TotalsGroup("Calendar months", s.value.calendar, Modifier.weight(2f))
                        }
                    }
                }
                item(key = "daily") {
                    FocusableBlock(Modifier.fillMaxWidth()) {
                        MonthBands(s.value.daily.days, Modifier.fillMaxWidth().height(210.dp))
                    }
                }
                item(key = "source") {
                    Note(
                        "Source: ${coverageCaption(s.value.daily.coverage)}. All figures on this page come from Android's " +
                            "network history, not live measurement. Android does not expose per-app or device history " +
                            "for Ethernet through its public API, so Ethernet traffic is missing here. " +
                            "Android keeps about 90 days of history, so older days are not available.",
                    )
                }
            }
        }
    }
}

/** One labelled group of totals: cells side by side with thin dividers. */
@Composable
private fun TotalsGroup(title: String, periods: List<Pair<String, DeviceUsage>>, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Label(title)
        Row(Modifier.height(IntrinsicSize.Min)) {
            periods.forEachIndexed { i, (label, usage) ->
                if (i > 0) Box(Modifier.width(1.dp).fillMaxHeight().background(Palette.outline))
                Column(Modifier.weight(1f).padding(start = if (i == 0) 0.dp else 12.dp, end = 12.dp)) {
                    Text(label, style = MaterialTheme.typography.bodySmall, color = Palette.textMuted, maxLines = 1)
                    Text(
                        Units.bytes(usage.total.totalBytes),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Medium,
                        color = Palette.text,
                        maxLines = 1,
                    )
                    Row {
                        Text(Units.bytes(usage.total.rxBytes), style = MaterialTheme.typography.labelSmall, color = Palette.download, maxLines = 1)
                        Text(" · ", style = MaterialTheme.typography.labelSmall, color = Palette.textMuted)
                        Text(Units.bytes(usage.total.txBytes), style = MaterialTheme.typography.labelSmall, color = Palette.upload, maxLines = 1)
                    }
                }
            }
        }
    }
}
