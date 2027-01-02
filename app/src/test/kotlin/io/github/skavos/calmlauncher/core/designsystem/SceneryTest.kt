package io.github.skavos.calmlauncher.core.designsystem

import java.time.LocalTime
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneryTest {

    private val bounds = listOf(
        DayBounds(), // 07:00 to 23:00
        DayBounds(wakeMinute = 5 * 60, bedtimeMinute = 21 * 60),
        DayBounds(wakeMinute = 10 * 60, bedtimeMinute = 2 * 60),
        DayBounds(wakeMinute = 16 * 60, bedtimeMinute = 8 * 60), // night shift
    )

    private fun everyMinute(check: (Scenery, String) -> Unit) {
        for (dark in listOf(false, true)) for (b in bounds) for (minute in 0 until 24 * 60) {
            check(DayLight.at(minute, b, dark), "minute $minute, $b, always dark $dark")
        }
    }

    @Test
    fun `the four phases look as designed`() {
        assertEquals(Palette.Day.sky, DayLight.at(LocalTime.NOON).sky)
        assertEquals(Palette.Morning.sky, DayLight.at(LocalTime.of(7, 10)).sky)
        assertEquals(Palette.Evening.sky, DayLight.at(LocalTime.of(19, 40)).sky)
        assertEquals(Palette.Night.sky, DayLight.at(LocalTime.of(23, 45)).sky)
        assertEquals(Palette.Night.sky, DayLight.at(LocalTime.of(3, 0)).sky)
    }

    @Test
    fun `the day follows the person's own sleep times`() {
        val late = DayBounds(wakeMinute = 10 * 60, bedtimeMinute = 2 * 60)
        assertFalse(DayLight.at(9 * 60 + 59, late).isSkyLight)
        assertTrue(DayLight.at(10 * 60, late).isSkyLight)
        assertEquals(Palette.Evening.sky, DayLight.at(30, late).sky) // half past midnight is still evening
    }

    @Test
    fun `text stays AAA readable at every minute of the day`() = everyMinute { s, at ->
        val pairs = mapOf(
            "sky" to (s.onSky to s.sky),
            // The light changes evenly from one to the other, so what holds at both ends holds between.
            "sky at the horizon" to (s.onSky to s.skyLow),
            "breathed out" to (s.onSky to s.exhaled),
            "breathed in" to (s.onSky to s.inhaled),
            "sea" to (s.onSea to s.sea),
            "sea, muted" to (s.onSeaMuted to s.sea),
            "sea far down" to (s.onSea to s.seaLow),
            "sea far down, muted" to (s.onSeaMuted to s.seaLow),
            "deep" to (s.onSea to s.deep),
            "deep, muted" to (s.onSeaMuted to s.deep),
            "accent" to (s.accent to s.sea),
            "accent far down" to (s.accent to s.seaLow),
            "exit" to (Palette.INK to s.exit),
        )
        for ((name, pair) in pairs) {
            val ratio = Contrast.ratio(pair.first, pair.second)
            assertTrue("$name is %.2f at $at".format(ratio), ratio >= Palette.MIN_TEXT_CONTRAST)
        }
    }

    /** Next to the sun the text stands in its glow, which is at most this strong there. */
    @Test
    fun `text stays AAA readable beside the sun`() = everyMinute { s, at ->
        for (sky in listOf(s.sky, s.skyLow)) {
            val ratio = Contrast.ratio(s.onSky, DayLight.lerp(sky, s.sun, 0.08f))
            assertTrue("%.2f at $at".format(ratio), ratio >= Palette.MIN_TEXT_CONTRAST)
        }
    }

    @Test
    fun `colours glide, except once in the morning and once in the evening`() {
        fun jump(a: Long, b: Long) = listOf(16, 8, 0).maxOf { abs(((a shr it) and 0xFF) - ((b shr it) and 0xFF)) }
        for (b in bounds.take(3)) {
            val jumps = (0 until 24 * 60).count { jump(DayLight.at(it, b).sky, DayLight.at(it + 1, b).sky) > 4 }
            assertEquals("$b", 2, jumps)
        }
    }

    @Test
    fun `the sun climbs until one o'clock, sinks until evening and is never brighter than the day`() {
        val heights = (7 * 60 until 19 * 60).map { DayLight.at(it).sunHeight }
        val top = heights.indexOf(heights.max())
        assertEquals(6 * 60, top)
        assertTrue(heights.take(top).zipWithNext().all { (a, b) -> b >= a })
        assertTrue(heights.drop(top).zipWithNext().all { (a, b) -> b <= a })
        val evening = (19 * 60 until 24 * 60).map { DayLight.at(it).sunHeight }
        assertTrue(evening.zipWithNext().all { (a, b) -> b <= a })
        assertTrue(DayLight.at(3 * 60).sunHeight < -0.3f) // below the horizon
    }

    @Test
    fun `always dark never shows a light sky`() {
        for (minute in 0 until 24 * 60) assertFalse("$minute", DayLight.at(minute, alwaysDark = true).isSkyLight)
    }

    @Test
    fun `lerp hits both ends exactly and stays opaque`() {
        assertEquals(Palette.Night, DayLight.lerp(Palette.Night, Palette.Day, 0f))
        assertEquals(Palette.Day, DayLight.lerp(Palette.Night, Palette.Day, 1f))
        assertEquals(0xFF808080, DayLight.lerp(0xFF000000, 0xFFFFFFFF, 0.5f))
    }
}
