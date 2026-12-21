package io.github.skavos.calmlauncher.core.designsystem

/**
 * Raw ARGB colour values of the Calm design system.
 *
 * Kept free of Compose types so that contrast rules can be verified in plain JVM unit tests.
 * Every text colour must keep a WCAG contrast ratio of at least [MIN_TEXT_CONTRAST] (AAA)
 * against every background colour.
 */
object Palette {
    /** Matte AMOLED dark, evening/night end of the circadian range. */
    const val BACKGROUND_NIGHT: Long = 0xFF0E1012

    /** Dark slate, daytime end of the circadian range. */
    const val BACKGROUND_DAY: Long = 0xFF14171A

    /** Off-white primary text; deliberately not pure white. */
    const val ON_BACKGROUND: Long = 0xFFE8EAED

    /** Secondary text (date, screen time). Still AAA against both backgrounds. */
    const val ON_BACKGROUND_MUTED: Long = 0xFFB4B8BE

    const val MIN_TEXT_CONTRAST: Double = 7.0

    val backgrounds: List<Long> = listOf(BACKGROUND_NIGHT, BACKGROUND_DAY)
    val textColors: List<Long> = listOf(ON_BACKGROUND, ON_BACKGROUND_MUTED)
}
