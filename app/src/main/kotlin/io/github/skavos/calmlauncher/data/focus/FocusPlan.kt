package io.github.skavos.calmlauncher.data.focus

import io.github.skavos.calmlauncher.data.rest.NightRest
import io.github.skavos.calmlauncher.data.rest.RestPhase
import io.github.skavos.calmlauncher.data.settings.LauncherSettings

/**
 * How long a focus session runs. Normally the chosen minutes; started in the evening
 * (wind-down) or at night with Nachtruhe on, it lasts through the night until the morning
 * half hour is over: one tap before bed holds until you are up.
 */
object FocusPlan {

    /** Length in minutes of a session started at [minuteOfDay]. */
    fun minutesFrom(minuteOfDay: Int, settings: LauncherSettings): Int {
        if (isOvernight(minuteOfDay, settings)) {
            val end = settings.wakeMinute + NightRest.MORNING_MINUTES
            return NightRest.minutesUntil(minuteOfDay, end).coerceAtLeast(1)
        }
        return settings.focusMinutes.coerceAtLeast(1)
    }

    /** True if a session started at [minuteOfDay] would run through the night. */
    fun isOvernight(minuteOfDay: Int, settings: LauncherSettings): Boolean {
        if (!settings.nightRestEnabled) return false
        val phase = NightRest.phaseAt(minuteOfDay, settings.bedtimeMinute, settings.wakeMinute)
        return phase == RestPhase.WindDown || phase == RestPhase.Night || phase == RestPhase.Morning
    }
}
