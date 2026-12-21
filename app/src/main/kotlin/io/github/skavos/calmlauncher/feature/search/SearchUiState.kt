package io.github.skavos.calmlauncher.feature.search

import androidx.compose.runtime.Immutable
import io.github.skavos.calmlauncher.data.apps.AppEntry
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.notifications.HubTarget
import io.github.skavos.calmlauncher.data.settings.Favorites

@Immutable
data class SearchItemUi(
    val key: AppKey,
    val label: String,
    val isWorkProfile: Boolean = false,
    val isFavorite: Boolean = false,
)

@Immutable
data class SearchUiState(
    val query: String,
    /** Formatted calculator result, or null if the query is no expression. */
    val calculation: String?,
    /** Ranked matches, best first. Empty while the query is empty. */
    val results: List<SearchItemUi>,
    /** Stable alphabetical list shown while the query is empty. */
    val allApps: List<SearchItemUi>,
    /** A–Z bar letters with the index of their first entry in [allApps]. */
    val letterPositions: Map<Char, Int>,
    val isLoaded: Boolean,
    /** The query deliberately names the notification hub ("Mitteilungen"). */
    val showHubEntry: Boolean = false,
    /** For the long-press menu: "Zu Favoriten" is offered only while there is room. */
    val canAddFavorite: Boolean = true,
) {
    val isQueryEmpty: Boolean get() = query.isBlank()

    companion object {
        val Initial = SearchUiState("", null, emptyList(), emptyList(), emptyMap(), isLoaded = false)

        /** Distracting apps never appear in the browsable list, only for a deliberate query. */
        fun from(
            query: String,
            apps: List<AppEntry>,
            distractingPackages: Set<String> = emptySet(),
            favorites: List<AppKey> = emptyList(),
        ): SearchUiState {
            val isDistracting = { app: AppEntry -> app.key.packageName in distractingPackages }
            val favoriteSet = favorites.toHashSet()
            fun AppEntry.toItem() = SearchItemUi(key, label, isWorkProfile, isFavorite = key in favoriteSet)
            val all = apps.filterNot(isDistracting).map { it.toItem() }
            return SearchUiState(
                query = query,
                calculation = Calculator.evaluate(query)?.let(Calculator::format),
                results = AppSearch.search(query, apps, isDistracting).map { it.toItem() },
                allApps = all,
                letterPositions = AlphabetIndex.firstPositions(all.map { it.label }),
                isLoaded = true,
                showHubEntry = HubTarget.matches(query),
                canAddFavorite = Favorites.resolve(favorites, apps.filterNot(isDistracting)).size < Favorites.MAX,
            )
        }
    }
}
