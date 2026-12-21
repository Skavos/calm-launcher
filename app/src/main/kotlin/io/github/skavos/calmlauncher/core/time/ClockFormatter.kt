package io.github.skavos.calmlauncher.core.time

import io.github.skavos.calmlauncher.core.AppLocale
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class ClockFormatter(locale: Locale = AppLocale) {

    private val time24 = DateTimeFormatter.ofPattern("HH:mm", locale)
    private val time12 = DateTimeFormatter.ofPattern("h:mm", locale)
    private val date = DateTimeFormatter.ofPattern("EEEE, d. MMMM", locale)

    fun time(time: LocalTime, is24Hour: Boolean): String =
        (if (is24Hour) time24 else time12).format(time)

    fun date(date: LocalDate): String = this.date.format(date)
}
