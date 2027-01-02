package io.github.skavos.calmlauncher.core.motion

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.flow.first

/**
 * A value that follows the finger exactly while it is held and swings to its target once let go.
 * It can be redirected at any moment and keeps place and speed, so a movement may be caught,
 * turned round or repeated without a jump. Solved exactly, not in small steps: a dropped frame
 * changes nothing about where it ends up.
 *
 * [response] is the time in seconds it roughly needs, [damping] 1 = no overshoot, [rest] the
 * distance that can no longer be seen.
 */
@Stable
class Spring(
    initial: Float = 0f,
    private val response: Float,
    private val damping: Float = 1f,
    private val rest: Float = 0.0005f, // less than half a pixel on the longest way (280 dp)
) {

    var value by mutableFloatStateOf(initial)
        private set

    /** True while it still has to be drawn anew; also what starts [runSprings]. */
    var isMoving by mutableStateOf(false)
        private set

    var target = initial
        private set
    var velocity = 0f
        private set
    var isHeld = false
        private set

    /** Under the finger: exactly [x], no swing. */
    fun hold(x: Float) {
        isHeld = true
        velocity = 0f
        value = x
        isMoving = false
    }

    /** Lets go towards [target], with the finger's speed if there was one (units per second). */
    fun to(target: Float, velocity: Float = this.velocity) {
        isHeld = false
        this.target = target
        this.velocity = velocity
        isMoving = !isAtRest()
        if (!isMoving) settle()
    }

    fun snap(x: Float) {
        isHeld = false
        target = x
        settle()
    }

    fun step(seconds: Float) {
        if (isHeld || !isMoving) return
        val w = 2 * PI.toFloat() / response
        val d = value - target
        if (damping >= 1f) {
            val e = exp(-w * seconds)
            val c = velocity + w * d
            value = target + (d + c * seconds) * e
            velocity = (c - w * (d + c * seconds)) * e
        } else {
            val wd = w * sqrt(1 - damping * damping)
            val e = exp(-damping * w * seconds)
            val b = (velocity + damping * w * d) / wd
            val s = sin(wd * seconds)
            val k = cos(wd * seconds)
            value = target + e * (d * k + b * s)
            velocity = e * (velocity * k - (damping * w * b + wd * d) * s)
        }
        if (isAtRest()) settle()
    }

    private fun isAtRest() = abs(value - target) < rest && abs(velocity) < rest * REST_RATE

    private fun settle() {
        value = target
        velocity = 0f
        isMoving = false
    }

    private companion object {
        /** Slower than this many [rest]s a second, it would take several frames to move by one. */
        const val REST_RATE = 20f
    }
}

/** Moves [springs] with the display's own frames and sleeps while all of them rest. */
suspend fun runSprings(springs: List<Spring>) {
    while (true) {
        snapshotFlow { springs.any { it.isMoving } }.first { it }
        var last = 0L
        while (springs.any { it.isMoving }) {
            withFrameNanos { now ->
                // The first frame already moves: waiting for a second one would feel like a hitch.
                val seconds = if (last == 0L) FIRST_FRAME_SECONDS else (now - last) / 1e9f
                last = now
                springs.forEach { it.step(seconds.coerceIn(0f, LONGEST_FRAME_SECONDS)) }
            }
        }
    }
}

/** The tug at an edge: follows at first, then less and less, never more than [limit]. */
fun rubberBand(distance: Float, limit: Float, softness: Float): Float {
    val far = abs(distance) / softness
    val eased = limit * (1 - 1 / (far + 1))
    return if (distance < 0) -eased else eased
}

private const val FIRST_FRAME_SECONDS = 1 / 120f
private const val LONGEST_FRAME_SECONDS = 0.05f
