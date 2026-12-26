package io.github.skavos.calmlauncher.feature.settings

import io.github.skavos.calmlauncher.core.AppLocale
import java.time.DayOfWeek
import java.time.format.TextStyle

/** "Sa, So", Monday first. */
fun dayNames(days: Set<DayOfWeek>): String =
    days.sorted().joinToString(", ") { it.getDisplayName(TextStyle.SHORT_STANDALONE, AppLocale).removeSuffix(".") }
