package io.github.skavos.calmlauncher.data.settings

import io.github.skavos.calmlauncher.core.gesture.SwipeDirection
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.moments.Moment
import java.time.LocalDate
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

    suspend fun setShowStatusBar(show: Boolean)
    suspend fun setAlwaysDark(dark: Boolean)

    suspend fun setCollected(packageName: String, collected: Boolean)

    suspend fun setHidden(app: AppKey, hidden: Boolean)

    /** Renames [app] in Calm; null or blank restores the app's own name. */
    suspend fun setCustomLabel(app: AppKey, label: String?)

    suspend fun setNightRestEnabled(enabled: Boolean)

    /** Minutes of the day (0..1439). */
    suspend fun setBedtime(minute: Int)

    suspend fun setWakeTime(minute: Int)

    /** Replaces both pairs of times and the free days at once. */
    suspend fun setSleepPlan(plan: SleepPlan)

    suspend fun setFreeDaysEnabled(enabled: Boolean)

    suspend fun setMomentShown(moment: Moment, shown: Boolean)

    /** The line of [moment] stays away for the night that ends on [day]. */
    suspend fun settleMoment(moment: Moment, day: LocalDate)

    suspend fun setShowNextEvent(show: Boolean)

    suspend fun setKeepJournal(keep: Boolean)

    suspend fun setAlwaysAllowed(packageName: String, allowed: Boolean)

    suspend fun setFocusMinutes(minutes: Int)

    /** The Curbox focus group a session also starts; null for Calm alone. */
    suspend fun setCurboxGroup(id: String?, name: String?)

    /** End of the running focus session in epoch millis; 0 ends it. */
    suspend fun setFocusUntil(epochMillis: Long)

    /** Remembers whether a Quick Settings tile is in the user's panel, so Calm stops offering it. */
    suspend fun setTileAdded(tile: String, added: Boolean)

    /** Replaces everything at once (backup import). */
    suspend fun replaceAll(settings: LauncherSettings)
}
