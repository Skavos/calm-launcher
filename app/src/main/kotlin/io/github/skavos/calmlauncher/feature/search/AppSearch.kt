package io.github.skavos.calmlauncher.feature.search

import io.github.skavos.calmlauncher.core.normalizedForSearch
import io.github.skavos.calmlauncher.data.apps.AppEntry

/**
 * Deterministic fuzzy app search. Ranks, best first:
 * exact label, label prefix, word prefix, initials ("db" -> "DB Navigator", "tr" -> "Trade
 * Republic", "pbp" -> "PayByPhone"), substring, then in-order subsequence. Ties keep the
 * alphabetical input order. No history, no learning: the same query always gives the same list.
 * Distracting apps only appear when deliberately typed (see [MIN_DISTRACTING_QUERY]).
 */
object AppSearch {

    /** Distracting apps need a deliberate query: at least this many letters ... */
    const val MIN_DISTRACTING_QUERY = 3

    /** ... and at least a word-prefix match, never initials, substrings or subsequences. */
    private const val MAX_DISTRACTING_SCORE = 2

    fun search(
        query: String,
        apps: List<AppEntry>,
        isDistracting: (AppEntry) -> Boolean = { false },
    ): List<AppEntry> {
        val q = query.normalizedForSearch().filter { !it.isWhitespace() }
        if (q.isEmpty()) return emptyList()
        return apps
            .mapIndexedNotNull { index, app ->
                score(q, app.label)
                    ?.takeIf { !isDistracting(app) || (q.length >= MIN_DISTRACTING_QUERY && it <= MAX_DISTRACTING_SCORE) }
                    ?.let { Triple(it, index, app) }
            }
            .sortedWith(compareBy({ it.first }, { it.second }))
            .map { it.third }
    }

    /** Lower is better; null = no match. [query] must already be normalised without spaces. */
    fun score(query: String, label: String): Int? {
        val normalized = label.normalizedForSearch()
        val compact = normalized.filter { !it.isWhitespace() }
        return when {
            compact == query -> 0
            compact.startsWith(query) -> 1
            words(label).any { it.startsWith(query) } -> 2
            initials(label).startsWith(query) && query.length >= 2 -> 3
            compact.contains(query) -> 4
            query.length >= 3 && isSubsequence(query, compact) -> 5
            else -> null
        }
    }

    /** Words split at spaces, punctuation and camelCase boundaries, normalised. */
    fun words(label: String): List<String> =
        label
            .replace(Regex("(?<=\\p{Ll})(?=\\p{Lu})"), " ")
            .split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.isNotEmpty() }
            .map { it.normalizedForSearch() }

    fun initials(label: String): String = words(label).joinToString("") { it.take(1) }

    private fun isSubsequence(needle: String, haystack: String): Boolean {
        var i = 0
        for (c in haystack) {
            if (i < needle.length && needle[i] == c) i++
        }
        return i == needle.length
    }
}
