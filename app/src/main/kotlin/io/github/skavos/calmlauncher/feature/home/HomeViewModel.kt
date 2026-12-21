package io.github.skavos.calmlauncher.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.skavos.calmlauncher.core.designsystem.CircadianBackground
import io.github.skavos.calmlauncher.core.format.DurationFormat
import io.github.skavos.calmlauncher.core.gesture.SwipeDirection
import io.github.skavos.calmlauncher.core.time.ClockFormatter
import io.github.skavos.calmlauncher.data.apps.AppEntry
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.apps.AppsRepository
import io.github.skavos.calmlauncher.data.gate.AppOpener
import io.github.skavos.calmlauncher.data.notifications.HubTarget
import io.github.skavos.calmlauncher.data.rest.NightRest
import io.github.skavos.calmlauncher.data.settings.Favorites
import io.github.skavos.calmlauncher.data.settings.LauncherSettings
import io.github.skavos.calmlauncher.data.settings.SettingsRepository
import io.github.skavos.calmlauncher.data.system.SystemActions
import io.github.skavos.calmlauncher.data.usage.UsageRepository
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

enum class HomeNavigation { Search, Hub }

class HomeViewModel(
    private val apps: AppsRepository,
    settings: SettingsRepository,
    private val opener: AppOpener,
    private val systemActions: SystemActions,
    usage: UsageRepository,
    ticks: Flow<LocalDateTime>,
    private val is24Hour: () -> Boolean,
    private val formatter: ClockFormatter = ClockFormatter(),
) : ViewModel() {

    private val currentSettings: StateFlow<LauncherSettings> =
        settings.settings.stateIn(viewModelScope, SharingStarted.Eagerly, LauncherSettings())

    /**
     * Refreshed on every minute tick while the home screen is visible. stateIn keeps the last
     * value across short absences, so the line never flickers and never falls back to "0 Min.".
     */
    private val screenTime: StateFlow<String?> =
        combine(ticks, settings.settings.map { it.showScreenTime }.distinctUntilChanged()) { _, show -> show }
            .map { show -> if (show) usage.today()?.let { DurationFormat.format(it.totalMillis) } else null }
            .distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000), null)

    val uiState: StateFlow<HomeUiState> =
        combine(apps.apps, settings.settings, ticks, screenTime) { appList, launcherSettings, now, usageText ->
            val visible = appList.filterNot { launcherSettings.isDistracting(it.key) }
            HomeUiState(
                time = formatter.time(now.toLocalTime(), is24Hour()),
                date = formatter.date(now.toLocalDate()),
                backgroundArgb = CircadianBackground.colorAt(now.toLocalTime()),
                favorites = Favorites.resolve(launcherSettings.favorites, visible).map { favorite ->
                    favorite.toUi(tools = Favorites.resolve(launcherSettings.tools[favorite.key].orEmpty(), visible))
                },
                screenTime = usageText,
                restLine = NightRest.lineAt(
                    minuteOfDay = now.hour * 60 + now.minute,
                    enabled = launcherSettings.nightRestEnabled,
                    bedtime = launcherSettings.bedtimeMinute,
                    wake = launcherSettings.wakeMinute,
                ),
                isLoaded = true,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000), HomeUiState.Initial)

    /** Opens a favourite or one of its tools. */
    fun onAppClick(key: AppKey) {
        opener.open(key)
    }

    fun onShowDetails(key: AppKey): Boolean = apps.showDetails(key)

    /** Double tap on free space. Returns false if locking needs the accessibility service. */
    fun onDoubleTap(): Boolean = systemActions.lockScreen()

    /** Performs the swipe; returns where the UI should navigate, if anywhere. */
    fun onSwipe(direction: SwipeDirection): HomeNavigation? {
        when (direction) {
            SwipeDirection.Down -> systemActions.expandNotifications()
            SwipeDirection.Up -> return HomeNavigation.Search
            SwipeDirection.Left, SwipeDirection.Right -> {
                val target = currentSettings.value.swipeTarget(direction) ?: return null
                if (target == HubTarget.KEY) return HomeNavigation.Hub
                opener.open(target)
            }
        }
        return null
    }

    private fun AppEntry.toUi(tools: List<AppEntry>) = FavoriteUi(
        key = key,
        label = label,
        isWorkProfile = isWorkProfile,
        tools = tools.map { ToolUi(it.key, it.label) },
    )
}
