package com.yeshandev.bytetelly.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.ListItem
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Text
import com.yeshandev.bytetelly.AppContainer
import com.yeshandev.bytetelly.core.Coverage
import com.yeshandev.bytetelly.core.Owner
import com.yeshandev.bytetelly.core.Transport
import com.yeshandev.bytetelly.core.Units
import com.yeshandev.bytetelly.ui.components.ActivityGraph
import com.yeshandev.bytetelly.ui.components.AppIcon
import com.yeshandev.bytetelly.ui.components.ErrorBox
import com.yeshandev.bytetelly.ui.components.focusItem
import com.yeshandev.bytetelly.ui.components.Label
import com.yeshandev.bytetelly.ui.components.Load
import com.yeshandev.bytetelly.ui.components.Note
import com.yeshandev.bytetelly.ui.components.SectionTitle
import com.yeshandev.bytetelly.ui.components.StatTile
import com.yeshandev.bytetelly.ui.components.UsageAccessPrompt
import com.yeshandev.bytetelly.ui.theme.Palette
import kotlinx.coroutines.launch

@Composable
fun DashboardScreen(
    c: AppContainer,
    vm: DashboardViewModel,
    settingsMissing: Boolean,
    onOpenUsageSettings: () -> Unit,
    restoreFocusTo: Owner?,
    onRestored: (found: Boolean) -> Unit,
    onOpenOwner: (Owner.App) -> Unit,
) {
    val live by vm.live.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    val transport by vm.transport.collectAsStateWithLifecycle()

    val listState = rememberLazyListState()
    val restore = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    // The live tiles and graph cannot take focus. They share one list item with the Refresh button,
    // and when the button gets focus the whole item is brought into view, not just the button.
    val header = remember { BringIntoViewRequester() }
    val showHeaderOnFocus = Modifier.onFocusChanged {
        if (it.hasFocus) scope.launch { header.bringIntoView() }
    }

    // Return focus to the opened row once, after App details closes.
    val t0 = today
    if (restoreFocusTo != null && t0 !is Load.Loading) {
        LaunchedEffect(restoreFocusTo) {
            val index = (t0 as? Load.Ready)?.value?.top?.indexOfFirst { it.usage.owner == restoreFocusTo } ?: -1
            // Rows follow the header item.
            onRestored(index >= 0 && focusItem(listState, index + 1, restore))
        }
    }

    LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item(key = "header") {
            Column(Modifier.bringIntoViewRequester(header), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                val rate = live.current
                val liveCaption = if (live.unsupported) "Not available on this device" else "Live · whole device"
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(48.dp)) {
                    StatTile(
                        "Download",
                        if (live.unsupported) "—" else rate?.let { Units.bitsPerSecond(it.rxBytesPerSecond) } ?: "…",
                        liveCaption, Palette.download,
                    )
                    StatTile(
                        "Upload",
                        if (live.unsupported) "—" else rate?.let { Units.bitsPerSecond(it.txBytesPerSecond) } ?: "…",
                        liveCaption, Palette.upload,
                    )
                    val t = today
                    StatTile(
                        "Today",
                        if (t is Load.Ready) Units.bytes(t.value.device.total.totalBytes) else "—",
                        if (t is Load.Ready) coverageCaption(t.value.device.coverage) else "Needs Usage Access",
                        Palette.textMuted,
                    )
                }
                Column {
                    ActivityGraph(live.history, DashboardViewModel.GRAPH_SECONDS, Modifier.fillMaxWidth().height(140.dp))
                    if (transport == Transport.VPN) {
                        Note("A VPN is active. Device totals may count its traffic twice (tunnel and underlying network).")
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle("Top apps today", Modifier.weight(1f))
                    if (today is Load.Ready) OutlinedButton(onClick = vm::refresh, modifier = showHeaderOnFocus) { Text("Refresh") }
                }
            }
        }
        when (val t = today) {
            Load.Loading -> item(key = "loading") { Note("Reading Android's network history…") }
            Load.NeedsAccess -> item(key = "access") {
                UsageAccessPrompt(c.usageAccess.adbCommand, settingsMissing, onOpenUsageSettings)
            }
            is Load.Failed -> item(key = "error") { ErrorBox(t.message, vm::refresh) }
            is Load.Ready -> {
                if (t.value.top.isEmpty()) {
                    item(key = "empty") { Note("Android has not recorded any app traffic today yet. History can lag by up to a few hours.") }
                }
                items(t.value.top, key = { "owner-${it.usage.owner}" }) { row ->
                    val m = if (row.usage.owner == restoreFocusTo) Modifier.focusRequester(restore) else Modifier
                    OwnerListItem(c, row, onClick = { (row.usage.owner as? Owner.App)?.let(onOpenOwner) }, modifier = m)
                }
                item(key = "source") {
                    Note(
                        "Per-app numbers come from Android's network history. Android records it in time blocks " +
                            "and saves it periodically, so recent activity can appear late. Live per-app speed needs " +
                            "Live Mode, which is not in this version.",
                        Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun OwnerListItem(c: AppContainer, row: OwnerRow, onClick: () -> Unit, modifier: Modifier = Modifier) {
    ListItem(
        selected = false,
        onClick = onClick,
        modifier = modifier,
        leadingContent = { AppIcon(c.catalog, row.info) },
        headlineContent = { Text(row.info.label, maxLines = 1) },
        supportingContent = {
            Text(
                "↓ ${Units.bytes(row.usage.traffic.rxBytes)}   ↑ ${Units.bytes(row.usage.traffic.txBytes)}",
                color = LocalContentColor.current.copy(alpha = 0.75f),
            )
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(Units.bytes(row.usage.traffic.totalBytes), style = MaterialTheme.typography.titleMedium)
                Label(Units.percent(row.usage.share), Modifier.width(64.dp).padding(start = 12.dp), LocalContentColor.current.copy(alpha = 0.75f))
            }
        },
    )
}

fun coverageCaption(coverage: Coverage): String {
    val measured = coverage.measured.joinToString(" + ") { it.label }
    val missing = coverage.unavailable.joinToString(", ") { it.label }
    return when {
        measured.isEmpty() -> "No transport readable"
        missing.isEmpty() -> "$measured · Android history"
        else -> "$measured only · $missing not exposed"
    }
}
