package io.github.skavos.calmlauncher.feature.gate

import kotlin.math.PI
import kotlin.math.cos

/**
 * One calm breath: 4 s in, 6 s out. A longer exhale than inhale slows the heart rate, which
 * is what the pause is for. Circle size and the "Einatmen"/"Ausatmen" label are both derived
 * from the same elapsed time, so they can never drift apart.
 */
object Breath {
    const val INHALE_MILLIS = 4_000L
    const val EXHALE_MILLIS = 6_000L
    const val CYCLE_MILLIS = INHALE_MILLIS + EXHALE_MILLIS

    const val MIN_SCALE = 0.55f
    const val MAX_SCALE = 1f

    fun isInhaling(elapsedMillis: Long): Boolean = elapsedMillis.mod(CYCLE_MILLIS) < INHALE_MILLIS

    /** Circle scale: grows evenly while inhaling, shrinks evenly while exhaling (sine easing). */
    fun scale(elapsedMillis: Long): Float {
        val t = elapsedMillis.mod(CYCLE_MILLIS)
        val opened = if (t < INHALE_MILLIS) {
            easeInOutSine(t.toFloat() / INHALE_MILLIS)
        } else {
            1f - easeInOutSine((t - INHALE_MILLIS).toFloat() / EXHALE_MILLIS)
        }
        return MIN_SCALE + (MAX_SCALE - MIN_SCALE) * opened
    }

    private fun easeInOutSine(x: Float): Float = (-(cos(PI * x) - 1) / 2).toFloat()
}
