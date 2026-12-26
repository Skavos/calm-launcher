package io.github.skavos.calmlauncher.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.skavos.calmlauncher.data.apps.AppEntry
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.apps.AppsRepository
import io.github.skavos.calmlauncher.data.gate.AppOpener
import io.github.skavos.calmlauncher.data.gate.OpenedFrom
import io.github.skavos.calmlauncher.data.settings.Favorites
import io.github.skavos.calmlauncher.data.settings.LauncherSettings
import io.github.skavos.calmlauncher.data.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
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

    private val _query = MutableStateFlow("")
    private val editLock = Mutex()

    /**
     * The text field reads this directly. Routing typed text through [uiState] (an asynchronous
     * combine) lets fast typing overtake the round trip, so letters get lost.
     */
    val query: StateFlow<String> = _query

    private val inputs: StateFlow<Pair<List<AppEntry>, LauncherSettings>?> =
        combine(apps.apps, settings.settings, ::Pair)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000), null)

    val uiState: StateFlow<SearchUiState> =
        combine(inputs.filterNotNull(), _query) { (appList, launcherSettings), q -> stateFor(q, appList, launcherSettings) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000), SearchUiState.Initial)

    private fun stateFor(q: String, appList: List<AppEntry>, s: LauncherSettings) =
        SearchUiState.from(q, appList, s.distractingPackages, s.favorites, s.hiddenApps, s.customLabels.keys)

    /** The state for exactly the text that is in the field right now, even if [uiState] lags. */
    fun currentState(): SearchUiState {
        val (appList, launcherSettings) = inputs.value ?: return uiState.value
        val q = _query.value
        return uiState.value.takeIf { it.query == q } ?: stateFor(q, appList, launcherSettings)
    }

    fun onQueryChange(value: String) {
        _query.value = value
    }

    /** Opens the app; distracting apps go through the breathing pause. */
    fun launch(key: AppKey): Boolean = opener.open(key, OpenedFrom.Search)

    /** Explicit confirmation (keyboard "Go") opens the best match; there is no auto-launch. */
    fun launchBestMatch(): Boolean = currentState().results.firstOrNull()?.let { launch(it.key) } ?: false

    /** Long-press menu: add to / remove from favourites (appended at the end, never re-sorted). */
    fun toggleFavorite(key: AppKey) {
        viewModelScope.launch {
            editLock.withLock {
                // Distracting favourites are invisible and must not take up a place (see SettingsViewModel).
                val current = settings.settings.first()
                val visible = apps.apps.first().filterNot { current.isDistracting(it.key) }
                val installed = Favorites.resolve(current.favorites, visible).map { it.key }
                val updated = Favorites.toggle(installed, key)
                if (updated != installed) settings.setFavorites(updated)
            }
        }
    }

    /** Long-press menu: the app disappears from the list right away. */
    fun markDistracting(key: AppKey) {
        viewModelScope.launch { settings.setDistracting(key.packageName, true) }
    }

    /** "Rückgängig" right after [markDistracting]: the app is back in the list. */
    fun unmarkDistracting(key: AppKey) {
        viewModelScope.launch { settings.setDistracting(key.packageName, false) }
    }

    fun showDetails(key: AppKey): Boolean = apps.showDetails(key)

    /** Long-press menu: out of the A–Z list (still found by search), or back in. */
    fun toggleHidden(key: AppKey) {
        viewModelScope.launch {
            editLock.withLock {
                settings.setHidden(key, key !in settings.settings.first().hiddenApps)
            }
        }
    }

    /** Long-press menu: a name of one's own ("Kilo" instead of "kilo"); null or blank restores the original. */
    fun rename(key: AppKey, label: String?) {
        viewModelScope.launch { settings.setCustomLabel(key, label) }
    }

    /** Long-press menu of a web app: unpin it from Calm. */
    fun removeShortcut(key: AppKey): Boolean = apps.removeShortcut(key)

    fun clear() {
        _query.value = ""
    }
}
