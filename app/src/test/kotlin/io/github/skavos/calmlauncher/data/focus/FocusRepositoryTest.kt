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
        var accepts = true
        var allowsStop = true
        var running = 0L
        val started = mutableListOf<Pair<String, Long>>()

        override suspend fun status() = status
        override suspend fun start(groupId: String, endsAtMillis: Long): Boolean {
            if (!accepts) return false
            started += groupId to endsAtMillis
            running = endsAtMillis
            return true
        }
        override suspend fun stop(): Boolean {
            if (allowsStop) running = 0L
            return allowsStop
        }
        override suspend fun activeUntil(): Long? = running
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
        assertEquals(end, focus.focusUntil.value)
    }

    @Test
    fun `if curbox refuses calm runs the session alone`() = runTest {
        val curbox = FakeCurbox().apply { accepts = false }
        val (settings, focus) = repository(LauncherSettings(curboxGroupId = "g"), curbox)
        val end = focus.start(14 * 60)
        assertEquals(end, settings.settings.value.focusUntil)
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
