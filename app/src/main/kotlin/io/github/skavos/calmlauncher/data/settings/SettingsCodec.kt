package io.github.skavos.calmlauncher.data.settings

import io.github.skavos.calmlauncher.data.apps.AppKey

/** Ordered list <-> single preference string (string sets would lose the order). */
object SettingsCodec {

    private const val SEPARATOR = "\n"

    fun encodeKeys(keys: List<AppKey>): String = keys.joinToString(SEPARATOR) { it.value }

    fun decodeKeys(encoded: String?): List<AppKey> =
        encoded.orEmpty()
            .split(SEPARATOR)
            .filter { it.isNotBlank() }
            .distinct()
            .map(::AppKey)

    private const val FIELD = "|"

    /** One line per favourite: `favourite|tool|tool`. '|' never occurs in package/class names. */
    fun encodeTools(tools: Map<AppKey, List<AppKey>>): String =
        tools.entries
            .filter { it.value.isNotEmpty() }
            .joinToString(SEPARATOR) { (favorite, list) -> (listOf(favorite) + list).joinToString(FIELD) { it.value } }

    fun decodeTools(encoded: String?): Map<AppKey, List<AppKey>> =
        encoded.orEmpty()
            .split(SEPARATOR)
            .mapNotNull { line ->
                val parts = line.split(FIELD).filter { it.isNotBlank() }
                if (parts.size < 2) null else AppKey(parts.first()) to parts.drop(1).distinct().map(::AppKey)
            }
            .toMap()
}
