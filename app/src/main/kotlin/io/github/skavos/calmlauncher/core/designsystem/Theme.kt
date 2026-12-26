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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.skavos.calmlauncher.core.time.minuteTicks
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.flow.map

private val text = Color(Palette.ON_BACKGROUND)
private val muted = Color(Palette.ON_BACKGROUND_MUTED)

/** Every role is neutral: no Material default purple may leak into menus or controls. */
private fun calmColorScheme(background: Color, raised: Color) = darkColorScheme(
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

/** 0 = night, 1 = day; read again every minute while the screen is visible. */
@Composable
private fun daylightNow(): Float {
    val changes = remember { minuteTicks(LocalDateTime::now).map { CircadianBackground.daylightFraction(it.toLocalTime()) } }
    val daylight by changes.collectAsStateWithLifecycle(initialValue = CircadianBackground.daylightFraction(LocalTime.now()))
    return daylight
}

/**
 * Calm is dark-only and never uses dynamic (wallpaper-derived) colour. All screens share the
 * background of the hour, so nothing jumps between home, search, settings and the pause. The
 * steps are too small to be seen, so there is no animation either.
 */
@Composable
fun CalmTheme(daylight: Float = daylightNow(), content: @Composable () -> Unit) {
    val background = CircadianBackground.colorAt(daylight)
    val raised = CircadianBackground.raisedAt(daylight)
    // A new scheme recomposes everything: only when a colour really is another one.
    val colorScheme = remember(background, raised) { calmColorScheme(Color(background), Color(raised)) }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = CalmTypography,
    ) {
        // Our screens draw their own background instead of a Material Surface, so nothing else sets
        // this: without it, untinted icons (back, remove, move up) fall back to black on near-black.
        CompositionLocalProvider(LocalContentColor provides text, content = content)
    }
}
