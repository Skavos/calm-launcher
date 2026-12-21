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

    /** One line per renamed app: `key|name`. Keys never contain '|'; the name may. */
    fun encodeLabels(labels: Map<AppKey, String>): String =
        labels.entries
            .mapNotNull { (key, label) -> cleanLabel(label)?.let { "${key.value}$FIELD$it" } }
            .sorted()
            .joinToString(SEPARATOR)

    fun decodeLabels(encoded: String?): Map<AppKey, String> =
        encoded.orEmpty()
            .split(SEPARATOR)
            .mapNotNull { line ->
                val key = line.substringBefore(FIELD, "")
                val label = cleanLabel(line.substringAfter(FIELD, ""))
                if (key.isBlank() || label == null) null else AppKey(key) to label
            }
            .toMap()

    /** Single line, trimmed, at most [MAX_LABEL] characters; null if nothing is left. */
    fun cleanLabel(label: String): String? =
        label.replace(WHITESPACE, " ").trim().take(MAX_LABEL).trim().takeIf(String::isNotEmpty)

    const val MAX_LABEL = 40
    private val WHITESPACE = Regex("\\s+")
}
