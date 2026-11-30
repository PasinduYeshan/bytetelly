package com.yeshandev.bytetelly.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Tab
import androidx.tv.material3.TabRow
import androidx.tv.material3.Text
import com.yeshandev.bytetelly.AppContainer
import com.yeshandev.bytetelly.core.Owner
import com.yeshandev.bytetelly.ui.apps.AppsScreen
import com.yeshandev.bytetelly.ui.apps.AppsViewModel
import com.yeshandev.bytetelly.ui.components.Label
import com.yeshandev.bytetelly.ui.dashboard.DashboardScreen
import com.yeshandev.bytetelly.ui.dashboard.DashboardViewModel
import com.yeshandev.bytetelly.ui.details.DetailsScreen
import com.yeshandev.bytetelly.ui.details.DetailsViewModel
import com.yeshandev.bytetelly.ui.history.HistoryScreen
import com.yeshandev.bytetelly.ui.history.HistoryViewModel
import com.yeshandev.bytetelly.ui.settings.SettingsScreen
import com.yeshandev.bytetelly.ui.theme.Layout
import com.yeshandev.bytetelly.ui.theme.Palette

private val tabs = listOf("Dashboard", "Applications", "History", "Settings")

@Composable
fun ByteTellyRoot(c: AppContainer) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var detailUid by rememberSaveable { mutableStateOf<Int?>(null) }
    var lastOpened by remember { mutableStateOf<Owner?>(null) }
    var settingsMissing by rememberSaveable { mutableStateOf(false) }
    val openUsageSettings = { settingsMissing = !c.usageAccess.openSettings() }
    val openOwner = { o: Owner.App -> lastOpened = o; detailUid = o.uid }
    val holder = rememberSaveableStateHolder()
    val factory = remember(c) {
        viewModelFactory {
            initializer { DashboardViewModel(c) }
            initializer { AppsViewModel(c) }
            initializer { HistoryViewModel(c) }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Palette.background)
            .padding(horizontal = Layout.screenHorizontal, vertical = Layout.screenVertical),
    ) {
        val uid = detailUid
        if (uid != null) {
            BackHandler { detailUid = null }
            val vm: DetailsViewModel = viewModel(
                key = "details-$uid",
                factory = viewModelFactory { initializer { DetailsViewModel(c, Owner.App(uid)) } },
            )
            DetailsScreen(c, vm, settingsMissing, openUsageSettings, onBack = { detailUid = null })
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(Layout.gap)) {
                TopBar(c, tab, onTab = { tab = it })
                holder.SaveableStateProvider(tab) {
                    when (tab) {
                        0 -> DashboardScreen(c, viewModel(factory = factory), settingsMissing, openUsageSettings, openOwner)
                        1 -> AppsScreen(c, viewModel(factory = factory), settingsMissing, openUsageSettings, lastOpened, openOwner)
                        2 -> HistoryScreen(c, viewModel(factory = factory), settingsMissing, openUsageSettings)
                        else -> SettingsScreen(c, settingsMissing, openUsageSettings)
                    }
                }
            }
        }
    }
}

@Composable
private fun TopBar(c: AppContainer, selected: Int, onTab: (Int) -> Unit) {
    val first = remember { FocusRequester() }
    val granted by c.usageAccess.granted.collectAsStateWithLifecycle()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("ByteTelly", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Palette.text)
        Spacer(Modifier.width(32.dp))
        TabRow(selectedTabIndex = selected, modifier = Modifier.weight(1f)) {
            tabs.forEachIndexed { i, title ->
                key(i) {
                    Tab(
                        selected = i == selected,
                        onFocus = { onTab(i) },
                        modifier = if (i == 0) Modifier.focusRequester(first) else Modifier,
                    ) {
                        Text(title, Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                    }
                }
            }
        }
        Spacer(Modifier.width(24.dp))
        Label(
            "● ${c.monitor.mode.label}" + if (granted) "" else " · limited",
            color = if (granted) Palette.ok else Palette.warn,
        )
    }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
}
