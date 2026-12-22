package io.github.skavos.calmlauncher.core.format

/** Compact German durations: "unter 1 Min.", "12 Min.", "1 Std. 5 Min.", "2 Std.". */
object DurationFormat {

    fun format(millis: Long): String {
        val totalMinutes = millis.coerceAtLeast(0) / 60_000
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            totalMinutes < 1 -> "unter 1 Min."
            hours == 0L -> "$minutes Min."
            minutes == 0L -> "$hours Std."
            else -> "$hours Std. $minutes Min."
        }
    }
}
