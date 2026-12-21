package io.github.skavos.calmlauncher.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.apps.AppsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** No history and no suggestions: the result depends only on the typed text and the app list. */
class SearchViewModel(private val apps: AppsRepository) : ViewModel() {

    private val query = MutableStateFlow("")

    val uiState: StateFlow<SearchUiState> =
        combine(apps.apps, query) { appList, q -> SearchUiState.from(q, appList) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000), SearchUiState.Initial)

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun launch(key: AppKey): Boolean = apps.launch(key)

    /** Explicit confirmation (keyboard "Go") opens the best match; there is no auto-launch. */
    fun launchBestMatch(): Boolean = uiState.value.results.firstOrNull()?.let { apps.launch(it.key) } ?: false

    fun clear() {
        query.value = ""
    }
}
