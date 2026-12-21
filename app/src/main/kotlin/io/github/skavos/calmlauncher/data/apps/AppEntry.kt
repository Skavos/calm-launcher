package io.github.skavos.calmlauncher.data.apps

import androidx.compose.runtime.Immutable

/** A launchable app. Deliberately holds no Drawable/Bitmap (see CLAUDE.md). */
@Immutable
data class AppEntry(
    val key: AppKey,
    val label: String,
    val isWorkProfile: Boolean = false,
)
