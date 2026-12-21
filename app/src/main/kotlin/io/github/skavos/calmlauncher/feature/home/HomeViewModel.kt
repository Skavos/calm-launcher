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
import io.github.skavos.calmlauncher.data.rest.RestPhase
import io.github.skavos.calmlauncher.data.settings.Favorites
import io.github.skavos.calmlauncher.data.settings.LauncherSettings
import io.github.skavos.calmlauncher.data.settings.SettingsRepository
import io.github.skavos.calmlauncher.data.system.SystemActions
import io.github.skavos.calmlauncher.data.usage.UsageRepository
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HomeNavigation { Search, Hub }

class HomeViewModel(
    /** End of the running focus session in epoch millis (see FocusRepository). */
    focusUntil: StateFlow<Long>,
    private val apps: AppsRepository,
    private val settings: SettingsRepository,
    private val opener: AppOpener,
    private val systemActions: SystemActions,
    usage: UsageRepository,
    ticks: Flow<LocalDateTime>,
    private val is24Hour: () -> Boolean,
    /** Starts a focus session; at night it lasts until after wake-up (see FocusPlan). */
    private val startFocus: () -> Unit = {},
    private val formatter: ClockFormatter = ClockFormatter(),
    private val zone: ZoneId = ZoneId.systemDefault(),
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
        combine(apps.apps, settings.settings, ticks, screenTime, focusUntil) { appList, launcherSettings, now, usageText, focusEnd ->
            val visible = appList.filterNot { launcherSettings.isDistracting(it.key) }
            val focusEndTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(focusEnd), zone)
            val minuteOfDay = now.hour * 60 + now.minute
            val phase = if (launcherSettings.nightRestEnabled) {
                NightRest.phaseAt(minuteOfDay, launcherSettings.bedtimeMinute, launcherSettings.wakeMinute)
            } else {
                RestPhase.None
            }
            val focusRunning = focusEndTime.isAfter(now)
            HomeUiState(
                time = formatter.time(now.toLocalTime(), is24Hour()),
                date = formatter.date(now.toLocalDate()),
                backgroundArgb = CircadianBackground.colorAt(now.toLocalTime()),
                favorites = Favorites.resolve(launcherSettings.favorites, visible).map { favorite ->
                    favorite.toUi(tools = Favorites.resolve(launcherSettings.tools[favorite.key].orEmpty(), visible))
                },
                screenTime = usageText,
                focusUntil = if (focusRunning) NightRest.format(focusEndTime.hour * 60 + focusEndTime.minute) else null,
                restLine = NightRest.lineAt(
                    minuteOfDay = minuteOfDay,
                    enabled = launcherSettings.nightRestEnabled,
                    bedtime = launcherSettings.bedtimeMinute,
                    wake = launcherSettings.wakeMinute,
                ),
                focusOffer = when {
                    focusRunning -> null
                    phase == RestPhase.WindDown || phase == RestPhase.Night ->
                        FocusOffer(overnight = true, until = NightRest.format(launcherSettings.wakeMinute + NightRest.MORNING_MINUTES))
                    // Waking up is when the hand reaches for the phone out of habit.
                    phase == RestPhase.Morning ->
                        FocusOffer(overnight = false, until = NightRest.format(launcherSettings.wakeMinute + NightRest.MORNING_MINUTES))
                    else -> null
                },
                showStatusBar = launcherSettings.showStatusBar,
                isLoaded = true,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000), HomeUiState.Initial)

    /** Opens a favourite or one of its tools. */
    fun onAppClick(key: AppKey) {
        opener.open(key)
    }

    fun onShowDetails(key: AppKey): Boolean = apps.showDetails(key)

    /** Long-press menu on a favourite: remove it where you see it. */
    fun onRemoveFavorite(key: AppKey) {
        viewModelScope.launch {
            val current = settings.settings.first()
            val visible = apps.apps.first().filterNot { current.isDistracting(it.key) }
            val keys = Favorites.resolve(current.favorites, visible).map { it.key }
            if (key in keys) settings.setFavorites(keys - key)
        }
    }

    /** The evening or morning offer: runs until half an hour after wake-up (see FocusPlan). */
    fun onStartOfferedFocus() = startFocus()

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
