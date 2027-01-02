package io.github.skavos.calmlauncher.core.motion

/** Linear blend without limits: a spring may overshoot and the picture should follow. */
fun mix(from: Float, to: Float, fraction: Float): Float = from + (to - from) * fraction

/** Where [x] lies between [from] and [to], cut to 0..1. */
fun progress(x: Float, from: Float, to: Float): Float = ((x - from) / (to - from)).coerceIn(0f, 1f)

/**
 * By how much something [wanted] wide has to shrink for the [room] there is: never below
 * [smallest], and never larger than it was. [smallest] may lie above 1, when type is already set
 * smaller than the limit; then nothing shrinks.
 */
fun shrinkToFit(room: Float, wanted: Float, smallest: Float): Float {
    val factor = if (wanted > room && wanted > 0f) room / wanted else 1f
    return factor.coerceIn(minOf(smallest, 1f), 1f)
}
