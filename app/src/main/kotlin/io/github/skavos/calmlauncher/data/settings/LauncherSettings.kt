package io.github.skavos.calmlauncher.data.settings

import androidx.compose.runtime.Immutable
import io.github.skavos.calmlauncher.core.gesture.SwipeDirection
import io.github.skavos.calmlauncher.data.apps.AppKey

@Immutable
data class LauncherSettings(
    /** User-defined order; never re-sorted automatically. */
    val favorites: List<AppKey> = emptyList(),
    val swipeLeft: AppKey? = null,
    val swipeRight: AppKey? = null,
) {
    fun swipeTarget(direction: SwipeDirection): AppKey? = when (direction) {
        SwipeDirection.Left -> swipeLeft
        SwipeDirection.Right -> swipeRight
        SwipeDirection.Up, SwipeDirection.Down -> null
    }
}
