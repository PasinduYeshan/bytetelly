package com.yeshandev.bytetelly.ui.history

import androidx.compose.foundation.layout.Arrangement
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
import com.yeshandev.bytetelly.ui.components.DailyBars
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
                item(key = "periods") {
                    FocusableBlock(Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row {
                                Label("Period", Modifier.weight(1f))
                                Label("Download", Modifier.width(140.dp))
                                Label("Upload", Modifier.width(140.dp))
                                Label("Total", Modifier.width(140.dp))
                            }
                            s.value.periods.forEach { (label, usage) ->
                                Row {
                                    Text(label, Modifier.weight(1f), color = Palette.text, style = MaterialTheme.typography.titleMedium)
                                    Text(Units.bytes(usage.total.rxBytes), Modifier.width(140.dp), color = Palette.download)
                                    Text(Units.bytes(usage.total.txBytes), Modifier.width(140.dp), color = Palette.upload)
                                    Text(Units.bytes(usage.total.totalBytes), Modifier.width(140.dp), color = Palette.text)
                                }
                            }
                        }
                    }
                }
                item(key = "daily") {
                    FocusableBlock(Modifier.fillMaxWidth()) {
                        DailyBars(s.value.daily.days, Modifier.fillMaxWidth().height(180.dp))
                    }
                }
                item(key = "source") {
                    Note(
                        "Source: ${coverageCaption(s.value.daily.coverage)}. All figures on this page come from Android's " +
                            "network history, not live measurement. Android does not expose per-app or device history " +
                            "for Ethernet through its public API, so Ethernet traffic is missing here. " +
                            "Android keeps about 90 days of history, so older days are not available. " +
                            "Billing cycles and custom ranges arrive with quotas.",
                    )
                }
            }
        }
    }
}
