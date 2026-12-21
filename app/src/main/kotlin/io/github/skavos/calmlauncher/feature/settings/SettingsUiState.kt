package io.github.skavos.calmlauncher.feature.settings

import androidx.compose.runtime.Immutable
import io.github.skavos.calmlauncher.data.apps.AppKey

@Immutable
data class AppRowUi(
    val key: AppKey,
    val label: String,
    val isWorkProfile: Boolean = false,
    val isFavorite: Boolean = false,
)

@Immutable
data class SettingsUiState(
    val favorites: List<AppRowUi>,
    val allApps: List<AppRowUi>,
    val swipeLeftLabel: String?,
    val swipeRightLabel: String?,
    val maxFavorites: Int,
    val isLoaded: Boolean,
    /** Tools per favourite (installed ones only), for the tool editor. */
    val tools: Map<AppKey, List<AppKey>> = emptyMap(),
    val maxTools: Int = 0,
) {
    val canAddFavorite: Boolean get() = favorites.size < maxFavorites

    companion object {
        val Initial = SettingsUiState(
            favorites = emptyList(),
            allApps = emptyList(),
            swipeLeftLabel = null,
            swipeRightLabel = null,
            maxFavorites = 0,
            isLoaded = false,
        )
    }
}
