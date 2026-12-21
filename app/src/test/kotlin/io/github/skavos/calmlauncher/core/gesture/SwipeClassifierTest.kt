package io.github.skavos.calmlauncher.core.gesture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SwipeClassifierTest {

    private val min = 100f

    @Test
    fun `clear swipes map to their direction`() {
        assertEquals(SwipeDirection.Right, SwipeClassifier.classify(200f, 20f, min))
        assertEquals(SwipeDirection.Left, SwipeClassifier.classify(-200f, -30f, min))
        assertEquals(SwipeDirection.Down, SwipeClassifier.classify(10f, 250f, min))
        assertEquals(SwipeDirection.Up, SwipeClassifier.classify(-15f, -250f, min))
    }

    @Test
    fun `short drags are ignored`() {
        assertNull(SwipeClassifier.classify(99f, 0f, min))
    }

    @Test
    fun `diagonal drags are ignored instead of guessed`() {
        assertNull(SwipeClassifier.classify(200f, 180f, min))
    }
}
