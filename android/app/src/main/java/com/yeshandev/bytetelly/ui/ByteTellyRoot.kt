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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.Button
import androidx.tv.material3.OutlinedButton
import com.yeshandev.bytetelly.ui.components.Note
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

/**
 * Navigation and focus rules for the remote:
 * - Up from any screen enters the tab bar on the open tab, never on a neighbouring one.
 * - Back in a screen moves focus to the tab bar; Back on the tab bar asks before exiting.
 * - After App details, focus returns once to the row that was opened, or to the tab bar.
 */
@Composable
fun ByteTellyRoot(c: AppContainer, onExit: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var detailUid by rememberSaveable { mutableStateOf<Int?>(null) }
    var lastOpened by remember { mutableStateOf<Owner?>(null) }
    var restoreTo by remember { mutableStateOf<Owner?>(null) }
    var settingsMissing by rememberSaveable { mutableStateOf(false) }
    var tabsFocused by remember { mutableStateOf(false) }
    var confirmExit by rememberSaveable { mutableStateOf(false) }
    var initialFocusDone by rememberSaveable { mutableStateOf(false) }
    val tabRequesters = remember { List(tabs.size) { FocusRequester() } }

    val focusTabs = { runCatching { tabRequesters[tab].requestFocus() } }
    val openUsageSettings = { settingsMissing = !c.usageAccess.openSettings() }
    val openOwner = { o: Owner.App -> lastOpened = o; detailUid = o.uid }
    val closeDetails = { restoreTo = lastOpened; detailUid = null }
    val restored = { found: Boolean ->
        restoreTo = null
        if (!found) focusTabs()
    }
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
            BackHandler { closeDetails() }
            val vm: DetailsViewModel = viewModel(
                key = "details-$uid",
                factory = viewModelFactory { initializer { DetailsViewModel(c, Owner.App(uid)) } },
            )
            DetailsScreen(c, vm, settingsMissing, openUsageSettings, onBack = closeDetails)
        } else {
            BackHandler {
                if (tabsFocused) confirmExit = true else focusTabs()
            }
            Column(verticalArrangement = Arrangement.spacedBy(Layout.gap)) {
                TopBar(c, tab, tabRequesters, onTab = { tab = it }, onFocusChange = { tabsFocused = it })
                holder.SaveableStateProvider(tab) {
                    when (tab) {
                        0 -> DashboardScreen(c, viewModel(factory = factory), settingsMissing, openUsageSettings, restoreTo, restored, openOwner)
                        1 -> AppsScreen(c, viewModel(factory = factory), settingsMissing, openUsageSettings, restoreTo, restored, openOwner)
                        2 -> HistoryScreen(c, viewModel(factory = factory), settingsMissing, openUsageSettings)
                        else -> SettingsScreen(c, settingsMissing, openUsageSettings)
                    }
                }
            }
            LaunchedEffect(Unit) {
                if (!initialFocusDone) {
                    focusTabs()
                    initialFocusDone = true
                }
            }
        }
        if (confirmExit) {
            ExitDialog(onExit = onExit, onDismiss = { confirmExit = false })
        }
    }
}

@Composable
private fun TopBar(
    c: AppContainer,
    selected: Int,
    requesters: List<FocusRequester>,
    onTab: (Int) -> Unit,
    onFocusChange: (Boolean) -> Unit,
) {
    val granted by c.usageAccess.granted.collectAsStateWithLifecycle()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("ByteTelly", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Palette.text)
        Spacer(Modifier.width(32.dp))
        TabRow(
            selectedTabIndex = selected,
            modifier = Modifier
                .weight(1f)
                .onFocusChanged { onFocusChange(it.hasFocus) }
                // Entering the tab bar from below always lands on the open tab. Without this, focus
                // search picks the geometrically nearest title, and tabs switch on focus.
                .focusProperties { onEnter = { requesters[selected].requestFocus() } },
        ) {
            tabs.forEachIndexed { i, title ->
                key(i) {
                    Tab(
                        selected = i == selected,
                        onFocus = { onTab(i) },
                        modifier = Modifier.focusRequester(requesters[i]),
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
}

@Composable
private fun ExitDialog(onExit: () -> Unit, onDismiss: () -> Unit) {
    val exitFocus = remember { FocusRequester() }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .width(440.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Palette.surfaceRaised)
                .padding(28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Exit ByteTelly?", style = MaterialTheme.typography.headlineSmall, color = Palette.text)
            Note("Nothing keeps running after you exit.")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onExit, modifier = Modifier.focusRequester(exitFocus)) { Text("Exit") }
                OutlinedButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    }
    LaunchedEffect(Unit) { runCatching { exitFocus.requestFocus() } }
}
