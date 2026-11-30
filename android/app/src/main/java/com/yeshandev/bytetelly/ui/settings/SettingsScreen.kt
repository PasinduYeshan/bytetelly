package com.yeshandev.bytetelly.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Button
import androidx.tv.material3.Text
import com.yeshandev.bytetelly.AppContainer
import com.yeshandev.bytetelly.BuildConfig
import com.yeshandev.bytetelly.ui.components.FocusableBlock
import com.yeshandev.bytetelly.ui.components.Note
import com.yeshandev.bytetelly.ui.components.SectionTitle
import com.yeshandev.bytetelly.ui.theme.Palette

@Composable
fun SettingsScreen(c: AppContainer, settingsMissing: Boolean, onOpenUsageSettings: () -> Unit) {
    val granted by c.usageAccess.granted.collectAsStateWithLifecycle()
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(key = "mode") {
            Section("Monitoring mode") {
                Text("● Passive monitoring (active)", color = Palette.ok)
                Note("Uses Android's own statistics. No VPN, no traffic interception, nothing runs in the background.")
                Text("○ Live monitoring — not available in this version", color = Palette.textMuted)
                Note("Live per-app speed will use a local VPN. It ships only once forwarding is proven stable.")
            }
        }
        item(key = "access") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    SectionTitle("Usage Access: " + if (granted) "granted" else "not granted")
                    Button(onClick = onOpenUsageSettings) { Text(if (granted) "Manage" else "Grant") }
                }
                if (settingsMissing) Note("This TV has no Usage Access screen.")
                Note("Without a settings screen, run from a computer: ${c.usageAccess.adbCommand}")
            }
        }
        item(key = "accuracy") {
            Section("What the numbers mean") {
                Note("Download and upload speed: live, whole device, all interfaces. Not split by app.")
                Note("Per-app and daily totals: Android's network history. Recorded in 2-hour blocks per app, so recent activity can appear late and day boundaries are approximate.")
                Note("Wi-Fi only: Android's public history API does not report Ethernet. On Ethernet, per-app totals are unavailable until Live Mode.")
                Note("Apps ByteTelly cannot see (no launcher entry) appear as Unknown app with their UID. Platform services are grouped as Android system.")
            }
        }
        item(key = "privacy") {
            Section("Privacy") {
                Note("ByteTelly has no internet permission in this version, so it cannot send anything anywhere.")
                Note("It reads byte counts only. It never sees what apps send, which sites they visit, or your viewing history.")
                Note("No accounts, ads, analytics or tracking.")
            }
        }
        item(key = "about") {
            Section("About") {
                Note("ByteTelly ${BuildConfig.VERSION_NAME} · Know every byte your TV uses.")
                Note("Open source under the Apache License 2.0.")
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    FocusableBlock(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionTitle(title)
            content()
        }
    }
}
