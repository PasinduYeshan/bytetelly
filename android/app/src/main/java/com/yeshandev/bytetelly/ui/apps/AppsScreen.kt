package com.yeshandev.bytetelly.ui.apps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import com.yeshandev.bytetelly.ui.components.focusItem
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.FilterChip
import androidx.tv.material3.Text
import com.yeshandev.bytetelly.AppContainer
import com.yeshandev.bytetelly.core.Owner
import com.yeshandev.bytetelly.ui.components.ErrorBox
import com.yeshandev.bytetelly.ui.components.Load
import com.yeshandev.bytetelly.ui.components.Note
import com.yeshandev.bytetelly.ui.components.UsageAccessPrompt
import com.yeshandev.bytetelly.ui.dashboard.OwnerListItem
import com.yeshandev.bytetelly.ui.dashboard.coverageCaption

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
            Spacer(Modifier.width(24.dp))
            FilterChip(selected = showSystem, onClick = { vm.showSystem.value = !showSystem }) { Text("System") }
        }
        when (val s = state) {
            Load.Loading -> Note("Reading Android's network history…")
            Load.NeedsAccess -> UsageAccessPrompt(c.usageAccess.adbCommand, settingsMissing, onOpenUsageSettings)
            is Load.Failed -> ErrorBox(s.message, vm::refresh)
            is Load.Ready -> {
                val hidden = if (s.value.hiddenSystem > 0) " · ${s.value.hiddenSystem} system hidden" else ""
                Note("${s.value.rows.size} apps · ${coverageCaption(s.value.coverage)}$hidden")
                if (s.value.rows.isEmpty()) Note("No app traffic recorded for this period yet.")
                val restore = remember { FocusRequester() }
                LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(s.value.rows, key = { "owner-${it.usage.owner}" }) { row ->
                        val m = if (row.usage.owner == restoreFocusTo) Modifier.focusRequester(restore) else Modifier
                        OwnerListItem(c, row, onClick = { (row.usage.owner as? Owner.App)?.let(onOpenOwner) }, modifier = m)
                    }
                }
                if (restoreFocusTo != null) {
                    LaunchedEffect(restoreFocusTo) {
                        val index = s.value.rows.indexOfFirst { it.usage.owner == restoreFocusTo }
                        onRestored(index >= 0 && focusItem(listState, index, restore))
                    }
                }
            }
        }
    }
}
