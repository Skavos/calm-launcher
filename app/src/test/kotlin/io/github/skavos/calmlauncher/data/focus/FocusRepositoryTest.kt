package io.github.skavos.calmlauncher.data.focus

import io.github.skavos.calmlauncher.data.settings.LauncherSettings
import io.github.skavos.calmlauncher.testing.FakeSettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusRepositoryTest {

    private class FakeCurbox : CurboxFocus {
        var status: CurboxStatus = CurboxStatus.NotInstalled
        var problem: CurboxProblem? = null

        /** Curbox says "OK" and then does not run anything. */
        var onlyPromises = false
        var answers = true
        var allowsStop = true
        var running = 0L
        val started = mutableListOf<Pair<String, Long>>()

        override suspend fun status() = status
        override suspend fun start(groupId: String, endsAtMillis: Long): CurboxProblem? {
            problem?.let { return it }
            started += groupId to endsAtMillis
            if (!onlyPromises) running = endsAtMillis
            return null
        }
        override suspend fun stop(): Boolean {
            if (allowsStop) running = 0L
            return allowsStop
        }
        override suspend fun activeUntil(): Long? = running.takeIf { answers }
    }

    private val minute = 60_000L
    private var now = 1_000 * minute + 12_345L // mid-minute
    private var startedCalls = 0

    private fun repository(settings: LauncherSettings, curbox: CurboxFocus) = FakeSettingsRepository(settings).let { repo ->
        repo to FocusRepository(repo, curbox, CoroutineScope(Dispatchers.Unconfined), { now }, { startedCalls++ })
    }

    @Test
    fun `without curbox calm keeps its own session from the start of the minute`() = runTest {
        val (settings, focus) = repository(LauncherSettings(focusMinutes = 30), NoCurbox)
        val end = focus.start(minuteOfDay = 14 * 60)
        assertEquals(1_000 * minute + 30 * minute, end)
        assertEquals(end, settings.settings.value.focusUntil)
        assertTrue(focus.isActive())
        assertEquals(1, startedCalls)

        now = end
        assertFalse(focus.isActive())
    }

    @Test
    fun `a second tap keeps the running session`() = runTest {
        val (_, focus) = repository(LauncherSettings(focusMinutes = 30), NoCurbox)
        val first = focus.start(14 * 60)
        now += 5 * minute
        assertEquals(first, focus.start(14 * 60 + 5))
        assertEquals(1, startedCalls)
    }

    @Test
    fun `with a curbox group curbox runs the session and calm mirrors it`() = runTest {
        val curbox = FakeCurbox()
        val (settings, focus) = repository(LauncherSettings(focusMinutes = 25, curboxGroupId = "g"), curbox)
        val end = focus.start(14 * 60)
        assertEquals(listOf("g" to end), curbox.started)
        assertEquals(0L, settings.settings.value.focusUntil)
        assertEquals(FocusSession(until = end, withCurbox = true), focus.session.value)
    }

    @Test
    fun `if curbox refuses calm runs the session alone and says why`() = runTest {
        for (problem in CurboxProblem.entries) {
            val curbox = FakeCurbox().apply { this.problem = problem }
            val (settings, focus) = repository(LauncherSettings(curboxGroupId = "g"), curbox)
            val end = focus.start(14 * 60)
            assertEquals(end, settings.settings.value.focusUntil)
            assertEquals(FocusSession(until = end, curboxProblem = problem), focus.session.value)
        }
    }

    @Test
    fun `an OK without a running session is no success`() = runTest {
        val curbox = FakeCurbox().apply { onlyPromises = true }
        val (settings, focus) = repository(LauncherSettings(curboxGroupId = "g"), curbox)
        val end = focus.start(14 * 60)
        assertEquals(end, settings.settings.value.focusUntil)
        assertEquals(CurboxProblem.NotStarted, focus.session.value.curboxProblem)
        assertFalse(focus.session.value.withCurbox)
    }

    @Test
    fun `trying again keeps the end and lets curbox join`() = runTest {
        val curbox = FakeCurbox().apply { problem = CurboxProblem.NotAllowed }
        val (settings, focus) = repository(LauncherSettings(focusMinutes = 30, curboxGroupId = "g"), curbox)
        val end = focus.start(14 * 60)
        now += 5 * minute
        focus.retryCurbox()
        assertEquals(CurboxProblem.NotAllowed, focus.session.value.curboxProblem)
        assertEquals(end, settings.settings.value.focusUntil)

        curbox.problem = null
        focus.retryCurbox()
        assertEquals(listOf("g" to end), curbox.started)
        assertEquals(FocusSession(until = end, withCurbox = true), focus.session.value)
        assertEquals(1, startedCalls)
    }

    @Test
    fun `a longer curbox session is shown with its own end`() = runTest {
        val curbox = FakeCurbox()
        val (_, focus) = repository(LauncherSettings(focusMinutes = 30, curboxGroupId = "g"), curbox)
        val end = focus.start(14 * 60)
        curbox.running = end + 60 * minute
        focus.refresh()
        assertEquals(FocusSession(until = end + 60 * minute, withCurbox = true), focus.session.value)
    }

    @Test
    fun `access taken away in the middle - the end holds, nothing is claimed about curbox, and it can be ended`() = runTest {
        val curbox = FakeCurbox()
        val (_, focus) = repository(LauncherSettings(curboxGroupId = "g"), curbox)
        val end = focus.start(14 * 60)
        curbox.answers = false
        curbox.allowsStop = false
        curbox.status = CurboxStatus.NotAllowed
        focus.refresh()
        assertEquals(FocusSession(until = end, curboxProblem = CurboxProblem.NotAllowed), focus.session.value)
        assertTrue(focus.isActive())
        assertTrue(focus.stop())
        assertFalse(focus.isActive())
    }

    @Test
    fun `without an answer and without a session nothing is said`() = runTest {
        val curbox = FakeCurbox().apply { answers = false }
        val (_, focus) = repository(LauncherSettings(), curbox)
        focus.refresh()
        assertEquals(FocusSession(), focus.session.value)
    }

    @Test
    fun `ending early respects curbox groups without early exit`() = runTest {
        val curbox = FakeCurbox().apply { allowsStop = false }
        val (_, focus) = repository(LauncherSettings(curboxGroupId = "g"), curbox)
        focus.start(14 * 60)
        assertFalse(focus.stop())
        assertTrue(focus.isActive())

        curbox.allowsStop = true
        assertTrue(focus.stop())
        assertFalse(focus.isActive())
    }

    @Test
    fun `a session started in curbox itself is picked up on refresh`() = runTest {
        val curbox = FakeCurbox().apply { running = now + 20 * minute }
        val (_, focus) = repository(LauncherSettings(), curbox)
        assertFalse(focus.isActive())
        focus.refresh()
        assertTrue(focus.isActive())
        assertEquals(1, startedCalls)

        curbox.running = 0L
        focus.refresh()
        assertFalse(focus.isActive())
    }

    @Test
    fun `curbox status is kept for the settings page`() = runTest {
        val curbox = FakeCurbox().apply { status = CurboxStatus.Ready(listOf(CurboxGroup("g", "Lernen", true))) }
        val (_, focus) = repository(LauncherSettings(), curbox)
        focus.refreshCurboxStatus()
        assertEquals(curbox.status, focus.curboxStatus.value)
    }
}
