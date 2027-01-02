package io.github.skavos.calmlauncher.core.designsystem

import org.junit.Assert.assertEquals
import org.junit.Test

class ContrastTest {

    @Test
    fun `black on white is the maximum ratio of 21`() {
        assertEquals(21.0, Contrast.ratio(0xFF000000, 0xFFFFFFFF), 0.01)
    }

    @Test
    fun `identical colours have ratio 1`() {
        assertEquals(1.0, Contrast.ratio(Palette.INK, Palette.INK), 0.0001)
    }

    @Test
    fun `ratio is symmetric`() {
        assertEquals(Contrast.ratio(Palette.INK, Palette.Day.sky), Contrast.ratio(Palette.Day.sky, Palette.INK), 0.0001)
    }
}
