package io.github.skavos.calmlauncher.data.apps

import io.github.skavos.calmlauncher.core.AppLocale
import java.text.Collator
import java.util.Locale

object AppSorting {

    /** Stable alphabetical order, case-insensitive, umlauts sorted with their base letter. */
    fun byLabel(apps: List<AppEntry>, locale: Locale = AppLocale): List<AppEntry> {
        val collator = Collator.getInstance(locale).apply { strength = Collator.SECONDARY }
        return apps.sortedWith { a, b ->
            collator.compare(a.label, b.label).takeIf { it != 0 } ?: a.key.value.compareTo(b.key.value)
        }
    }
}
