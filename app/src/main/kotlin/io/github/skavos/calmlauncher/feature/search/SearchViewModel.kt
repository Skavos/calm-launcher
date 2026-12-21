package io.github.skavos.calmlauncher.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.apps.AppsRepository
import io.github.skavos.calmlauncher.data.gate.AppOpener
import io.github.skavos.calmlauncher.data.settings.Favorites
import io.github.skavos.calmlauncher.data.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** No history and no suggestions: the result depends only on the typed text and the app list. */
class SearchViewModel(
    private val apps: AppsRepository,
    private val settings: SettingsRepository,
    private val opener: AppOpener,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val editLock = Mutex()

    val uiState: StateFlow<SearchUiState> =
        combine(apps.apps, settings.settings, query) { appList, launcherSettings, q ->
            SearchUiState.from(q, appList, launcherSettings.distractingPackages, launcherSettings.favorites)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000), SearchUiState.Initial)

    fun onQueryChange(value: String) {
        query.value = value
    }

    /** Opens the app; distracting apps go through the breathing pause. */
    fun launch(key: AppKey): Boolean = opener.open(key)

    /** Explicit confirmation (keyboard "Go") opens the best match; there is no auto-launch. */
    fun launchBestMatch(): Boolean = uiState.value.results.firstOrNull()?.let { opener.open(it.key) } ?: false

    /** Long-press menu: add to / remove from favourites (appended at the end, never re-sorted). */
    fun toggleFavorite(key: AppKey) {
        viewModelScope.launch {
            editLock.withLock {
                val installed = Favorites.resolve(settings.settings.first().favorites, apps.apps.first()).map { it.key }
                val updated = Favorites.toggle(installed, key)
                if (updated != installed) settings.setFavorites(updated)
            }
        }
    }

    /** Long-press menu: the app disappears from the list right away. */
    fun markDistracting(key: AppKey) {
        viewModelScope.launch { settings.setDistracting(key.packageName, true) }
    }

    fun showDetails(key: AppKey): Boolean = apps.showDetails(key)

    fun clear() {
        query.value = ""
    }
}
