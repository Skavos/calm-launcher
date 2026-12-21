package io.github.skavos.calmlauncher.core.designsystem

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastTest {

    @Test
    fun `black on white is the maximum ratio of 21`() {
        assertEquals(21.0, Contrast.ratio(0xFF000000, 0xFFFFFFFF), 0.01)
    }

    @Test
    fun `identical colours have ratio 1`() {
        assertEquals(1.0, Contrast.ratio(Palette.ON_BACKGROUND, Palette.ON_BACKGROUND), 0.0001)
    }

    @Test
    fun `ratio is symmetric`() {
        assertEquals(
            Contrast.ratio(Palette.ON_BACKGROUND, Palette.BACKGROUND_DAY),
            Contrast.ratio(Palette.BACKGROUND_DAY, Palette.ON_BACKGROUND),
            0.0001,
        )
    }

    @Test
    fun `every text colour meets WCAG AAA on every background`() {
        for (text in Palette.textColors) {
            for (background in Palette.backgrounds) {
                val ratio = Contrast.ratio(text, background)
                assertTrue(
                    "Contrast %08X on %08X is %.2f, needs >= %.1f"
                        .format(text, background, ratio, Palette.MIN_TEXT_CONTRAST),
                    ratio >= Palette.MIN_TEXT_CONTRAST,
                )
            }
        }
    }
}
