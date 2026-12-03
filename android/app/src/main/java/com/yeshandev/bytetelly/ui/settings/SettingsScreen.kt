package com.yeshandev.bytetelly.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Button
import androidx.tv.material3.ListItem
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.yeshandev.bytetelly.AppContainer
import com.yeshandev.bytetelly.BuildConfig
import com.yeshandev.bytetelly.ui.components.Note
import com.yeshandev.bytetelly.ui.theme.Palette

private enum class Section(val title: String) {
    MODE("Monitoring mode"),
    ACCESS("Usage Access"),
    NUMBERS("What the numbers mean"),
    PRIVACY("Privacy"),
    ABOUT("About"),
}

/** TV-style settings: sections on the left, the focused section's content on the right. */
@Composable
fun SettingsScreen(c: AppContainer, settingsMissing: Boolean, onOpenUsageSettings: () -> Unit) {
    val granted by c.usageAccess.granted.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val itemFocus = remember { List(Section.entries.size) { FocusRequester() } }
    val actionFocus = remember { FocusRequester() }
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        Column(Modifier.width(260.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Section.entries.forEachIndexed { i, section ->
                val (summary, summaryColor) = when (section) {
                    Section.MODE -> "Passive" to null
                    Section.ACCESS -> (if (granted) "Granted" else "Not granted") to (if (granted) Palette.ok else Palette.warn)
                    Section.NUMBERS -> "Speed, totals, Ethernet" to null
                    Section.PRIVACY -> "Nothing leaves this TV" to null
                    Section.ABOUT -> "Version ${BuildConfig.VERSION_NAME}" to null
                }
                // Like the TV's own settings, the content follows focus; OK does the same.
                ListItem(
                    selected = i == selected,
                    onClick = { selected = i },
                    modifier = Modifier
                        .focusRequester(itemFocus[i])
                        .onFocusChanged { if (it.isFocused) selected = i }
                        // Right goes to the section's button when it has one, and nowhere else:
                        // without this, focus search can jump up to the tab bar.
                        .focusProperties { right = if (section == Section.ACCESS) actionFocus else FocusRequester.Cancel },
                    headlineContent = { Text(section.title, maxLines = 1) },
                    supportingContent = {
                        Text(summary, color = summaryColor ?: LocalContentColor.current.copy(alpha = 0.75f), maxLines = 1)
                    },
                )
            }
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(12.dp))
                .background(Palette.surface)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val section = Section.entries[selected]
            Text(section.title, style = MaterialTheme.typography.headlineSmall, color = Palette.text)
            when (section) {
                Section.MODE -> ModeContent()
                Section.ACCESS -> AccessContent(
                    granted, settingsMissing, c.usageAccess.adbCommand, onOpenUsageSettings,
                    buttonFocus = actionFocus,
                    backTo = itemFocus[Section.ACCESS.ordinal],
                )
                Section.NUMBERS -> NumbersContent()
                Section.PRIVACY -> PrivacyContent()
                Section.ABOUT -> AboutContent()
            }
        }
    }
}

@Composable
private fun ModeContent() {
    Note("How ByteTelly measures your TV's data.")
    ModeOption(
        "Passive", "in use", active = true,
        "Reads Android's own statistics: live speed for the whole TV, and per-app totals from Android's history. " +
            "No VPN, and nothing runs after you exit.",
    )
    ModeOption(
        "Live", "coming later", active = false,
        "Live speed for each app, including on Ethernet, through a local VPN that stays on this TV.",
    )
}

@Composable
private fun ModeOption(name: String, state: String, active: Boolean, description: String) {
    val accent = if (active) Palette.ok else Palette.outline
    Row(
        Modifier
            .fillMaxWidth()
            .border(if (active) 2.dp else 1.dp, accent, RoundedCornerShape(10.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.padding(top = 3.dp).size(18.dp).border(2.dp, accent, CircleShape), contentAlignment = Alignment.Center) {
            if (active) Box(Modifier.size(8.dp).clip(CircleShape).background(accent))
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (active) Palette.text else Palette.textMuted,
                )
                Text(" · $state", style = MaterialTheme.typography.bodySmall, color = if (active) Palette.ok else Palette.textMuted)
            }
            Note(description)
        }
    }
}

@Composable
private fun AccessContent(
    granted: Boolean,
    settingsMissing: Boolean,
    adbCommand: String,
    onOpenUsageSettings: () -> Unit,
    buttonFocus: FocusRequester,
    backTo: FocusRequester,
) {
    Text(
        if (granted) "Granted" else "Not granted",
        style = MaterialTheme.typography.titleLarge,
        color = if (granted) Palette.ok else Palette.warn,
    )
    Note(
        "Usage Access lets ByteTelly read how much data each app used from Android's history. " +
            "It reads byte counts only. Live speed works without it.",
    )
    Button(
        onClick = onOpenUsageSettings,
        modifier = Modifier.focusRequester(buttonFocus).focusProperties { left = backTo },
    ) { Text(if (granted) "Manage" else "Grant") }
    if (settingsMissing) Note("This TV has no Usage Access screen.")
    // The adb route only matters until access is granted.
    if (!granted || settingsMissing) {
        Note("No settings screen on your TV? Grant it from a computer with adb:")
        Text(
            adbCommand,
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.text,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(Palette.background)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun NumbersContent() {
    Point("Live speed", "Whole TV, every network, updated each second. Not split by app.")
    Point(
        "App and daily totals",
        "From Android's history, saved in 2-hour blocks, so recent use can show up late and day edges are approximate.",
    )
    Point("Ethernet", "Android's history covers Wi-Fi only, so on Ethernet app totals stay empty until Live Mode.")
    Point(
        "Unknown app and Android system",
        "Apps without a launcher icon show their ID. System services are grouped as Android system.",
    )
}

@Composable
private fun PrivacyContent() {
    Point("Nothing leaves this TV", "ByteTelly has no internet permission, so it cannot send anything anywhere.")
    Point("Byte counts only", "It never sees what apps send, which sites they visit, or what you watch.")
    Point("No accounts", "No sign-in, ads, analytics or tracking.")
}

@Composable
private fun AboutContent() {
    Point("ByteTelly ${BuildConfig.VERSION_NAME}", "Know every byte your TV uses.")
    Point("Open source", "Apache License 2.0.")
    Point("History", "Android keeps about 90 days of network history, so ByteTelly can show up to 90 days.")
}

@Composable
private fun Point(title: String, text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = Palette.text)
        Note(text)
    }
}
