package io.github.skavos.calmlauncher.feature.gate

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BreathTest {

    @Test
    fun `label and circle follow the same phases`() {
        assertTrue(Breath.isInhaling(0))
        assertTrue(Breath.isInhaling(3_999))
        assertFalse(Breath.isInhaling(4_000))
        assertFalse(Breath.isInhaling(9_999))
        assertTrue(Breath.isInhaling(10_000))

        assertEquals(Breath.MIN_SCALE, Breath.scale(0), 0.001f)
        assertEquals(Breath.MAX_SCALE, Breath.scale(4_000), 0.001f) // fully open exactly when "Ausatmen" appears
        assertEquals(Breath.MIN_SCALE, Breath.scale(10_000), 0.001f)
    }

    @Test
    fun `the circle only grows while inhaling and only shrinks while exhaling`() {
        var previous = Breath.scale(0)
        for (t in 100L..4_000L step 100) {
            val now = Breath.scale(t)
            assertTrue("grows at $t", now >= previous)
            previous = now
        }
        for (t in 4_100L..10_000L step 100) {
            val now = Breath.scale(t)
            assertTrue("shrinks at $t", now <= previous)
            previous = now
        }
    }

    @Test
    fun `growth is gentle at the start, not a jump`() {
        // Sine easing: after 10 % of the inhale the circle has opened less than 3 %.
        val opened = (Breath.scale(400) - Breath.MIN_SCALE) / (Breath.MAX_SCALE - Breath.MIN_SCALE)
        assertTrue(opened < 0.03f)
    }
}
