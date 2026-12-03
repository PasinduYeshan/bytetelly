package com.yeshandev.bytetelly.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Text
import com.yeshandev.bytetelly.data.AppCatalog
import com.yeshandev.bytetelly.data.OwnerInfo
import com.yeshandev.bytetelly.ui.theme.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Loading / permission / error / data state shared by screens. */
sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data object NeedsAccess : Load<Nothing>
    data class Failed(val message: String) : Load<Nothing>
    data class Ready<T>(val value: T) : Load<T>
}

@Composable
fun Label(text: String, modifier: Modifier = Modifier, color: Color = Palette.textMuted) {
    Text(text.uppercase(), modifier = modifier, style = MaterialTheme.typography.labelMedium, color = color)
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, style = MaterialTheme.typography.titleMedium, color = Palette.text)
}

@Composable
fun Note(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, style = MaterialTheme.typography.bodySmall, color = Palette.textMuted)
}

@Composable
fun StatTile(label: String, value: String, caption: String?, accent: Color, modifier: Modifier = Modifier) {
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(accent))
            Spacer(Modifier.width(8.dp))
            Label(label)
        }
        Text(
            value,
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.SemiBold,
            color = Palette.text,
        )
        if (caption != null) Note(caption)
    }
}

/** A non-interactive block the D-pad can still land on, so long text pages can be scrolled. */
@Composable
fun FocusableBlock(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clip(RoundedCornerShape(12.dp))
            .background(Palette.surface)
            .border(2.dp, if (focused) Palette.focus else Color.Transparent, RoundedCornerShape(12.dp))
            .padding(20.dp),
    ) { content() }
}

@Composable
fun AppIcon(catalog: AppCatalog, info: OwnerInfo, size: Dp = 40.dp) {
    val px = with(LocalDensity.current) { size.roundToPx() }
    val bitmap by produceState<ImageBitmap?>(null, info.packageName) {
        value = info.packageName?.let { withContext(Dispatchers.IO) { catalog.icon(it, px) } }
    }
    val shape = RoundedCornerShape(8.dp)
    val b = bitmap
    if (b != null) {
        Image(b, contentDescription = null, modifier = Modifier.size(size).clip(shape))
    } else {
        Box(Modifier.size(size).clip(shape).background(Palette.surfaceRaised), contentAlignment = Alignment.Center) {
            Text(info.label.take(1), color = LocalContentColor.current, style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** Explains Usage Access and offers both the Settings screen and the adb fallback. */
@Composable
fun UsageAccessPrompt(
    adbCommand: String,
    settingsMissing: Boolean,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Palette.surface)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionTitle("Allow Usage Access to see per-app data")
        Note(
            "Android keeps a history of how much data each app uses. ByteTelly needs Usage Access to read it. " +
                "It reads byte counts only, never what apps send or which sites they visit. " +
                "The live speed above works without it.",
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = onOpenSettings) { Text("Open Usage Access settings") }
            if (settingsMissing) Note("This TV has no Usage Access screen.", Modifier.padding(start = 4.dp))
        }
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
fun ErrorBox(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Note(message)
        OutlinedButton(onClick = onRetry) { Text("Try again") }
    }
}

/**
 * Scrolls [index] into view, waits for it to be laid out, then focuses it.
 * Returns false if the item could not take focus, so the caller can fall back to the tab bar.
 */
suspend fun focusItem(state: LazyListState, index: Int, requester: FocusRequester): Boolean {
    state.scrollToItem(index)
    withFrameNanos { }
    return runCatching { requester.requestFocus() }.isSuccess
}
