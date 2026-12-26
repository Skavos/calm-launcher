package io.github.skavos.calmlauncher.core.designsystem

import java.time.LocalTime
import kotlin.math.roundToInt

/**
 * A slow, fully predictable day/night background: dark slate during the day, almost black
 * in the evening and at night, with two-hour linear transitions. No randomness, so the
 * home screen never offers a novelty cue. It says what time of day it is; it is no sleep aid.
 */
object CircadianBackground {

    private const val DAWN_START = 6 * 60
    private const val DAWN_END = 8 * 60
    private const val DUSK_START = 18 * 60
    private const val DUSK_END = 20 * 60

    fun colorAt(daylight: Float): Long = lerp(Palette.BACKGROUND_NIGHT, Palette.BACKGROUND_DAY, daylight)

    /** Menus and the search field, always the same small step above [colorAt]. */
    fun raisedAt(daylight: Float): Long = lerp(Palette.RAISED_NIGHT, Palette.RAISED_DAY, daylight)

    /** 0 = night, 1 = day. */
    fun daylightFraction(time: LocalTime): Float {
        val minute = time.hour * 60 + time.minute
        return when {
            minute < DAWN_START -> 0f
            minute < DAWN_END -> (minute - DAWN_START) / (DAWN_END - DAWN_START).toFloat()
            minute < DUSK_START -> 1f
            minute < DUSK_END -> 1f - (minute - DUSK_START) / (DUSK_END - DUSK_START).toFloat()
            else -> 0f
        }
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
}
