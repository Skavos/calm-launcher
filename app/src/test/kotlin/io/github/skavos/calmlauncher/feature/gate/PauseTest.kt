package io.github.skavos.calmlauncher.feature.gate

import io.github.skavos.calmlauncher.data.gate.GateGrace
import io.github.skavos.calmlauncher.data.gate.GateReason
import io.github.skavos.calmlauncher.data.usage.UsageSnapshot
import io.github.skavos.calmlauncher.testing.FakeUsageRepository
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PauseTest {

    private val grace = GateGrace(now = { 0L })

    private fun Pause.breathe(millis: Long, frame: Long = 8) {
        var left = millis
        while (left > 0) {
            onFrame(minOf(frame, left) * 1_000_000)
            left -= frame
        }
    }

    @Test
    fun `open anyway becomes available exactly with the end of the first breath`() {
        val pause = Pause("com.video", "Video", grace)
        assertFalse(pause.canProceed)
        assertFalse(pause.proceed())

        pause.breathe(Breath.FIRST_BREATH_MILLIS - 1)
        assertFalse(pause.canProceed)
        assertFalse(pause.isInhaling)
        assertFalse(pause.proceed())
        assertFalse(grace.isAllowed("com.video"))

        pause.onFrame(1_000_000)
        assertTrue(pause.canProceed)
        assertTrue(pause.isInhaling) // the next breath begins in the same frame
        assertTrue(pause.proceed())
        assertTrue(grace.isAllowed("com.video"))
    }

    @Test
    fun `time with the screen off is no breathing`() {
        val pause = Pause("com.video", "Video", grace)
        pause.breathe(1_000)
        pause.onFrame(60_000L * 1_000_000)
        assertEquals(1_250L, pause.elapsedMillis)
        assertFalse(pause.canProceed)
    }

    @Test
    fun `120 frames a second are counted without loss`() {
        val pause = Pause("com.video", "Video", grace)
        repeat(1_200) { pause.onFrame(1_000_000_000L / 120) }
        assertEquals(10_000L, pause.elapsedMillis + 1)
    }

    @Test
    fun `shows today's usage of this app when available`() = runTest {
        val usage = FakeUsageRepository(UsageSnapshot(LocalDate.of(2026, 12, 21), mapOf("com.video" to 24 * 60_000L)))
        val pause = Pause("com.video", "Video", grace)
        pause.loadUsage(usage)
        assertEquals("24 Min.", pause.usageToday)

        val unused = Pause("com.other", "Other", grace)
        unused.loadUsage(usage)
        assertNull(unused.usageToday)
    }

    @Test
    fun `no usage line without usage access`() = runTest {
        val pause = Pause("com.video", "Video", grace)
        pause.loadUsage(FakeUsageRepository(permission = false))
        assertNull(pause.usageToday)
    }

    @Test
    fun `during focus there is no way through, not even after the breath`() {
        val pause = Pause("com.video", "Video", grace, GateReason.Focus, "14:30")
        pause.breathe(Breath.FIRST_BREATH_MILLIS * 2, frame = 100)
        assertFalse(pause.canProceed)
        assertFalse(pause.proceed())
        assertFalse(grace.isAllowed("com.video"))
    }
}
