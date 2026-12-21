package io.github.skavos.calmlauncher.data.usage

import java.time.LocalDate

/** Foreground time per package for one calendar day. */
data class UsageSnapshot(
    val day: LocalDate,
    val perPackage: Map<String, Long>,
) {
    val totalMillis: Long get() = perPackage.values.sum()

    fun millisFor(packageName: String): Long = perPackage[packageName] ?: 0L

    companion object {
        /**
         * Android returns no events while the device is locked. An empty [fresh] result for the
         * same day therefore never replaces a known value with "0 min".
         */
        fun merge(previous: UsageSnapshot?, fresh: UsageSnapshot): UsageSnapshot =
            if (fresh.perPackage.isEmpty() && previous != null && previous.day == fresh.day) previous else fresh
    }
}
