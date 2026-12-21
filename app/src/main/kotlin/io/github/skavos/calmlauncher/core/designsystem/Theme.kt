package io.github.skavos.calmlauncher.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CalmColorScheme = darkColorScheme(
    primary = Color(Palette.ON_BACKGROUND),
    onPrimary = Color(Palette.BACKGROUND_NIGHT),
    background = Color(Palette.BACKGROUND_NIGHT),
    onBackground = Color(Palette.ON_BACKGROUND),
    surface = Color(Palette.BACKGROUND_NIGHT),
    onSurface = Color(Palette.ON_BACKGROUND),
    onSurfaceVariant = Color(Palette.ON_BACKGROUND_MUTED),
)

/** Calm is dark-only and never uses dynamic (wallpaper-derived) colour. */
@Composable
fun CalmTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CalmColorScheme,
        content = content,
    )
}
