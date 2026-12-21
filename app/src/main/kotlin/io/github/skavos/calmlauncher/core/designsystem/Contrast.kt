package io.github.skavos.calmlauncher.core.designsystem

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** WCAG 2.x relative luminance and contrast ratio for opaque ARGB colours. */
object Contrast {

    fun relativeLuminance(argb: Long): Double {
        fun linear(shift: Int): Double {
            val srgb = ((argb shr shift) and 0xFF) / 255.0
            return if (srgb <= 0.04045) srgb / 12.92 else ((srgb + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linear(16) + 0.7152 * linear(8) + 0.0722 * linear(0)
    }

    /** Returns a value between 1.0 (identical) and 21.0 (black on white). */
    fun ratio(first: Long, second: Long): Double {
        val a = relativeLuminance(first)
        val b = relativeLuminance(second)
        return (max(a, b) + 0.05) / (min(a, b) + 0.05)
    }
}
