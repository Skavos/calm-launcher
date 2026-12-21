package io.github.skavos.calmlauncher.core.gesture

import kotlin.math.abs
import kotlin.math.max

object SwipeClassifier {

    /** One axis must clearly dominate; diagonal drags are ignored instead of guessed. */
    private const val DOMINANCE = 1.5f

    /**
     * Classifies a finished drag by its total travel ([dx], [dy] in px, screen coordinates:
     * positive y points down). Returns null if the drag is too short or too diagonal.
     */
    fun classify(dx: Float, dy: Float, minDistancePx: Float): SwipeDirection? {
        val ax = abs(dx)
        val ay = abs(dy)
        return when {
            max(ax, ay) < minDistancePx -> null
            ax > ay * DOMINANCE -> if (dx > 0) SwipeDirection.Right else SwipeDirection.Left
            ay > ax * DOMINANCE -> if (dy > 0) SwipeDirection.Down else SwipeDirection.Up
            else -> null
        }
    }
}
