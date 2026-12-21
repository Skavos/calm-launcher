package io.github.skavos.calmlauncher.data.settings

import io.github.skavos.calmlauncher.core.gesture.SwipeDirection
import io.github.skavos.calmlauncher.data.apps.AppKey
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {

    val settings: Flow<LauncherSettings>

    suspend fun setFavorites(favorites: List<AppKey>)

    /** Only [SwipeDirection.Left] and [SwipeDirection.Right] are configurable. */
    suspend fun setSwipeTarget(direction: SwipeDirection, app: AppKey?)
}
