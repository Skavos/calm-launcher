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
    /** Not in the A–Z list; shown only when typed. */
    val isHidden: Boolean = false,
    /** A web app pinned from the browser: "Entfernen" instead of "App-Info". */
    val isShortcut: Boolean = false,
    /** The user gave it a name of their own: "Umbenennen" also offers the original back. */
    val isRenamed: Boolean = false,
    /** Found only by a deliberate query; "Als ablenkend markieren" would change nothing. */
    val isDistracting: Boolean = false,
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

    /** Before the third letter it would be untrue: distracting apps are not looked up yet. */
    val foundNothing: Boolean
        get() = query.count { !it.isWhitespace() } >= AppSearch.MIN_DISTRACTING_QUERY && calculation == null && results.isEmpty() && !showHubEntry

    companion object {
        val Initial = SearchUiState("", null, emptyList(), emptyList(), emptyMap(), isLoaded = false)

        /** Distracting apps never appear in the browsable list, only for a deliberate query. */
        fun from(
            query: String,
            apps: List<AppEntry>,
            distractingPackages: Set<String> = emptySet(),
            favorites: List<AppKey> = emptyList(),
            hiddenApps: Set<AppKey> = emptySet(),
            renamedApps: Set<AppKey> = emptySet(),
        ): SearchUiState {
            // Web apps never inherit their browser's flag (see LauncherSettings.isDistracting).
            val isDistracting = { app: AppEntry -> !app.isShortcut && app.key.packageName in distractingPackages }
            val favoriteSet = favorites.toHashSet()
            fun AppEntry.toItem() = SearchItemUi(
                key = key,
                label = label,
                isWorkProfile = isWorkProfile,
                isFavorite = key in favoriteSet,
                isHidden = key in hiddenApps,
                isShortcut = isShortcut,
                isRenamed = key in renamedApps,
                isDistracting = isDistracting(this),
            )
            // Hidden apps leave the browsable list but stay one or two letters away.
            val all = apps.filterNot { isDistracting(it) || it.key in hiddenApps }.map { it.toItem() }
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
