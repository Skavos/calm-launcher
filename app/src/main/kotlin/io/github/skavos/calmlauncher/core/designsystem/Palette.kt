package io.github.skavos.calmlauncher.core.designsystem

/**
 * Raw ARGB colours of the design "Horizont": a sky that says what time it is, a sea that holds
 * everything one can tap, and the sun between them.
 *
 * Kept free of Compose types so that contrast rules can be verified in plain JVM unit tests.
 * Every text colour must keep a WCAG contrast ratio of at least [MIN_TEXT_CONTRAST] (AAA)
 * against what it stands on, at every minute of the day (SceneryTest).
 */
object Palette {
    const val MIN_TEXT_CONTRAST: Double = 7.0

    /** Dark text, on light sky and on light bands. */
    const val INK: Long = 0xFF0B2028

    val Morning = Scenery(
        sky = 0xFFC6D5D9, skyLow = 0xFFF4E2D0, sea = 0xFF1F4650, seaLow = 0xFF15343D, deep = 0xFF102A32, sun = 0xFFF7AE66, sunHeight = 0.08f,
        exhaled = 0xFFB3C3C4, inhaled = 0xFFE9EAE0, onSky = INK,
        onSea = 0xFFF2F5F3, onSeaMuted = 0xFFDCE8EB, accent = 0xFFF8D0AC, exit = 0xFFDCE9EB,
    )
    val Day = Scenery(
        sky = 0xFFB9D3DF, skyLow = 0xFFE6EEE8, sea = 0xFF174A59, seaLow = 0xFF0F3644, deep = 0xFF0B2B37, sun = 0xFFFFE7A0, sunHeight = 1f,
        exhaled = 0xFFAAC3CB, inhaled = 0xFFE4ECE6, onSky = INK,
        onSea = 0xFFF2F5F3, onSeaMuted = 0xFFDCE8EB, accent = 0xFFFFE7A0, exit = 0xFFDCE9EB,
    )
    val Evening = Scenery(
        sky = 0xFF1C2A37, skyLow = 0xFF4C4440, sea = 0xFF111E27, seaLow = 0xFF0A1218, deep = 0xFF060C10, sun = 0xFFE58B4C, sunHeight = 0.12f,
        exhaled = 0xFF1B2831, inhaled = 0xFF3F4A54, onSky = 0xFFFBEFE4,
        onSea = 0xFFF2F5F3, onSeaMuted = 0xFFC9D3D8, accent = 0xFFF6C59C, exit = 0xFFE8C7A4,
    )
    val Night = Scenery(
        sky = 0xFF090E12, skyLow = 0xFF151C21, sea = 0xFF060B0E, seaLow = 0xFF030506, deep = 0xFF010202, sun = 0xFF8A5A35, sunHeight = -0.45f,
        exhaled = 0xFF0C1216, inhaled = 0xFF20272A, onSky = 0xFFB9C1C3,
        onSea = 0xFFB9C1C3, onSeaMuted = 0xFFA3ACAF, accent = 0xFFC29468, exit = 0xFFB9AD97,
    )

    /** The high sun of "Immer dunkel": pale, so that it does not glare in a dark sky. */
    const val PALE_SUN: Long = 0xFFD9CFB4

    /** The horizon under that sun. */
    const val PALE_LOW: Long = 0xFF333F49
}
