package io.github.skavos.calmlauncher.data.rest

import androidx.compose.runtime.Immutable

/** Where the day stands relative to the person's sleep times. */
enum class RestPhase {
    /** Normal day. */
    None,

    /** The last [NightRest.WIND_DOWN_MINUTES] before bedtime: one quiet line on the home screen. */
    WindDown,

    /** Bedtime until wake-up: every app except the allowed ones opens only after the pause. */
    Night,

    /** The first [NightRest.MORNING_MINUTES] after wake-up: "Erst aufstehen". */
    Morning,
}

/** The quiet line on the home screen; [minutes] for wind-down, [time] for night and morning. */
@Immutable
data class RestLine(val phase: RestPhase, val minutes: Int = 0, val time: String = "")

/**
 * Night rest ("Nachtruhe"): plain functions over minutes of the day (0..1439), so they work
 * across midnight and are testable on the JVM. Bedtime equal to wake-up means "off".
 */
object NightRest {
    const val WIND_DOWN_MINUTES = 30
    const val MORNING_MINUTES = 30
    private const val DAY = 24 * 60

    fun phaseAt(minuteOfDay: Int, bedtime: Int, wake: Int): RestPhase {
        if (bedtime == wake) return RestPhase.None
        val m = minuteOfDay.mod(DAY)
        return when {
            inRange(m, bedtime, wake) -> RestPhase.Night
            inRange(m, wake, wake + MORNING_MINUTES) -> RestPhase.Morning
            inRange(m, bedtime - WIND_DOWN_MINUTES, bedtime) -> RestPhase.WindDown
            else -> RestPhase.None
        }
    }

    /** The home-screen line for [minuteOfDay], or null on a normal day or with Nachtruhe off. */
    fun lineAt(minuteOfDay: Int, enabled: Boolean, bedtime: Int, wake: Int): RestLine? {
        if (!enabled) return null
        return when (val phase = phaseAt(minuteOfDay, bedtime, wake)) {
            RestPhase.None -> null
            RestPhase.WindDown -> RestLine(phase, minutes = minutesUntil(minuteOfDay, bedtime))
            RestPhase.Night -> RestLine(phase, time = format(wake))
            RestPhase.Morning -> RestLine(phase, time = format(wake + MORNING_MINUTES))
        }
    }

    /** Minutes from [minuteOfDay] until [target], always 0..1439 (wraps over midnight). */
    fun minutesUntil(minuteOfDay: Int, target: Int): Int = (target - minuteOfDay).mod(DAY)

    /** "07:00", "23:30": the same form as the clock above it. */
    fun format(minuteOfDay: Int): String {
        val m = minuteOfDay.mod(DAY)
        return "%02d:%02d".format(m / 60, m % 60)
    }

    /** Half-open range [from, to) on the 24 h circle. */
    private fun inRange(m: Int, from: Int, to: Int): Boolean {
        val start = from.mod(DAY)
        val length = (to - from).mod(DAY)
        return (m - start).mod(DAY) < length
    }
}
