package io.github.skavos.calmlauncher.data.notifications

import io.github.skavos.calmlauncher.core.normalizedForSearch
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.feature.search.AppSearch

/** The hub as a destination: a side-swipe target or a typed search entry, never a badge. */
object HubTarget {

    /** Stored like an app key so the existing swipe settings can hold it. */
    val KEY = AppKey("calm/hub#-1")

    private val KEYWORDS = listOf("Mitteilungen", "Benachrichtigungen", "Hub")

    /** Same deliberateness as distracting apps: at least three letters, prefix match. */
    fun matches(query: String): Boolean {
        val q = query.normalizedForSearch().filter { !it.isWhitespace() }
        if (q.length < AppSearch.MIN_DISTRACTING_QUERY) return false
        return KEYWORDS.any { keyword -> AppSearch.score(q, keyword)?.let { it <= 2 } == true }
    }
}
