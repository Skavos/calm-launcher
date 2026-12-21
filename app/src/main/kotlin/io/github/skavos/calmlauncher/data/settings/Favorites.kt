package io.github.skavos.calmlauncher.data.settings

import io.github.skavos.calmlauncher.data.apps.AppEntry
import io.github.skavos.calmlauncher.data.apps.AppKey

/** Pure list operations on the user's favourites. The order only changes on explicit edits. */
object Favorites {

    const val MAX = 7

    /** Installed favourites in stored order; uninstalled ones are skipped, the rest keep their order. */
    fun resolve(keys: List<AppKey>, apps: List<AppEntry>): List<AppEntry> {
        val byKey = apps.associateBy { it.key }
        return keys.mapNotNull { byKey[it] }
    }

    /** Removes [key] if present, otherwise appends it unless [MAX] is reached. */
    fun toggle(keys: List<AppKey>, key: AppKey): List<AppKey> = when {
        key in keys -> keys - key
        keys.size >= MAX -> keys
        else -> keys + key
    }

    /** Moves [key] by [offset] positions, clamped to the list bounds. */
    fun move(keys: List<AppKey>, key: AppKey, offset: Int): List<AppKey> {
        val from = keys.indexOf(key)
        if (from < 0) return keys
        val to = (from + offset).coerceIn(0, keys.lastIndex)
        if (to == from) return keys
        return keys.toMutableList().apply {
            removeAt(from)
            add(to, key)
        }
    }
}
