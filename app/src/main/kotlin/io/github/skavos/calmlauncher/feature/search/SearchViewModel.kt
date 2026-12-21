package io.github.skavos.calmlauncher.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.apps.AppsRepository
import io.github.skavos.calmlauncher.data.gate.AppOpener
import io.github.skavos.calmlauncher.data.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** No history and no suggestions: the result depends only on the typed text and the app list. */
class SearchViewModel(
    apps: AppsRepository,
    settings: SettingsRepository,
    private val opener: AppOpener,
) : ViewModel() {

    private val query = MutableStateFlow("")

    val uiState: StateFlow<SearchUiState> =
        combine(
            apps.apps,
            settings.settings.map { it.distractingPackages }.distinctUntilChanged(),
            query,
        ) { appList, distracting, q -> SearchUiState.from(q, appList, distracting) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000), SearchUiState.Initial)

    fun onQueryChange(value: String) {
        query.value = value
    }

    /** Opens the app; distracting apps go through the breathing pause. */
    fun launch(key: AppKey): Boolean = opener.open(key)

    /** Explicit confirmation (keyboard "Go") opens the best match; there is no auto-launch. */
    fun launchBestMatch(): Boolean = uiState.value.results.firstOrNull()?.let { opener.open(it.key) } ?: false

    fun clear() {
        query.value = ""
    }
}
