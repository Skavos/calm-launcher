package io.github.skavos.calmlauncher.feature.gate

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BreathTest {

    private val a = Breath.ARRIVE_MILLIS
    private val inhaleEnd = a + Breath.INHALE_MILLIS
    private val breathEnd = Breath.FIRST_BREATH_MILLIS

    @Test
    fun `label and circle follow the same phases`() {
        assertTrue(Breath.isInhaling(0))
        assertTrue(Breath.isInhaling(inhaleEnd - 1))
        assertFalse(Breath.isInhaling(inhaleEnd))
        assertFalse(Breath.isInhaling(breathEnd - 1))
        assertTrue(Breath.isInhaling(breathEnd))

        assertEquals(Breath.MIN_SCALE, Breath.scale(0), 0.001f)
        assertEquals(Breath.MIN_SCALE, Breath.scale(a), 0.001f)
        assertEquals(Breath.MAX_SCALE, Breath.scale(inhaleEnd), 0.001f) // fully open exactly when "Ausatmen" appears
        assertEquals(Breath.MIN_SCALE, Breath.scale(breathEnd), 0.001f)
    }

    @Test
    fun `one breath is six a minute with a longer exhale, and it is the pause`() {
        assertEquals(10_000L, Breath.CYCLE_MILLIS)
        assertTrue(Breath.EXHALE_MILLIS > Breath.INHALE_MILLIS)
        assertEquals(Breath.FIRST_BREATH_MILLIS, GateViewModel.PAUSE_MILLIS)
    }

    @Test
    fun `the circle only grows while inhaling and only shrinks while exhaling`() {
        var previous = Breath.scale(0)
        for (t in 0L..inhaleEnd step 50) {
            val now = Breath.scale(t)
            assertTrue("grows at $t", now >= previous)
            previous = now
        }
        for (t in inhaleEnd..breathEnd step 50) {
            val now = Breath.scale(t)
            assertTrue("shrinks at $t", now <= previous)
            previous = now
        }
    }

    @Test
    fun `speed stays even, no rush through the middle`() {
        val range = Breath.MAX_SCALE - Breath.MIN_SCALE
        val average = range / Breath.INHALE_MILLIS
        var peak = 0f
        for (t in a until inhaleEnd step 10) peak = maxOf(peak, (Breath.scale(t + 10) - Breath.scale(t)) / 10f)
        assertTrue("peak ${peak / average}x average", peak < 1.3f * average)
    }
}
