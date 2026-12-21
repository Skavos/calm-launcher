package io.github.skavos.calmlauncher.feature.gate

import kotlin.math.PI
import kotlin.math.cos

/**
 * One calm breath: a short moment to arrive, then 4.5 s in and 5.5 s out (6 breaths a
 * minute, the slow pace breathing guides use; the longer exhale calms). The pause before
 * "Trotzdem öffnen" is exactly this first breath, so the breath itself is the timer: no
 * countdown to stare at. Circle and label share one clock and can never drift apart.
 */
object Breath {
    /** The circle rests small for a moment so the screen can be read before it moves. */
    const val ARRIVE_MILLIS = 600L
    const val INHALE_MILLIS = 4_500L
    const val EXHALE_MILLIS = 5_500L
    const val CYCLE_MILLIS = INHALE_MILLIS + EXHALE_MILLIS

    /** End of the first full breath: when "Trotzdem öffnen" appears. */
    const val FIRST_BREATH_MILLIS = ARRIVE_MILLIS + CYCLE_MILLIS

    /** A smaller swing than before: calmer to watch, slower at the same pace. */
    const val MIN_SCALE = 0.6f
    const val MAX_SCALE = 1f

    fun isInhaling(elapsedMillis: Long): Boolean {
        if (elapsedMillis < ARRIVE_MILLIS) return true
        return (elapsedMillis - ARRIVE_MILLIS).mod(CYCLE_MILLIS) < INHALE_MILLIS
    }

    /** Circle scale: grows while inhaling, shrinks while exhaling, nearly even speed. */
    fun scale(elapsedMillis: Long): Float {
        if (elapsedMillis < ARRIVE_MILLIS) return MIN_SCALE
        val t = (elapsedMillis - ARRIVE_MILLIS).mod(CYCLE_MILLIS)
        val opened = if (t < INHALE_MILLIS) {
            ease(t.toFloat() / INHALE_MILLIS)
        } else {
            1f - ease((t - INHALE_MILLIS).toFloat() / EXHALE_MILLIS)
        }
        return MIN_SCALE + (MAX_SCALE - MIN_SCALE) * opened
    }

    /**
     * Mostly linear with soft ends. Pure sine easing rushed through the middle of each phase,
     * which read as "too fast"; this keeps the peak speed only about 20 % above the average.
     */
    private fun ease(x: Float): Float {
        val sine = (-(cos(PI * x) - 1) / 2).toFloat()
        return LINEAR_SHARE * x + (1 - LINEAR_SHARE) * sine
    }

    private const val LINEAR_SHARE = 0.65f
}
