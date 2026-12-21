package io.github.skavos.calmlauncher.feature.search

import io.github.skavos.calmlauncher.core.normalizedForSearch

/** Index letters for the A–Z bar. Umlauts join their base letter, everything else is '#'. */
object AlphabetIndex {

    const val OTHER = '#'

    fun letterOf(label: String): Char {
        val first = label.trim().normalizedForSearch().firstOrNull() ?: return OTHER
        return if (first in 'a'..'z') first.uppercaseChar() else OTHER
    }

    /** Letter -> index of its first entry in [labels] (which must already be sorted). */
    fun firstPositions(labels: List<String>): Map<Char, Int> {
        val positions = LinkedHashMap<Char, Int>()
        labels.forEachIndexed { index, label -> positions.putIfAbsent(letterOf(label), index) }
        return positions
    }
}
