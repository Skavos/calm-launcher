package io.github.skavos.calmlauncher.core.designsystem

import androidx.compose.foundation.LocalIndication
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.skavos.calmlauncher.core.time.minuteTicks
import java.time.LocalDateTime
import kotlinx.coroutines.flow.map

/** The colours of this minute, for everything that draws sky, sea and sun itself. */
val LocalScenery = staticCompositionLocalOf { Palette.Day }

/**
 * Material's controls live in the sea. Every role is set: no default purple and no grey of
 * Material's own may leak into menus, dialogs or switches.
 */
private fun Scenery.toColorScheme() = run {
    val sea = Color(sea)
    val deep = Color(deep)
    val text = Color(onSea)
    val muted = Color(onSeaMuted)
    val accent = Color(accent)
    darkColorScheme(
        primary = accent,
        onPrimary = Color(Palette.INK),
        primaryContainer = deep,
        onPrimaryContainer = text,
        secondary = muted,
        onSecondary = sea,
        secondaryContainer = deep,
        onSecondaryContainer = text,
        tertiary = muted,
        onTertiary = sea,
        tertiaryContainer = deep,
        onTertiaryContainer = text,
        background = sea,
        onBackground = text,
        surface = sea,
        onSurface = text,
        surfaceVariant = deep,
        onSurfaceVariant = muted,
        surfaceTint = sea,
        inverseSurface = text,
        inverseOnSurface = sea,
        inversePrimary = sea,
        outline = muted.copy(alpha = OUTLINE_ALPHA),
        outlineVariant = muted.copy(alpha = LINE_ALPHA),
        surfaceBright = deep,
        surfaceDim = sea,
        surfaceContainerLowest = sea,
        surfaceContainerLow = deep,
        surfaceContainer = deep,
        surfaceContainerHigh = deep,
        surfaceContainerHighest = deep,
    )
}

private const val OUTLINE_ALPHA = 0.7f
private const val LINE_ALPHA = 0.18f

/** Read again every minute while the screen is visible; [at] may differ from day to day. */
@Composable
fun sceneryNow(key: Any, at: (LocalDateTime) -> Scenery): Scenery {
    val changes = remember(key) { minuteTicks(LocalDateTime::now).map(at) }
    val now = remember(key) { at(LocalDateTime.now()) }
    val scenery by changes.collectAsStateWithLifecycle(initialValue = now)
    return scenery
}

/**
 * Calm's own colours of the hour, never dynamic (wallpaper-derived) ones. All screens share
 * them, so nothing jumps between home, search, settings and the pause. The steps are too small
 * to be seen, so there is no animation either.
 */
@Composable
fun CalmTheme(scenery: Scenery = Palette.Day, content: @Composable () -> Unit) {
    val colorScheme = remember(scenery.sea, scenery.deep, scenery.onSea, scenery.accent) { scenery.toColorScheme() }
    MaterialTheme(colorScheme = colorScheme, typography = CalmTypography) {
        // Calm draws its own background instead of a Material Surface, so nothing else sets this:
        // without it, untinted icons fall back to black.
        CompositionLocalProvider(
            LocalContentColor provides colorScheme.onBackground,
            LocalScenery provides scenery,
            LocalIndication provides PressIndication(),
            content = content,
        )
    }
}
