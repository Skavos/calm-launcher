package io.github.skavos.calmlauncher.data.settings

import io.github.skavos.calmlauncher.core.gesture.SwipeDirection
import io.github.skavos.calmlauncher.data.apps.AppKey
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {

    val settings: Flow<LauncherSettings>

    suspend fun setFavorites(favorites: List<AppKey>)

    /** Only [SwipeDirection.Left] and [SwipeDirection.Right] are configurable. */
    suspend fun setSwipeTarget(direction: SwipeDirection, app: AppKey?)

    /** Replaces the tool list of [favorite]; an empty list removes it. */
    suspend fun setTools(favorite: AppKey, tools: List<AppKey>)

    suspend fun setDistracting(packageName: String, distracting: Boolean)

    suspend fun setShowScreenTime(show: Boolean)

    suspend fun setCollected(packageName: String, collected: Boolean)

    suspend fun setHidden(app: AppKey, hidden: Boolean)

    suspend fun setNightRestEnabled(enabled: Boolean)

    /** Minutes of the day (0..1439). */
    suspend fun setBedtime(minute: Int)

    suspend fun setWakeTime(minute: Int)

    suspend fun setAlwaysAllowed(packageName: String, allowed: Boolean)

    /** Replaces everything at once (backup import). */
    suspend fun replaceAll(settings: LauncherSettings)
}
