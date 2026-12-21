package io.github.skavos.calmlauncher.core

import java.text.Normalizer

private val COMBINING_MARKS = Regex("\\p{Mn}+")

/** Lower-case, diacritics removed ("Tankerkönig²" -> "tankerkonig²"), for search and indexing. */
fun String.normalizedForSearch(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD)
        .replace(COMBINING_MARKS, "")
        .lowercase(AppLocale)
