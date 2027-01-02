package io.github.skavos.calmlauncher.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.skavos.calmlauncher.core.gesture.SwipeDirection
import io.github.skavos.calmlauncher.data.apps.AppEntry
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.apps.AppsRepository
import io.github.skavos.calmlauncher.data.focus.CurboxGroup
import io.github.skavos.calmlauncher.data.focus.CurboxStatus
import io.github.skavos.calmlauncher.data.focus.FocusPlan
import io.github.skavos.calmlauncher.data.focus.FocusRepository
import io.github.skavos.calmlauncher.data.focus.FocusSession
import io.github.skavos.calmlauncher.data.moments.Moment
import io.github.skavos.calmlauncher.data.moments.Moments
import io.github.skavos.calmlauncher.data.notifications.HubTarget
import io.github.skavos.calmlauncher.data.rest.NightRest
import io.github.skavos.calmlauncher.data.settings.Favorites
import io.github.skavos.calmlauncher.data.settings.LauncherSettings
import io.github.skavos.calmlauncher.data.settings.SettingsBackup
import io.github.skavos.calmlauncher.data.settings.SettingsRepository
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class SettingsViewModel(
    private val apps: AppsRepository,
    private val settings: SettingsRepository,
    private val focus: FocusRepository? = null,
    private val launchFocus: suspend () -> Long = { 0L },
    private val endFocus: suspend () -> Boolean = { true },
    private val clock: () -> LocalDateTime = LocalDateTime::now,
    private val zone: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {

    private val editLock = Mutex()
    private val stopRefused = MutableStateFlow(false)

    val uiState: StateFlow<SettingsUiState> =
        combine(
            apps.apps,
            settings.settings,
            focus?.session ?: flowOf(FocusSession()),
            focus?.curboxStatus ?: flowOf(null),
            stopRefused,
        ) { appList, launcherSettings, session, curbox, refused ->
            val distracting = launcherSettings.distractingPackages
            // Distracting apps are invisible everywhere except the picker and a typed search.
            val visible = appList.filterNot { launcherSettings.isDistracting(it.key) }
            val favorites = Favorites.resolve(launcherSettings.favorites, visible)
            val favoriteKeys = favorites.mapTo(HashSet()) { it.key }
            val hidden = launcherSettings.hiddenApps
            fun labelOf(key: AppKey?) = key?.let { k -> appList.firstOrNull { it.key == k }?.label }
            fun available(key: AppKey?) = key?.takeIf { it == HubTarget.KEY || labelOf(it) != null }
            SettingsUiState(
                favorites = favorites.map { it.toRow(isFavorite = true) },
                allApps = visible.map { it.toRow(isFavorite = it.key in favoriteKeys, isHidden = it.key in hidden) },
                swipeLeftLabel = labelOf(launcherSettings.swipeLeft),
                swipeRightLabel = labelOf(launcherSettings.swipeRight),
                maxFavorites = Favorites.MAX,
                isLoaded = true,
                tools = launcherSettings.tools.mapValues { (_, keys) ->
                    Favorites.resolve(keys, appList).map { it.key }
                },
                maxTools = Favorites.MAX_TOOLS,
                // Web apps belong to the browser's package and are no package rows of their own.
                packages = appList.filterNot { it.isShortcut }.distinctBy { it.key.packageName }.map {
                    val packageName = it.key.packageName
                    PackageRowUi(
                        packageName = packageName,
                        label = it.label,
                        isChecked = packageName in distracting,
                        isCollected = packageName in launcherSettings.hubPackages,
                        isSuggested = it.isOftenDistracting,
                        isAlwaysAllowed = packageName in launcherSettings.alwaysAllowedPackages,
                    )
                },
                collectedCount = appList.mapTo(HashSet()) { it.key.packageName }
                    .count { it in launcherSettings.collectedPackages && it !in distracting },
                swipeLeft = available(launcherSettings.swipeLeft),
                swipeRight = available(launcherSettings.swipeRight),
                swipeLeftIsHub = launcherSettings.swipeLeft == HubTarget.KEY,
                swipeRightIsHub = launcherSettings.swipeRight == HubTarget.KEY,
                distractingCount = appList.mapTo(HashSet()) { it.key.packageName }.count { it in distracting },
                showScreenTime = launcherSettings.showScreenTime,
                showStatusBar = launcherSettings.showStatusBar,
                alwaysDark = launcherSettings.alwaysDark,
                hiddenCount = visible.count { it.key in hidden },
                hideableApps = appList.map {
                    val isDistracting = launcherSettings.isDistracting(it.key)
                    AppRowUi(
                        key = it.key,
                        label = it.label,
                        isWorkProfile = it.isWorkProfile,
                        isHidden = isDistracting || it.key in hidden,
                        isDistracting = isDistracting,
                    )
                },
                nightRestEnabled = launcherSettings.nightRestEnabled,
                bedtimeMinute = launcherSettings.bedtimeMinute,
                wakeMinute = launcherSettings.wakeMinute,
                bedtimeLabel = NightRest.format(launcherSettings.bedtimeMinute),
                wakeLabel = NightRest.format(launcherSettings.wakeMinute),
                freeDays = launcherSettings.freeDays.takeIf { it.isNotEmpty() }?.let {
                    FreeDaysUi(
                        days = dayNames(it),
                        bedtimeLabel = NightRest.format(launcherSettings.freeBedtimeMinute),
                        wakeLabel = NightRest.format(launcherSettings.freeWakeMinute),
                        isEnabled = launcherSettings.freeDaysEnabled,
                    )
                },
                moments = Moment.entries.map {
                    MomentRowUi(
                        moment = it,
                        isShown = it !in launcherSettings.mutedMoments,
                        hasApp = it.app.findIn(appList) != null,
                        from = Moments.usualStart(it, launcherSettings, knowsCalendar = true),
                        fromWithoutCalendar = Moments.usualStart(it, launcherSettings, knowsCalendar = false),
                    )
                }.filter { it.hasApp || !it.moment.isOptional },
                showNextEvent = launcherSettings.showNextEvent,
                keepJournal = launcherSettings.keepJournal,
                focus = focusUi(launcherSettings.forNight(clock()), session, curbox, refused),
                hubTileAdded = LauncherSettings.TILE_HUB in launcherSettings.addedTiles,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000), SettingsUiState.Initial)

    fun toggleFavorite(key: AppKey) = editFavorites { Favorites.toggle(it, key) }

    fun moveFavorite(key: AppKey, offset: Int) = editFavorites { Favorites.move(it, key, offset) }

    /** Adds or removes [tool] in the long-press pop-up of [favorite]. */
    fun toggleTool(favorite: AppKey, tool: AppKey) {
        if (favorite == tool) return
        viewModelScope.launch {
            editLock.withLock {
                val launcherSettings = settings.settings.first()
                val installed = Favorites.resolve(launcherSettings.tools[favorite].orEmpty(), apps.apps.first())
                val current = installed.map { it.key }
                val updated = Favorites.toggle(current, tool, max = Favorites.MAX_TOOLS)
                if (updated != current) settings.setTools(favorite, updated)
            }
        }
    }

    /** Track 2: hidden from home and the A–Z list, reachable by typing, always behind the pause. */
    fun toggleDistracting(packageName: String) {
        viewModelScope.launch {
            editLock.withLock {
                val current = packageName in settings.settings.first().distractingPackages
                settings.setDistracting(packageName, !current)
            }
        }
    }

    /** Extra apps whose notifications go silently to the hub. */
    fun toggleCollected(packageName: String) {
        viewModelScope.launch {
            editLock.withLock {
                val current = settings.settings.first()
                if (packageName in current.distractingPackages) return@withLock // always collected
                settings.setCollected(packageName, packageName !in current.collectedPackages)
            }
        }
    }

    /** Out of the A–Z list (still found by search), or back in. */
    fun toggleHidden(key: AppKey) {
        viewModelScope.launch {
            editLock.withLock {
                settings.setHidden(key, key !in settings.settings.first().hiddenApps)
            }
        }
    }

    suspend fun exportJson(): String = SettingsBackup.encode(settings.settings.first())

    /** Replaces all settings with the backup; false if [text] is no valid Calm backup. */
    suspend fun importJson(text: String): Boolean {
        val imported = try {
            SettingsBackup.decode(text)
        } catch (e: IllegalArgumentException) {
            return false
        }
        editLock.withLock { settings.replaceAll(imported) }
        return true
    }

    fun setShowScreenTime(show: Boolean) {
        viewModelScope.launch { settings.setShowScreenTime(show) }
    }

    fun setAlwaysDark(dark: Boolean) {
        viewModelScope.launch { settings.setAlwaysDark(dark) }
    }

    fun setShowStatusBar(show: Boolean) {
        viewModelScope.launch { settings.setShowStatusBar(show) }
    }

    fun setNightRestEnabled(enabled: Boolean) {
        viewModelScope.launch { settings.setNightRestEnabled(enabled) }
    }

    fun setBedtime(minuteOfDay: Int) {
        viewModelScope.launch { settings.setBedtime(minuteOfDay) }
    }

    fun setWakeTime(minuteOfDay: Int) {
        viewModelScope.launch { settings.setWakeTime(minuteOfDay) }
    }

    fun setFreeDaysEnabled(enabled: Boolean) {
        viewModelScope.launch { settings.setFreeDaysEnabled(enabled) }
    }

    fun setMomentShown(moment: Moment, shown: Boolean) {
        viewModelScope.launch { settings.setMomentShown(moment, shown) }
    }

    fun setShowNextEvent(show: Boolean) {
        viewModelScope.launch { settings.setShowNextEvent(show) }
    }

    fun setKeepJournal(keep: Boolean) {
        viewModelScope.launch { settings.setKeepJournal(keep) }
    }

    /** Apps that open without the pause during Nachtruhe (alarm, music, audiobooks). */
    fun toggleAlwaysAllowed(packageName: String) {
        viewModelScope.launch {
            editLock.withLock {
                val current = packageName in settings.settings.first().alwaysAllowedPackages
                settings.setAlwaysAllowed(packageName, !current)
            }
        }
    }

    /** The focus page opened (or Curbox's approval screen closed): ask Curbox again. */
    fun refreshCurbox() {
        val repository = focus ?: return
        viewModelScope.launch {
            repository.refreshCurboxStatus()
            repository.refresh()
        }
    }

    fun startFocus() {
        stopRefused.value = false
        viewModelScope.launch { launchFocus() }
    }

    /** Curbox did not join the running session: ask it once more. */
    fun retryCurbox() {
        val repository = focus ?: return
        viewModelScope.launch {
            repository.retryCurbox()
            repository.refreshCurboxStatus()
        }
    }

    fun stopFocus() {
        viewModelScope.launch { stopRefused.value = !endFocus() }
    }

    fun setFocusMinutes(minutes: Int) {
        viewModelScope.launch { settings.setFocusMinutes(minutes) }
    }

    /** null: focus runs in Calm alone. */
    fun selectCurboxGroup(group: CurboxGroup?) {
        viewModelScope.launch { settings.setCurboxGroup(group?.id, group?.name) }
    }

    private fun focusUi(s: LauncherSettings, session: FocusSession, curbox: CurboxStatus?, refused: Boolean): FocusUi {
        val now = clock()
        val end = LocalDateTime.ofInstant(Instant.ofEpochMilli(session.until), zone)
        val minuteOfDay = now.hour * 60 + now.minute
        val isRunning = end.isAfter(now)
        return FocusUi(
            minutes = s.focusMinutes,
            minuteChoices = (LauncherSettings.FOCUS_MINUTE_CHOICES + s.focusMinutes).distinct().sorted(),
            runningUntil = if (isRunning) NightRest.format(end.hour * 60 + end.minute) else null,
            overnightUntil = if (FocusPlan.isOvernight(minuteOfDay, s)) {
                NightRest.format(s.wakeMinute + NightRest.MORNING_MINUTES)
            } else {
                null
            },
            curbox = when (curbox) {
                null -> CurboxState.Unknown
                CurboxStatus.NotInstalled -> CurboxState.NotInstalled
                CurboxStatus.NotAllowed -> CurboxState.NotAllowed
                is CurboxStatus.Ready -> CurboxState.Ready
            },
            curboxGroups = (curbox as? CurboxStatus.Ready)?.groups.orEmpty(),
            curboxGroupId = s.curboxGroupId,
            curboxGroupName = s.curboxGroupName,
            stopRefused = refused && isRunning,
            withCurbox = isRunning && session.withCurbox,
            curboxProblem = session.curboxProblem.takeIf { isRunning },
            tileAdded = LauncherSettings.TILE_FOCUS in s.addedTiles,
        )
    }

    fun setSwipeTarget(direction: SwipeDirection, key: AppKey?) {
        viewModelScope.launch { settings.setSwipeTarget(direction, key) }
    }

    /**
     * Edits operate on the currently installed favourites, read fresh under a lock so that
     * quick consecutive taps never overwrite each other. Uninstalled favourites are dropped,
     * and so are favourites marked distracting since: they are invisible, so they must not
     * take up one of the six places either.
     */
    private fun editFavorites(edit: (List<AppKey>) -> List<AppKey>) {
        viewModelScope.launch {
            editLock.withLock {
                val launcherSettings = settings.settings.first()
                val visible = apps.apps.first().filterNot { launcherSettings.isDistracting(it.key) }
                val installed = Favorites.resolve(launcherSettings.favorites, visible)
                val current = installed.map { it.key }
                val updated = edit(current)
                if (updated != current) settings.setFavorites(updated)
            }
        }
    }

    private fun AppEntry.toRow(isFavorite: Boolean, isHidden: Boolean = false) =
        AppRowUi(key, label, isWorkProfile, isFavorite, isHidden)
}
