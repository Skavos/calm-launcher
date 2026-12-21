package io.github.skavos.calmlauncher.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import io.github.skavos.calmlauncher.core.gesture.SwipeDirection
import io.github.skavos.calmlauncher.data.apps.AppKey
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    override val settings: Flow<LauncherSettings> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { prefs ->
            LauncherSettings(
                favorites = SettingsCodec.decodeKeys(prefs[FAVORITES]),
                swipeLeft = prefs[SWIPE_LEFT]?.let(::AppKey),
                swipeRight = prefs[SWIPE_RIGHT]?.let(::AppKey),
                tools = SettingsCodec.decodeTools(prefs[TOOLS]),
                distractingPackages = prefs[DISTRACTING].orEmpty(),
                showScreenTime = prefs[SHOW_SCREEN_TIME] ?: true,
                collectedPackages = prefs[COLLECTED].orEmpty(),
                hiddenApps = prefs[HIDDEN].orEmpty().mapTo(HashSet(), ::AppKey),
                nightRestEnabled = prefs[NIGHT_REST] ?: false,
                bedtimeMinute = prefs[BEDTIME]?.takeIf { it in 0 until DAY } ?: LauncherSettings.DEFAULT_BEDTIME,
                wakeMinute = prefs[WAKE]?.takeIf { it in 0 until DAY } ?: LauncherSettings.DEFAULT_WAKE,
                alwaysAllowedPackages = prefs[ALWAYS_ALLOWED].orEmpty(),
            )
        }
        .distinctUntilChanged()

    override suspend fun setFavorites(favorites: List<AppKey>) {
        dataStore.edit { it[FAVORITES] = SettingsCodec.encodeKeys(favorites) }
    }

    override suspend fun setSwipeTarget(direction: SwipeDirection, app: AppKey?) {
        val key = when (direction) {
            SwipeDirection.Left -> SWIPE_LEFT
            SwipeDirection.Right -> SWIPE_RIGHT
            SwipeDirection.Up, SwipeDirection.Down ->
                throw IllegalArgumentException("Swipe $direction is not configurable")
        }
        dataStore.edit { prefs ->
            if (app == null) {
                prefs.remove(key)
            } else {
                prefs[key] = app.value
            }
        }
    }

    override suspend fun setTools(favorite: AppKey, tools: List<AppKey>) {
        dataStore.edit { prefs ->
            val current = SettingsCodec.decodeTools(prefs[TOOLS])
            prefs[TOOLS] = SettingsCodec.encodeTools(current + (favorite to tools))
        }
    }

    override suspend fun setDistracting(packageName: String, distracting: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[DISTRACTING].orEmpty()
            prefs[DISTRACTING] = if (distracting) current + packageName else current - packageName
        }
    }

    override suspend fun setShowScreenTime(show: Boolean) {
        dataStore.edit { it[SHOW_SCREEN_TIME] = show }
    }

    override suspend fun setCollected(packageName: String, collected: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[COLLECTED].orEmpty()
            prefs[COLLECTED] = if (collected) current + packageName else current - packageName
        }
    }

    override suspend fun setHidden(app: AppKey, hidden: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[HIDDEN].orEmpty()
            prefs[HIDDEN] = if (hidden) current + app.value else current - app.value
        }
    }

    override suspend fun setNightRestEnabled(enabled: Boolean) {
        dataStore.edit { it[NIGHT_REST] = enabled }
    }

    override suspend fun setBedtime(minute: Int) {
        require(minute in 0 until DAY)
        dataStore.edit { it[BEDTIME] = minute }
    }

    override suspend fun setWakeTime(minute: Int) {
        require(minute in 0 until DAY)
        dataStore.edit { it[WAKE] = minute }
    }

    override suspend fun setAlwaysAllowed(packageName: String, allowed: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[ALWAYS_ALLOWED].orEmpty()
            prefs[ALWAYS_ALLOWED] = if (allowed) current + packageName else current - packageName
        }
    }

    override suspend fun replaceAll(settings: LauncherSettings) {
        dataStore.edit { prefs ->
            prefs.clear()
            prefs[FAVORITES] = SettingsCodec.encodeKeys(settings.favorites)
            settings.swipeLeft?.let { prefs[SWIPE_LEFT] = it.value }
            settings.swipeRight?.let { prefs[SWIPE_RIGHT] = it.value }
            prefs[TOOLS] = SettingsCodec.encodeTools(settings.tools)
            prefs[DISTRACTING] = settings.distractingPackages
            prefs[COLLECTED] = settings.collectedPackages
            prefs[SHOW_SCREEN_TIME] = settings.showScreenTime
            prefs[HIDDEN] = settings.hiddenApps.mapTo(HashSet()) { it.value }
            prefs[NIGHT_REST] = settings.nightRestEnabled
            prefs[BEDTIME] = settings.bedtimeMinute
            prefs[WAKE] = settings.wakeMinute
            prefs[ALWAYS_ALLOWED] = settings.alwaysAllowedPackages
        }
    }

    private companion object {
        val FAVORITES = stringPreferencesKey("favorites")
        val SWIPE_LEFT = stringPreferencesKey("swipe_left")
        val SWIPE_RIGHT = stringPreferencesKey("swipe_right")
        val TOOLS = stringPreferencesKey("tools")
        val DISTRACTING = stringSetPreferencesKey("distracting_packages")
        val SHOW_SCREEN_TIME = booleanPreferencesKey("show_screen_time")
        val COLLECTED = stringSetPreferencesKey("collected_packages")
        val HIDDEN = stringSetPreferencesKey("hidden_apps")
        val NIGHT_REST = booleanPreferencesKey("night_rest")
        val BEDTIME = intPreferencesKey("bedtime_minute")
        val WAKE = intPreferencesKey("wake_minute")
        val ALWAYS_ALLOWED = stringSetPreferencesKey("always_allowed_packages")
        const val DAY = 24 * 60
    }
}
