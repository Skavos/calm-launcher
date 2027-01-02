package io.github.skavos.calmlauncher.feature.gate

import kotlin.math.PI
import kotlin.math.cos

/**
 * The breathing guide: six breaths a minute (4.5 s in, 5.5 s out), the pace studied for
 * slow breathing, with the exhale longer than the inhale. The picture, the word and "Trotzdem
 * öffnen" all follow the same clock ([Pause.elapsedMillis]): nothing opens before the exhale ends.
 */
object Breath {

    /** The screen settles and the eye arrives before the first inhale begins. */
    const val ARRIVE_MILLIS = 600L
    const val INHALE_MILLIS = 4_500L
    const val EXHALE_MILLIS = 5_500L
    const val CYCLE_MILLIS = INHALE_MILLIS + EXHALE_MILLIS

    /** End of the first full breath: when "Trotzdem öffnen" appears. */
    const val FIRST_BREATH_MILLIS = ARRIVE_MILLIS + CYCLE_MILLIS

    fun isInhaling(elapsedMillis: Long): Boolean {
        if (elapsedMillis < ARRIVE_MILLIS) return true
        return (elapsedMillis - ARRIVE_MILLIS).mod(CYCLE_MILLIS) < INHALE_MILLIS
    }

    /** 0 = breathed out, 1 = breathed in; rises and falls at a nearly even speed. */
    fun level(elapsedMillis: Long): Float {
        if (elapsedMillis < ARRIVE_MILLIS) return 0f
        val t = (elapsedMillis - ARRIVE_MILLIS).mod(CYCLE_MILLIS)
        return if (t < INHALE_MILLIS) {
            ease(t.toFloat() / INHALE_MILLIS)
        } else {
            1f - ease((t - INHALE_MILLIS).toFloat() / EXHALE_MILLIS)
        }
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
