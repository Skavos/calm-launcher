package io.github.skavos.calmlauncher.core.motion

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpringTest {

    private fun Spring.run(seconds: Float, frame: Float = 1 / 120f) = repeat((seconds / frame).toInt()) { step(frame) }

    @Test
    fun `reaches its target without overshoot and comes to rest`() {
        val spring = Spring(response = .34f)
        spring.to(1f)
        var highest = 0f
        repeat(120) { spring.step(1 / 120f); highest = maxOf(highest, spring.value) }
        assertEquals(1f, spring.value, 0f)
        assertTrue(highest <= 1f)
        assertFalse(spring.isMoving)
    }

    @Test
    fun `a dropped frame changes nothing about the way`() {
        val smooth = Spring(response = .34f).apply { to(1f) }
        val rough = Spring(response = .34f).apply { to(1f) }
        smooth.run(.1f)
        rough.step(.1f)
        assertEquals(smooth.value, rough.value, .001f)
        assertEquals(smooth.velocity, rough.velocity, .01f)
    }

    @Test
    fun `turning round keeps place and speed`() {
        val spring = Spring(response = .34f)
        spring.to(1f)
        spring.run(.1f)
        val place = spring.value
        val speed = spring.velocity
        spring.to(0f)
        assertEquals(place, spring.value, 0f)
        assertEquals(speed, spring.velocity, 0f)
        spring.step(1 / 1000f)
        assertTrue("still on its way up", spring.value > place)
        spring.run(1f)
        assertEquals(0f, spring.value, 0f)
    }

    @Test
    fun `held it follows exactly, released it takes the finger's speed along`() {
        val spring = Spring(response = .34f)
        spring.hold(.42f)
        spring.step(.1f)
        assertEquals(.42f, spring.value, 0f)
        spring.to(1f, velocity = 4f)
        spring.step(1 / 120f)
        assertTrue(abs(spring.value - .42f) > .03f)
    }

    @Test
    fun `the menu swings a little, and only a little`() {
        val spring = Spring(response = .26f, damping = .86f)
        spring.to(1f)
        var highest = 0f
        repeat(120) { spring.step(1 / 120f); highest = maxOf(highest, spring.value) }
        assertTrue(highest > 1f && highest < 1.02f)
        assertEquals(1f, spring.value, 0f)
    }

    @Test
    fun `the tug at an edge gives way less and less and has an end`() {
        assertEquals(0f, rubberBand(0f, 26f, 90f), 0f)
        assertEquals(13f, rubberBand(90f, 26f, 90f), .01f)
        assertEquals(-13f, rubberBand(-90f, 26f, 90f), .01f)
        assertTrue(rubberBand(5_000f, 26f, 90f) < 26f)
    }
}
