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
}
