package io.github.skavos.calmlauncher.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import io.github.skavos.calmlauncher.core.gesture.SwipeDirection
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.moments.Moment
import java.io.IOException
import java.time.DayOfWeek
import java.time.LocalDate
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
                showStatusBar = prefs[SHOW_STATUS_BAR] ?: false,
                alwaysDark = prefs[ALWAYS_DARK] ?: false,
                collectedPackages = prefs[COLLECTED].orEmpty(),
                hiddenApps = prefs[HIDDEN].orEmpty().mapTo(HashSet(), ::AppKey),
                customLabels = SettingsCodec.decodeLabels(prefs[LABELS]),
                nightRestEnabled = prefs[NIGHT_REST] ?: false,
                bedtimeMinute = prefs[BEDTIME]?.takeIf { it in 0 until DAY } ?: LauncherSettings.DEFAULT_BEDTIME,
                wakeMinute = prefs[WAKE]?.takeIf { it in 0 until DAY } ?: LauncherSettings.DEFAULT_WAKE,
                freeDays = SettingsCodec.decodeDays(prefs[FREE_DAYS].orEmpty()),
                freeDaysEnabled = prefs[FREE_DAYS_ENABLED] ?: true,
                freeBedtimeMinute = prefs[FREE_BEDTIME]?.takeIf { it in 0 until DAY } ?: LauncherSettings.DEFAULT_BEDTIME,
                freeWakeMinute = prefs[FREE_WAKE]?.takeIf { it in 0 until DAY } ?: LauncherSettings.DEFAULT_WAKE,
                mutedMoments = SettingsCodec.mutedMoments(prefs[MUTED_MOMENTS].orEmpty(), prefs[WANTED_MOMENTS].orEmpty()),
                settledMoments = SettingsCodec.decodeSettled(prefs[SETTLED_MOMENTS]),
                showNextEvent = prefs[SHOW_NEXT_EVENT] ?: true,
                keepJournal = prefs[KEEP_JOURNAL] ?: true,
                alwaysAllowedPackages = prefs[ALWAYS_ALLOWED].orEmpty(),
                focusMinutes = prefs[FOCUS_MINUTES]?.takeIf { it > 0 } ?: LauncherSettings.DEFAULT_FOCUS_MINUTES,
                curboxGroupId = prefs[CURBOX_GROUP_ID],
                curboxGroupName = prefs[CURBOX_GROUP_NAME],
                focusUntil = prefs[FOCUS_UNTIL] ?: 0L,
                addedTiles = prefs[ADDED_TILES].orEmpty(),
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

    override suspend fun setAlwaysDark(dark: Boolean) {
        dataStore.edit { it[ALWAYS_DARK] = dark }
    }

    override suspend fun setShowStatusBar(show: Boolean) {
        dataStore.edit { it[SHOW_STATUS_BAR] = show }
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

    override suspend fun setCustomLabel(app: AppKey, label: String?) {
        dataStore.edit { prefs ->
            val current = SettingsCodec.decodeLabels(prefs[LABELS])
            val clean = label?.let(SettingsCodec::cleanLabel)
            prefs[LABELS] = SettingsCodec.encodeLabels(if (clean == null) current - app else current + (app to clean))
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

    override suspend fun setSleepPlan(plan: SleepPlan) {
        dataStore.edit { prefs ->
            prefs[BEDTIME] = plan.usual.bedtimeMinute
            prefs[WAKE] = plan.usual.wakeMinute
            putFreeDays(prefs, plan.freeDays, plan.free, enabled = true)
        }
    }

    override suspend fun setFreeDaysEnabled(enabled: Boolean) {
        dataStore.edit { it[FREE_DAYS_ENABLED] = enabled }
    }

    override suspend fun setMomentShown(moment: Moment, shown: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[MUTED_MOMENTS].orEmpty()
            prefs[MUTED_MOMENTS] = if (shown) current - moment.name else current + moment.name
            val wanted = prefs[WANTED_MOMENTS].orEmpty()
            prefs[WANTED_MOMENTS] = if (shown && moment.isOptional) wanted + moment.name else wanted - moment.name
        }
    }

    override suspend fun settleMoment(moment: Moment, day: LocalDate) {
        dataStore.edit { prefs ->
            prefs[SETTLED_MOMENTS] = SettingsCodec.encodeSettled(SettingsCodec.decodeSettled(prefs[SETTLED_MOMENTS]) + (moment to day))
        }
    }

    override suspend fun setShowNextEvent(show: Boolean) {
        dataStore.edit { it[SHOW_NEXT_EVENT] = show }
    }

    override suspend fun setKeepJournal(keep: Boolean) {
        dataStore.edit { it[KEEP_JOURNAL] = keep }
    }

    private fun putFreeDays(prefs: MutablePreferences, days: Set<DayOfWeek>, times: SleepTimes, enabled: Boolean) {
        prefs[FREE_DAYS] = days.mapTo(HashSet()) { it.value.toString() }
        prefs[FREE_DAYS_ENABLED] = enabled
        prefs[FREE_BEDTIME] = times.bedtimeMinute
        prefs[FREE_WAKE] = times.wakeMinute
    }

    override suspend fun setAlwaysAllowed(packageName: String, allowed: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[ALWAYS_ALLOWED].orEmpty()
            prefs[ALWAYS_ALLOWED] = if (allowed) current + packageName else current - packageName
        }
    }

    override suspend fun setFocusMinutes(minutes: Int) {
        require(minutes > 0)
        dataStore.edit { it[FOCUS_MINUTES] = minutes }
    }

    override suspend fun setCurboxGroup(id: String?, name: String?) {
        dataStore.edit { prefs ->
            if (id == null) {
                prefs.remove(CURBOX_GROUP_ID)
                prefs.remove(CURBOX_GROUP_NAME)
            } else {
                prefs[CURBOX_GROUP_ID] = id
                if (name == null) prefs.remove(CURBOX_GROUP_NAME) else prefs[CURBOX_GROUP_NAME] = name
            }
        }
    }

    override suspend fun setFocusUntil(epochMillis: Long) {
        dataStore.edit { it[FOCUS_UNTIL] = epochMillis }
    }

    override suspend fun setTileAdded(tile: String, added: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[ADDED_TILES].orEmpty()
            prefs[ADDED_TILES] = if (added) current + tile else current - tile
        }
    }

    override suspend fun replaceAll(settings: LauncherSettings) {
        dataStore.edit { prefs ->
            // A running focus session, the added tiles and today's settled lines are device state: an import keeps them.
            val focusUntil = prefs[FOCUS_UNTIL]
            val addedTiles = prefs[ADDED_TILES]
            val settledMoments = prefs[SETTLED_MOMENTS]
            prefs.clear()
            focusUntil?.let { prefs[FOCUS_UNTIL] = it }
            addedTiles?.let { prefs[ADDED_TILES] = it }
            settledMoments?.let { prefs[SETTLED_MOMENTS] = it }
            prefs[FAVORITES] = SettingsCodec.encodeKeys(settings.favorites)
            settings.swipeLeft?.let { prefs[SWIPE_LEFT] = it.value }
            settings.swipeRight?.let { prefs[SWIPE_RIGHT] = it.value }
            prefs[TOOLS] = SettingsCodec.encodeTools(settings.tools)
            prefs[DISTRACTING] = settings.distractingPackages
            prefs[COLLECTED] = settings.collectedPackages
            prefs[SHOW_SCREEN_TIME] = settings.showScreenTime
            prefs[SHOW_STATUS_BAR] = settings.showStatusBar
            prefs[ALWAYS_DARK] = settings.alwaysDark
            prefs[HIDDEN] = settings.hiddenApps.mapTo(HashSet()) { it.value }
            prefs[LABELS] = SettingsCodec.encodeLabels(settings.customLabels)
            prefs[NIGHT_REST] = settings.nightRestEnabled
            prefs[BEDTIME] = settings.bedtimeMinute
            prefs[WAKE] = settings.wakeMinute
            putFreeDays(
                prefs,
                settings.freeDays,
                SleepTimes(settings.freeBedtimeMinute, settings.freeWakeMinute),
                settings.freeDaysEnabled,
            )
            prefs[MUTED_MOMENTS] = settings.mutedMoments.mapTo(HashSet()) { it.name }
            prefs[WANTED_MOMENTS] = SettingsCodec.wantedMoments(settings.mutedMoments)
            prefs[SHOW_NEXT_EVENT] = settings.showNextEvent
            prefs[KEEP_JOURNAL] = settings.keepJournal
            prefs[ALWAYS_ALLOWED] = settings.alwaysAllowedPackages
            prefs[FOCUS_MINUTES] = settings.focusMinutes
            settings.curboxGroupId?.let { prefs[CURBOX_GROUP_ID] = it }
            settings.curboxGroupName?.let { prefs[CURBOX_GROUP_NAME] = it }
        }
    }

    private companion object {
        val FAVORITES = stringPreferencesKey("favorites")
        val SWIPE_LEFT = stringPreferencesKey("swipe_left")
        val SWIPE_RIGHT = stringPreferencesKey("swipe_right")
        val TOOLS = stringPreferencesKey("tools")
        val DISTRACTING = stringSetPreferencesKey("distracting_packages")
        val SHOW_SCREEN_TIME = booleanPreferencesKey("show_screen_time")
        val SHOW_STATUS_BAR = booleanPreferencesKey("show_status_bar")
        val ALWAYS_DARK = booleanPreferencesKey("always_dark")
        val COLLECTED = stringSetPreferencesKey("collected_packages")
        val HIDDEN = stringSetPreferencesKey("hidden_apps")
        val LABELS = stringPreferencesKey("custom_labels")
        val NIGHT_REST = booleanPreferencesKey("night_rest")
        val BEDTIME = intPreferencesKey("bedtime_minute")
        val WAKE = intPreferencesKey("wake_minute")
        val ALWAYS_ALLOWED = stringSetPreferencesKey("always_allowed_packages")
        val FOCUS_MINUTES = intPreferencesKey("focus_minutes")
        val CURBOX_GROUP_ID = stringPreferencesKey("curbox_group_id")
        val CURBOX_GROUP_NAME = stringPreferencesKey("curbox_group_name")
        val FOCUS_UNTIL = longPreferencesKey("focus_until")
        val ADDED_TILES = stringSetPreferencesKey("added_tiles")
        val FREE_DAYS = stringSetPreferencesKey("free_days")
        val FREE_DAYS_ENABLED = booleanPreferencesKey("free_days_enabled")
        val FREE_BEDTIME = intPreferencesKey("free_bedtime_minute")
        val FREE_WAKE = intPreferencesKey("free_wake_minute")
        val MUTED_MOMENTS = stringSetPreferencesKey("muted_moments")
        val WANTED_MOMENTS = stringSetPreferencesKey("wanted_moments")
        val SETTLED_MOMENTS = stringPreferencesKey("settled_moments")
        val SHOW_NEXT_EVENT = booleanPreferencesKey("show_next_event")
        val KEEP_JOURNAL = booleanPreferencesKey("keep_journal")
        const val DAY = 24 * 60
    }
}
