package io.github.skavos.calmlauncher.data.apps

import androidx.compose.runtime.Immutable

/** A launchable app. Deliberately holds no Drawable/Bitmap (see CLAUDE.md). */
@Immutable
data class AppEntry(
    val key: AppKey,
    val label: String,
    val isWorkProfile: Boolean = false,
    /** The app's own category says game, social, video or news: offered as a suggestion only. */
    val isOftenDistracting: Boolean = false,
) {
    /** A web app or other pinned shortcut (belongs to the browser's package). */
    val isShortcut: Boolean get() = key.isShortcut
}
