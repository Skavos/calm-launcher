package io.github.skavos.calmlauncher.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.skavos.calmlauncher.core.gesture.SwipeDirection
import io.github.skavos.calmlauncher.data.apps.AppEntry
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.apps.AppsRepository
import io.github.skavos.calmlauncher.data.notifications.HubTarget
import io.github.skavos.calmlauncher.data.rest.NightRest
import io.github.skavos.calmlauncher.data.settings.Favorites
import io.github.skavos.calmlauncher.data.settings.SettingsBackup
import io.github.skavos.calmlauncher.data.settings.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class SettingsViewModel(
    private val apps: AppsRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val editLock = Mutex()

    val uiState: StateFlow<SettingsUiState> =
        combine(apps.apps, settings.settings) { appList, launcherSettings ->
            val distracting = launcherSettings.distractingPackages
            // Distracting apps are invisible everywhere except the picker and a typed search.
            val visible = appList.filterNot { launcherSettings.isDistracting(it.key) }
            val favorites = Favorites.resolve(launcherSettings.favorites, visible)
            val favoriteKeys = favorites.mapTo(HashSet()) { it.key }
            val hidden = launcherSettings.hiddenApps
            fun labelOf(key: AppKey?) = key?.let { k -> appList.firstOrNull { it.key == k }?.label }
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
                swipeLeftIsHub = launcherSettings.swipeLeft == HubTarget.KEY,
                swipeRightIsHub = launcherSettings.swipeRight == HubTarget.KEY,
                distractingCount = appList.mapTo(HashSet()) { it.key.packageName }.count { it in distracting },
                showScreenTime = launcherSettings.showScreenTime,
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

    fun setNightRestEnabled(enabled: Boolean) {
        viewModelScope.launch { settings.setNightRestEnabled(enabled) }
    }

    fun setBedtime(minuteOfDay: Int) {
        viewModelScope.launch { settings.setBedtime(minuteOfDay) }
    }

    fun setWakeTime(minuteOfDay: Int) {
        viewModelScope.launch { settings.setWakeTime(minuteOfDay) }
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

    fun setSwipeTarget(direction: SwipeDirection, key: AppKey?) {
        viewModelScope.launch { settings.setSwipeTarget(direction, key) }
    }

    /**
     * Edits operate on the currently installed favourites, read fresh under a lock so that
     * quick consecutive taps never overwrite each other. Uninstalled favourites are dropped.
     */
    private fun editFavorites(edit: (List<AppKey>) -> List<AppKey>) {
        viewModelScope.launch {
            editLock.withLock {
                val installed = Favorites.resolve(settings.settings.first().favorites, apps.apps.first())
                val current = installed.map { it.key }
                val updated = edit(current)
                if (updated != current) settings.setFavorites(updated)
            }
        }
    }

    private fun AppEntry.toRow(isFavorite: Boolean, isHidden: Boolean = false) =
        AppRowUi(key, label, isWorkProfile, isFavorite, isHidden)
}
