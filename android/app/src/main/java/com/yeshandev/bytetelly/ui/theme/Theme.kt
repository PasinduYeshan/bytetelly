package com.yeshandev.bytetelly.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

object Palette {
    val background = Color(0xFF0D1117)
    val surface = Color(0xFF161B22)
    val surfaceRaised = Color(0xFF1F2630)
    val outline = Color(0xFF30363D)
    val text = Color(0xFFE6EDF3)
    val textMuted = Color(0xFF9DA7B3)
    val download = Color(0xFF4FC3F7)
    val upload = Color(0xFFFFB74D)
    val ok = Color(0xFF3FB950)
    val warn = Color(0xFFD29922)
    val focus = Color(0xFFE6EDF3)
}

/** TV overscan-safe padding (about 5% of a 960x540 dp screen). */
object Layout {
    val screenHorizontal = 48.dp
    val screenVertical = 24.dp
    val gap = 16.dp
}

@Composable
fun ByteTellyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Palette.download,
            onPrimary = Palette.background,
            background = Palette.background,
            onBackground = Palette.text,
            surface = Palette.surface,
            onSurface = Palette.text,
            surfaceVariant = Palette.surfaceRaised,
            onSurfaceVariant = Palette.textMuted,
            border = Palette.outline,
            inverseSurface = Palette.text,
            inverseOnSurface = Palette.background,
        ),
        content = content,
    )
}
