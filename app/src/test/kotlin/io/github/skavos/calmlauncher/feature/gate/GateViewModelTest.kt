package io.github.skavos.calmlauncher.feature.gate

import io.github.skavos.calmlauncher.data.gate.GateGrace
import io.github.skavos.calmlauncher.data.gate.GateReason
import io.github.skavos.calmlauncher.data.usage.UsageSnapshot
import io.github.skavos.calmlauncher.testing.FakeUsageRepository
import io.github.skavos.calmlauncher.testing.MainDispatcherRule
import java.time.LocalDate
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class GateViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val grace = GateGrace(now = { 0L })

    @Test
    fun `open anyway becomes available only after the six second pause`() = runTest {
        val vm = GateViewModel("com.video", "Video", FakeUsageRepository(), grace)

        assertFalse(vm.state.value.canProceed)
        assertFalse(vm.proceed())
        assertFalse(grace.isAllowed("com.video"))

        advanceTimeBy(GateViewModel.PAUSE_MILLIS - 1)
        assertFalse(vm.state.value.canProceed)

        advanceTimeBy(2)
        runCurrent()
        assertTrue(vm.state.value.canProceed)
        assertTrue(vm.proceed())
        assertTrue(grace.isAllowed("com.video"))
    }

    @Test
    fun `shows today's usage of this app when available`() = runTest {
        val usage = FakeUsageRepository(UsageSnapshot(LocalDate.of(2026, 12, 21), mapOf("com.video" to 24 * 60_000L)))
        val vm = GateViewModel("com.video", "Video", usage, grace)
        runCurrent()

        assertEquals("24 Min.", vm.state.value.usageToday)
        assertEquals("Video", vm.state.value.appLabel)
    }

    @Test
    fun `no usage line without usage access`() = runTest {
        val vm = GateViewModel("com.video", "Video", FakeUsageRepository(permission = false), grace)
        runCurrent()

        assertNull(vm.state.value.usageToday)
    }

    @Test
    fun `during focus there is no way through, not even after the pause`() = runTest {
        val vm = GateViewModel("com.video", "Video", FakeUsageRepository(), grace, GateReason.Focus, "14:30")
        advanceTimeBy(GateViewModel.PAUSE_MILLIS + 1_000)
        runCurrent()
        assertFalse(vm.state.value.canProceed)
        assertFalse(vm.proceed())
        assertEquals("14:30", vm.state.value.until)
    }
}
