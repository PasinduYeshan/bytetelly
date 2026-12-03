package com.yeshandev.bytetelly.ui.details

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Text
import com.yeshandev.bytetelly.AppContainer
import com.yeshandev.bytetelly.core.Traffic
import com.yeshandev.bytetelly.core.Units
import com.yeshandev.bytetelly.ui.components.AppIcon
import com.yeshandev.bytetelly.ui.components.DailyBars
import com.yeshandev.bytetelly.ui.components.ErrorBox
import com.yeshandev.bytetelly.ui.components.FocusableBlock
import com.yeshandev.bytetelly.ui.components.Label
import com.yeshandev.bytetelly.ui.components.Load
import com.yeshandev.bytetelly.ui.components.Note
import com.yeshandev.bytetelly.ui.components.StatTile
import com.yeshandev.bytetelly.ui.components.UsageAccessPrompt
import com.yeshandev.bytetelly.ui.dashboard.coverageCaption
import com.yeshandev.bytetelly.ui.theme.Palette

@Composable
fun DetailsScreen(c: AppContainer, vm: DetailsViewModel, settingsMissing: Boolean, onOpenUsageSettings: () -> Unit, onBack: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val backFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { backFocus.requestFocus() } }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item(key = "header") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedButton(onClick = onBack, modifier = Modifier.focusRequester(backFocus)) { Text("Back") }
                AppIcon(c.catalog, vm.info, 56.dp)
                Column {
                    Text(vm.info.label, style = MaterialTheme.typography.headlineMedium, color = Palette.text)
                    Note("${vm.info.detail} · UID ${vm.owner.uid}")
                }
            }
        }
        when (val s = state) {
            Load.Loading -> item(key = "loading") { Note("Reading Android's network history…") }
            Load.NeedsAccess -> item(key = "access") { UsageAccessPrompt(c.usageAccess.adbCommand, settingsMissing, onOpenUsageSettings) }
            is Load.Failed -> item(key = "error") { ErrorBox(s.message, vm::refresh) }
            is Load.Ready -> {
                val ui = s.value
                item(key = "totals") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(40.dp)) {
                        PeriodTile("Today", ui.today)
                        PeriodTile("This month", ui.thisMonth)
                        PeriodTile("30 days", ui.days30)
                        PeriodTile("90 days", ui.days90)
                    }
                }
                item(key = "chart") {
                    FocusableBlock(Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DailyBars(ui.series.days, Modifier.fillMaxWidth().height(160.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                Label("■ Download", color = Palette.download)
                                Label("■ Upload", color = Palette.upload)
                            }
                        }
                    }
                }
                item(key = "meta") {
                    val last = ui.series.lastActivityMillis
                    FocusableBlock(Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Note(
                                "Last recorded activity: " + if (last == null) "none in 90 days"
                                else "${DateUtils.getRelativeTimeSpanString(last)} (Android records 2-hour blocks, so this is approximate)",
                            )
                            Note("Source: ${coverageCaption(ui.series.coverage)}. Days are assigned by the start of each Android time block.")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PeriodTile(label: String, t: Traffic) {
    StatTile(label, Units.bytes(t.totalBytes), "↓ ${Units.bytes(t.rxBytes)}  ↑ ${Units.bytes(t.txBytes)}", Palette.download)
}
