package io.github.skavos.calmlauncher.core.designsystem

/**
 * Raw ARGB colour values of the Calm design system.
 *
 * Kept free of Compose types so that contrast rules can be verified in plain JVM unit tests.
 * Every text colour must keep a WCAG contrast ratio of at least [MIN_TEXT_CONTRAST] (AAA)
 * against every background colour.
 */
object Palette {
    /** Almost black, evening/night end of the circadian range. */
    const val BACKGROUND_NIGHT: Long = 0xFF0A0B0C

    /**
     * Dark slate, daytime end of the circadian range. As light as muted text allows on the raised
     * surface above it: the former #14171A was too close to the night to be seen at all.
     */
    const val BACKGROUND_DAY: Long = 0xFF1E2429

    /** Raised surfaces (menus, the search field) at both ends; they move with the background. */
    const val RAISED_NIGHT: Long = 0xFF16191C
    const val RAISED_DAY: Long = 0xFF252B31

    /** Hairlines and outlines; decorative only, never used for text. */
    const val OUTLINE: Long = 0xFF3A4048

    /** Off-white primary text; deliberately not pure white. */
    const val ON_BACKGROUND: Long = 0xFFE8EAED

    /** Secondary text (date, screen time). Still AAA against every background. */
    const val ON_BACKGROUND_MUTED: Long = 0xFFB4B8BE

    const val MIN_TEXT_CONTRAST: Double = 7.0

    val backgrounds: List<Long> = listOf(BACKGROUND_NIGHT, BACKGROUND_DAY, RAISED_NIGHT, RAISED_DAY)
    val textColors: List<Long> = listOf(ON_BACKGROUND, ON_BACKGROUND_MUTED)
}
