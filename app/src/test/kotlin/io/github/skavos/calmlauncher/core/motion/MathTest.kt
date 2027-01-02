package io.github.skavos.calmlauncher.core.motion

import org.junit.Assert.assertEquals
import org.junit.Test

class MathTest {

    @Test
    fun `what fits keeps its size`() {
        assertEquals(1f, shrinkToFit(room = 200f, wanted = 150f, smallest = 0.8f), 0f)
        assertEquals(1f, shrinkToFit(room = 200f, wanted = 200f, smallest = 0.8f), 0f)
    }

    @Test
    fun `what is too wide shrinks as far as needed and allowed`() {
        assertEquals(0.9f, shrinkToFit(room = 180f, wanted = 200f, smallest = 0.8f), 1e-6f)
        assertEquals(0.8f, shrinkToFit(room = 100f, wanted = 200f, smallest = 0.8f), 1e-6f)
    }

    /** 0.9.0 crashed on every start with the font size set to "small": the limit was above 1. */
    @Test
    fun `small type on the phone is left alone instead of crashing`() {
        for (fontScale in listOf(0.5f, 0.7f, 0.8f, 0.85f, 0.88f)) {
            val smallest = 15f / (17f * fontScale)
            assertEquals(1f, shrinkToFit(room = 200f, wanted = 300f, smallest = smallest), 0f)
            assertEquals(1f, shrinkToFit(room = 200f, wanted = 100f, smallest = smallest), 0f)
        }
    }

    @Test
    fun `nothing to measure is not an error`() {
        assertEquals(1f, shrinkToFit(room = 0f, wanted = 0f, smallest = 0.8f), 0f)
        assertEquals(0.8f, shrinkToFit(room = -10f, wanted = 20f, smallest = 0.8f), 1e-6f)
    }
}
