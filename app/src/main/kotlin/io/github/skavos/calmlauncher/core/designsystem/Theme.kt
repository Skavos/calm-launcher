package io.github.skavos.calmlauncher.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val background = Color(Palette.BACKGROUND_NIGHT)
private val raised = Color(Palette.SURFACE_RAISED)
private val text = Color(Palette.ON_BACKGROUND)
private val muted = Color(Palette.ON_BACKGROUND_MUTED)

/** Every role is neutral: no Material default purple may leak into menus or controls. */
private val CalmColorScheme = darkColorScheme(
    primary = text,
    onPrimary = background,
    primaryContainer = raised,
    onPrimaryContainer = text,
    secondary = muted,
    onSecondary = background,
    secondaryContainer = raised,
    onSecondaryContainer = text,
    tertiary = muted,
    onTertiary = background,
    tertiaryContainer = raised,
    onTertiaryContainer = text,
    background = background,
    onBackground = text,
    surface = background,
    onSurface = text,
    surfaceVariant = raised,
    onSurfaceVariant = muted,
    surfaceTint = background,
    inverseSurface = text,
    inverseOnSurface = background,
    inversePrimary = background,
    outline = Color(Palette.OUTLINE),
    outlineVariant = Color(Palette.OUTLINE),
    surfaceBright = raised,
    surfaceDim = background,
    surfaceContainerLowest = background,
    surfaceContainerLow = raised,
    surfaceContainer = raised,
    surfaceContainerHigh = raised,
    surfaceContainerHighest = raised,
)

/** Calm is dark-only and never uses dynamic (wallpaper-derived) colour. */
@Composable
fun CalmTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CalmColorScheme,
        content = content,
    )
}
