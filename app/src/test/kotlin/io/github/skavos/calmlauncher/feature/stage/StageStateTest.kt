package io.github.skavos.calmlauncher.feature.stage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StageStateTest {

    private val stage = StageState()

    @Test
    fun `where the swing would end decides, not where the finger is`() {
        stage.pull.hold(0.7f)
        assertEquals(Place.Home, stage.letGo(velocity = -3f))
        stage.pull.hold(0.2f)
        assertEquals(Place.Search, stage.letGo(velocity = 3f))
        stage.pull.hold(0.4f)
        assertEquals(Place.Home, stage.letGo(velocity = 0f))
    }

    @Test
    fun `a movement can be turned round from where it is`() {
        stage.openSearch()
        stage.pull.hold(0.5f)
        stage.goHome()
        assertEquals(0.5f, stage.pull.value, 0.001f)
        assertEquals(0f, stage.pull.target, 0.001f)
        assertEquals(Place.Home, stage.place)
    }

    @Test
    fun `taps count for the new place at once`() {
        stage.openGate()
        assertEquals(Place.Gate, stage.place)
        assertTrue(stage.isGateShown)
        assertEquals(0f, stage.gate.value, 0.001f)
    }

    @Test
    fun `without animations nothing travels`() {
        stage.reducedMotion = true
        stage.openSearch()
        assertEquals(1f, stage.pull.value, 0.001f)
        assertTrue(stage.cut.value > 0.9f)
    }

    @Test
    fun `the list keeps its finger while it is pulled all the way down`() {
        stage.snapTo(Place.Search)
        stage.pull.hold(0.05f)
        assertTrue(stage.isSearchShown)
    }

    @Test
    fun `an opened app that never came does not freeze the stage`() {
        stage.openSearch()
        stage.onAppStarted()
        assertTrue(stage.isLeaving)
        stage.goHome()
        assertFalse(stage.isLeaving)
        stage.onAppStarted()
        stage.openSearch()
        assertFalse(stage.isLeaving)
    }

    @Test
    fun `beyond its ends the horizon follows reluctantly`() {
        assertEquals(0.5f, pulled(from = 0f, fingerUp = 0.5f), 0.001f)
        assertTrue(pulled(from = 1f, fingerUp = 0.5f) in 1f..1.2f)
        assertTrue(pulled(from = 0f, fingerUp = -0.5f) in -0.2f..0f)
    }
}
