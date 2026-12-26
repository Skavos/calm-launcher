package io.github.skavos.calmlauncher.core.designsystem

import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CircadianBackgroundTest {

    private fun colorAt(time: LocalTime) = CircadianBackground.colorAt(CircadianBackground.daylightFraction(time))

    @Test
    fun `night and day use the palette extremes`() {
        assertEquals(Palette.BACKGROUND_NIGHT, colorAt(LocalTime.MIDNIGHT))
        assertEquals(Palette.BACKGROUND_NIGHT, colorAt(LocalTime.of(5, 59)))
        assertEquals(Palette.BACKGROUND_DAY, colorAt(LocalTime.NOON))
        assertEquals(Palette.BACKGROUND_NIGHT, colorAt(LocalTime.of(22, 0)))
    }

    @Test
    fun `transitions are linear and symmetric`() {
        assertEquals(0.5f, CircadianBackground.daylightFraction(LocalTime.of(7, 0)), 0.0001f)
        assertEquals(0.5f, CircadianBackground.daylightFraction(LocalTime.of(19, 0)), 0.0001f)
        assertEquals(1f, CircadianBackground.daylightFraction(LocalTime.of(8, 0)), 0.0001f)
        assertEquals(0f, CircadianBackground.daylightFraction(LocalTime.of(20, 0)), 0.0001f)
    }

    @Test
    fun `lerp hits both ends exactly and stays opaque`() {
        assertEquals(Palette.BACKGROUND_NIGHT, CircadianBackground.lerp(Palette.BACKGROUND_NIGHT, Palette.BACKGROUND_DAY, 0f))
        assertEquals(Palette.BACKGROUND_DAY, CircadianBackground.lerp(Palette.BACKGROUND_NIGHT, Palette.BACKGROUND_DAY, 1f))
        assertEquals(0xFF808080, CircadianBackground.lerp(0xFF000000, 0xFFFFFFFF, 0.5f))
    }

    @Test
    fun `text stays AAA readable at every minute of the day`() {
        for (minute in 0 until 24 * 60) {
            val daylight = CircadianBackground.daylightFraction(LocalTime.of(minute / 60, minute % 60))
            for (background in listOf(CircadianBackground.colorAt(daylight), CircadianBackground.raisedAt(daylight))) {
                for (text in Palette.textColors) {
                    assertTrue("minute $minute", Contrast.ratio(text, background) >= Palette.MIN_TEXT_CONTRAST)
                }
            }
        }
    }

    /** The former pair (#0E1012, #14171A) had 1.07 and could not be told apart. */
    @Test
    fun `day and night can be told apart`() {
        assertTrue(Contrast.ratio(Palette.BACKGROUND_DAY, Palette.BACKGROUND_NIGHT) >= 1.2)
    }
}
