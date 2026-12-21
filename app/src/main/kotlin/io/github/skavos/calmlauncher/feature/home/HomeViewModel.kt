package io.github.skavos.calmlauncher.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.skavos.calmlauncher.core.designsystem.CircadianBackground
import io.github.skavos.calmlauncher.core.gesture.SwipeDirection
import io.github.skavos.calmlauncher.core.time.ClockFormatter
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.apps.AppsRepository
import io.github.skavos.calmlauncher.data.settings.Favorites
import io.github.skavos.calmlauncher.data.settings.LauncherSettings
import io.github.skavos.calmlauncher.data.settings.SettingsRepository
import io.github.skavos.calmlauncher.data.system.SystemActions
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class HomeViewModel(
    private val apps: AppsRepository,
    settings: SettingsRepository,
    private val systemActions: SystemActions,
    ticks: Flow<LocalDateTime>,
    private val is24Hour: () -> Boolean,
    private val formatter: ClockFormatter = ClockFormatter(),
) : ViewModel() {

    private val currentSettings: StateFlow<LauncherSettings> =
        settings.settings.stateIn(viewModelScope, SharingStarted.Eagerly, LauncherSettings())

    val uiState: StateFlow<HomeUiState> =
        combine(apps.apps, settings.settings, ticks) { appList, launcherSettings, now ->
            HomeUiState(
                time = formatter.time(now.toLocalTime(), is24Hour()),
                date = formatter.date(now.toLocalDate()),
                backgroundArgb = CircadianBackground.colorAt(now.toLocalTime()),
                favorites = Favorites.resolve(launcherSettings.favorites, appList)
                    .map { FavoriteUi(it.key, it.label, it.isWorkProfile) },
                isLoaded = true,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000), HomeUiState.Initial)

    fun onFavoriteClick(key: AppKey) {
        apps.launch(key)
    }

    fun onSwipe(direction: SwipeDirection) {
        when (direction) {
            SwipeDirection.Down -> systemActions.expandNotifications()
            SwipeDirection.Up -> Unit // Search and A–Z list arrive in PR 2.
            SwipeDirection.Left, SwipeDirection.Right ->
                currentSettings.value.swipeTarget(direction)?.let(apps::launch)
        }
    }
}
