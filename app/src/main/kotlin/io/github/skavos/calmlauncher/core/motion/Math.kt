package io.github.skavos.calmlauncher.core.motion

/** Linear blend without limits: a spring may overshoot and the picture should follow. */
fun mix(from: Float, to: Float, fraction: Float): Float = from + (to - from) * fraction

/** Where [x] lies between [from] and [to], cut to 0..1. */
fun progress(x: Float, from: Float, to: Float): Float = ((x - from) / (to - from)).coerceIn(0f, 1f)
