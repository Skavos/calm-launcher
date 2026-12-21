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
    /** Related tools shown on long-press of a favourite, in user order. */
    val tools: Map<AppKey, List<AppKey>> = emptyMap(),
    /** Track 2: hidden everywhere, reachable only by typing, always behind the gate. */
    val distractingPackages: Set<String> = emptySet(),
    /** Extra apps whose notifications go silently to the hub (distracting apps always do). */
    val collectedPackages: Set<String> = emptySet(),
    /** Not in the A–Z list, still found by search (no pause). Per app, not per package. */
    val hiddenApps: Set<AppKey> = emptySet(),
    /** Passive daily screen time under the date (needs usage access). */
    val showScreenTime: Boolean = true,
) {
    /** Apps whose notifications leave the shade for the silent hub. */
    val hubPackages: Set<String> get() = distractingPackages + collectedPackages

    fun swipeTarget(direction: SwipeDirection): AppKey? = when (direction) {
        SwipeDirection.Left -> swipeLeft
        SwipeDirection.Right -> swipeRight
        SwipeDirection.Up, SwipeDirection.Down -> null
    }
}
