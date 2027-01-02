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
    fun `word and picture follow the same phases`() {
        assertTrue(Breath.isInhaling(0))
        assertTrue(Breath.isInhaling(inhaleEnd - 1))
        assertFalse(Breath.isInhaling(inhaleEnd))
        assertFalse(Breath.isInhaling(breathEnd - 1))
        assertTrue(Breath.isInhaling(breathEnd))

        assertEquals(0f, Breath.level(0), 0.001f)
        assertEquals(0f, Breath.level(a), 0.001f)
        assertEquals(1f, Breath.level(inhaleEnd), 0.001f) // fully breathed in exactly when "Ausatmen" appears
        assertEquals(0f, Breath.level(breathEnd), 0.001f)
    }

    @Test
    fun `one breath is six a minute with a longer exhale`() {
        assertEquals(10_000L, Breath.CYCLE_MILLIS)
        assertTrue(Breath.EXHALE_MILLIS > Breath.INHALE_MILLIS)
    }

    @Test
    fun `only rises while inhaling and only falls while exhaling`() {
        var previous = Breath.level(0)
        for (t in 0L..inhaleEnd step 50) {
            val now = Breath.level(t)
            assertTrue("rises at $t", now >= previous)
            previous = now
        }
        for (t in inhaleEnd..breathEnd step 50) {
            val now = Breath.level(t)
            assertTrue("falls at $t", now <= previous)
            previous = now
        }
    }

    @Test
    fun `speed stays even, no rush through the middle`() {
        val average = 1f / Breath.INHALE_MILLIS
        var peak = 0f
        for (t in a until inhaleEnd step 10) peak = maxOf(peak, (Breath.level(t + 10) - Breath.level(t)) / 10f)
        assertTrue("peak ${peak / average}x average", peak < 1.3f * average)
    }
}
