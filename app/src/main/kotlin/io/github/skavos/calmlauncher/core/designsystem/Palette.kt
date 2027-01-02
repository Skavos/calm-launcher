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
        sky = 0xFFD5DEDC, sea = 0xFF1F4650, deep = 0xFF183A43, sun = 0xFFF7AE66, sunHeight = 0.08f,
        exhaled = 0xFFB3C3C4, inhaled = 0xFFE9EAE0, onSky = INK,
        onSea = 0xFFF2F5F3, onSeaMuted = 0xFFDCE8EB, accent = 0xFFF8D0AC, exit = 0xFFDCE9EB,
    )
    val Day = Scenery(
        sky = 0xFFC9DCE1, sea = 0xFF174A59, deep = 0xFF123B48, sun = 0xFFFFE7A0, sunHeight = 1f,
        exhaled = 0xFFAAC3CB, inhaled = 0xFFE4ECE6, onSky = INK,
        onSea = 0xFFF2F5F3, onSeaMuted = 0xFFDCE8EB, accent = 0xFFFFE7A0, exit = 0xFFDCE9EB,
    )
    val Evening = Scenery(
        sky = 0xFF263642, sea = 0xFF0F1A22, deep = 0xFF0A1319, sun = 0xFFE58B4C, sunHeight = 0.12f,
        exhaled = 0xFF1B2831, inhaled = 0xFF3F4A54, onSky = 0xFFFBEFE4,
        onSea = 0xFFF2F5F3, onSeaMuted = 0xFFC9D3D8, accent = 0xFFF6C59C, exit = 0xFFE8C7A4,
    )
    val Night = Scenery(
        sky = 0xFF0C1216, sea = 0xFF05090B, deep = 0xFF020405, sun = 0xFF8A5A35, sunHeight = -0.45f,
        exhaled = 0xFF0C1216, inhaled = 0xFF20272A, onSky = 0xFFB9C1C3,
        onSea = 0xFFB9C1C3, onSeaMuted = 0xFFA3ACAF, accent = 0xFFC29468, exit = 0xFFB9AD97,
    )

    /** The high sun of "Immer dunkel": pale, so that it does not glare in a dark sky. */
    const val PALE_SUN: Long = 0xFFD9CFB4
}
