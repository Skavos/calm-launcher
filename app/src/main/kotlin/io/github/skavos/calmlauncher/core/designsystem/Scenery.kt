package io.github.skavos.calmlauncher.core.designsystem

import androidx.compose.runtime.Immutable
import java.time.LocalTime
import kotlin.math.roundToInt

/** All colours of one moment of the day. */
@Immutable
data class Scenery(
    /** Above the horizon: time, date, what is coming. Nothing to tap. */
    val sky: Long,
    /** The same sky where it meets the horizon: there it is brightest, as outdoors. */
    val skyLow: Long,
    /** Below the horizon: apps, lists, settings. */
    val sea: Long,
    /** The sea far below the horizon, where less light arrives. */
    val seaLow: Long,
    /** The field at the very bottom, and surfaces that lie in the sea. */
    val deep: Long,
    val sun: Long,
    /** Centre of the sun on the home screen: 1 = noon, 0 = on the horizon, below 0 = setting. */
    val sunHeight: Float,
    /** The sky of the breathing pause, breathed out and breathed in. */
    val exhaled: Long,
    val inhaled: Long,
    val onSky: Long,
    val onSea: Long,
    val onSeaMuted: Long,
    /** The one line for now, the cursor, switches that are on. */
    val accent: Long,
    /** The band "Zurück zum Alltag", with [Palette.INK] on it. */
    val exit: Long,
) {
    /** Dark symbols in the status bar. */
    val isSkyLight: Boolean get() = Contrast.relativeLuminance(sky) > 0.3
}

/** When the phone's day begins and ends: the person's own sleep times. */
@Immutable
data class DayBounds(val wakeMinute: Int = 7 * 60, val bedtimeMinute: Int = 23 * 60)

/**
 * Which [Scenery] belongs to which minute. Fully predictable, no randomness, no weather: the
 * home screen never offers a novelty. Light from getting up until [SUNSET], dark after it, darkest
 * from half an hour before "Licht aus" on.
 *
 * Colours glide within the light and within the dark half. Between the halves they change from
 * one minute to the next: on a sky in the middle neither dark nor light text could be read.
 */
object DayLight {

    private const val DAY = 24 * 60
    private const val SUNSET = 19 * 60
    private const val MORNING_LENGTH = 2 * 60
    private const val WIND_DOWN = 30
    private const val GLIDE = 60

    fun at(time: LocalTime, bounds: DayBounds = DayBounds(), alwaysDark: Boolean = false): Scenery =
        at(time.hour * 60 + time.minute, bounds, alwaysDark)

    fun at(minuteOfDay: Int, bounds: DayBounds = DayBounds(), alwaysDark: Boolean = false): Scenery {
        val minute = minuteOfDay.mod(DAY)
        val nightStart = (bounds.bedtimeMinute - WIND_DOWN).mod(DAY)
        val nightLength = (bounds.wakeMinute - nightStart).mod(DAY)
        val intoNight = (minute - nightStart).mod(DAY)
        if (intoNight < nightLength) {
            // The last light goes within the first hour of the night.
            return lerp(Palette.Evening, Palette.Night, intoNight / GLIDE.toFloat()).copy(sunHeight = sinking(minute))
        }
        val sinceWaking = (minute - bounds.wakeMinute).mod(DAY)
        // Up before dawn or after sunset (late shifts): the evening holds until it is day.
        val isLight = minute < SUNSET && minute >= minOf(bounds.wakeMinute, SUNSET)
        if (!isLight) return Palette.Evening.copy(sunHeight = sinking(minute))
        val height = heightOfDay(minute, bounds.wakeMinute)
        if (alwaysDark) {
            return Palette.Evening.copy(
                skyLow = lerp(Palette.Evening.skyLow, Palette.PALE_LOW, height),
                sun = lerp(Palette.Evening.sun, Palette.PALE_SUN, height),
                sunHeight = height,
            )
        }
        val light = lerp(Palette.Morning, Palette.Day, (sinceWaking - (MORNING_LENGTH - GLIDE)) / GLIDE.toFloat())
        return light.copy(sun = lerp(Palette.Morning.sun, Palette.Day.sun, height * 1.4f), sunHeight = height)
    }

    /** The sun climbs from getting up until 13:00 and sinks until [SUNSET]: how much day is left. */
    private fun heightOfDay(minute: Int, wake: Int): Float {
        val noon = maxOf(13 * 60, wake + 1)
        val part = if (minute <= noon) (minute - wake) / (noon - wake).toFloat() else (SUNSET - minute) / (SUNSET - noon).toFloat()
        val soft = part.coerceIn(0f, 1f).let { it * (2 - it) }
        return mix(Palette.Morning.sunHeight, Palette.Day.sunHeight, soft)
    }

    /** After [SUNSET] it goes down slowly behind the horizon and stays there until the morning. */
    private fun sinking(minute: Int): Float =
        mix(Palette.Evening.sunHeight, Palette.Night.sunHeight, (minute - SUNSET).mod(DAY) / (4 * 60f))

    fun lerp(from: Scenery, to: Scenery, fraction: Float): Scenery {
        val f = fraction.coerceIn(0f, 1f)
        if (f == 0f) return from
        if (f == 1f) return to
        return Scenery(
            sky = lerp(from.sky, to.sky, f),
            skyLow = lerp(from.skyLow, to.skyLow, f),
            sea = lerp(from.sea, to.sea, f),
            seaLow = lerp(from.seaLow, to.seaLow, f),
            deep = lerp(from.deep, to.deep, f),
            sun = lerp(from.sun, to.sun, f),
            sunHeight = mix(from.sunHeight, to.sunHeight, f),
            exhaled = lerp(from.exhaled, to.exhaled, f),
            inhaled = lerp(from.inhaled, to.inhaled, f),
            onSky = lerp(from.onSky, to.onSky, f),
            onSea = lerp(from.onSea, to.onSea, f),
            onSeaMuted = lerp(from.onSeaMuted, to.onSeaMuted, f),
            accent = lerp(from.accent, to.accent, f),
            exit = lerp(from.exit, to.exit, f),
        )
    }

    /** Channel-wise interpolation of two opaque ARGB colours. */
    fun lerp(from: Long, to: Long, fraction: Float): Long {
        val f = fraction.coerceIn(0f, 1f)
        fun channel(shift: Int): Long {
            val a = (from shr shift) and 0xFF
            val b = (to shr shift) and 0xFF
            return (a + (b - a) * f).roundToInt().toLong() and 0xFF
        }
        return (0xFFL shl 24) or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
    }

    private fun mix(from: Float, to: Float, fraction: Float): Float = from + (to - from) * fraction.coerceIn(0f, 1f)
}
