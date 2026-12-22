package io.github.skavos.calmlauncher.core.designsystem

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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

/**
 * The system font in one weight and without extra letter spacing: Material's mix of medium
 * titles and spaced-out body text looked restless next to each other. Only the clock is light.
 * Sizes are a step above Material's defaults; the user's font scale still applies (sp).
 */
private val CalmTypography: Typography = Typography().let { base ->
    fun TextStyle.calm(size: Int? = null, line: Int? = null) = copy(
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.sp,
        fontSize = size?.sp ?: fontSize,
        lineHeight = line?.sp ?: lineHeight,
    )
    Typography(
        displayLarge = base.displayLarge.calm(),
        displayMedium = base.displayMedium.calm(),
        displaySmall = base.displaySmall.calm(),
        headlineLarge = base.headlineLarge.calm(),
        headlineMedium = base.headlineMedium.calm(),
        headlineSmall = base.headlineSmall.calm(),
        titleLarge = base.titleLarge.calm(size = 22, line = 28),
        titleMedium = base.titleMedium.calm(size = 18, line = 24),
        titleSmall = base.titleSmall.calm(size = 16, line = 22),
        bodyLarge = base.bodyLarge.calm(size = 17, line = 24),
        bodyMedium = base.bodyMedium.calm(size = 15, line = 21),
        bodySmall = base.bodySmall.calm(size = 13, line = 18),
        labelLarge = base.labelLarge.calm(size = 16, line = 22),
        labelMedium = base.labelMedium.calm(size = 14, line = 20),
        labelSmall = base.labelSmall.calm(size = 12, line = 16),
    )
}

/** Calm is dark-only and never uses dynamic (wallpaper-derived) colour. */
@Composable
fun CalmTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CalmColorScheme,
        typography = CalmTypography,
    ) {
        // Our screens draw their own background instead of a Material Surface, so nothing else sets
        // this: without it, untinted icons (back, remove, move up) fall back to black on near-black.
        CompositionLocalProvider(LocalContentColor provides text, content = content)
    }
}
