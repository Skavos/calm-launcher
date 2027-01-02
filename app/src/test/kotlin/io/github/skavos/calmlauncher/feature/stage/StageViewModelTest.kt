package io.github.skavos.calmlauncher.feature.stage

import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.gate.GateGrace
import io.github.skavos.calmlauncher.data.gate.GateReason
import io.github.skavos.calmlauncher.data.journal.PauseOutcome
import io.github.skavos.calmlauncher.feature.gate.Breath
import io.github.skavos.calmlauncher.feature.gate.Pause
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StageViewModelTest {

    private class FakeHost : StageHost {
        val grace = GateGrace(now = { 0L }, graceMillis = 0L)
        var reason = GateReason.Distracting
        var canLaunch = true
        val launched = mutableListOf<AppKey>()
        val outcomes = mutableListOf<PauseOutcome>()
        var locks = 0

        override fun newPause(key: AppKey) = Pause(key.packageName, "Video", grace, reason, until = "07:00")
        override fun launch(key: AppKey): Boolean {
            if (canLaunch) launched += key
            return canLaunch
        }
        override fun onPauseEnded(pause: Pause, outcome: PauseOutcome) {
            outcomes += outcome
        }
        override fun onNotOpened(pause: Pause) = grace.left(pause.packageName)
        override fun lockScreen() {
            locks++
        }
    }

    private val host = FakeHost()
    private val model = StageViewModel(host)
    private val stage get() = model.stage
    private val video = AppKey.of("com.video", "Main", 0)

    private fun breathe() = repeat((Breath.FIRST_BREATH_MILLIS / 100).toInt() + 1) { model.pause!!.onFrame(100_000_000) }

    @Test
    fun `the way through opens exactly the chosen app, and only once`() {
        model.pauseBefore(video)
        assertEquals(Place.Gate, stage.place)
        model.openAnyway()
        assertTrue(host.launched.isEmpty())

        breathe()
        model.openAnyway()
        model.openAnyway()
        assertEquals(listOf(video), host.launched)
        assertEquals(listOf(PauseOutcome.OpenedAnyway), host.outcomes)

        // The pause stays on screen until the app covers it; then home is simply there.
        assertEquals(Place.Gate, stage.place)
        model.onOutOfSight(isScreenOff = false)
        assertEquals(Place.Home, stage.place)
        assertEquals(0f, stage.gate.value, 0f)
    }

    @Test
    fun `an app that does not open costs no free minutes`() {
        host.canLaunch = false
        model.pauseBefore(video)
        breathe()
        model.openAnyway()
        assertEquals(Place.Home, stage.place)
        assertFalse(host.grace.isAllowed("com.video"))
    }

    @Test
    fun `back to everyday life is possible at once, counted once, and locks only at night`() {
        model.pauseBefore(video)
        model.leavePause(putAway = true)
        model.leavePause(putAway = true)
        assertEquals(Place.Home, stage.place)
        assertEquals(listOf(PauseOutcome.Back), host.outcomes)
        assertEquals(0, host.locks)

        host.reason = GateReason.Night
        model.pauseBefore(video)
        model.leavePause(putAway = false)
        assertEquals(0, host.locks)
        model.pauseBefore(video)
        model.leavePause(putAway = true)
        assertEquals(1, host.locks)
    }

    @Test
    fun `the home button leaves the pause and every page`() {
        model.pauseBefore(video)
        model.onHomePressed(isInSight = true)
        assertEquals(Place.Home, stage.place)
        assertEquals(listOf(PauseOutcome.Back), host.outcomes)

        model.open(Page.Settings)
        model.onHomePressed(isInSight = false)
        assertEquals(0f, stage.page.value, 0f)
    }

    @Test
    fun `granting a permission leads back to the same page`() {
        model.open(Page.Settings)
        model.onOutOfSight(isScreenOff = false)
        assertEquals(Place.Page, stage.place)
        model.onOutOfSight(isScreenOff = true)
        assertEquals(Place.Page, stage.place)
    }

    @Test
    fun `search waits while another app is in front for a moment, but not behind the lock screen`() {
        stage.openSearch()
        model.onOutOfSight(isScreenOff = false)
        assertEquals(Place.Search, stage.place)
        model.onOutOfSight(isScreenOff = true)
        assertEquals(Place.Home, stage.place)
    }

    @Test
    fun `calm takes over the picture of a pause that came up elsewhere`() {
        val pause = host.newPause(video)
        model.arriveFrom(pause)
        assertEquals(1f, stage.gate.value, 0f)
        assertTrue(model.isArriving)
        model.openAnyway() // not chosen here: nothing to open
        assertTrue(host.launched.isEmpty())
        model.onArrived()
        assertEquals(Place.Home, stage.place)
        assertNull(model.toolsFor)
    }

    @Test
    fun `an app opened from a page or the search is not followed by a movement`() {
        model.open(Page.Hub)
        model.onOpened()
        model.onOutOfSight(isScreenOff = false)
        assertEquals(Place.Home, stage.place)
        assertFalse(stage.pull.isMoving)
    }
}
