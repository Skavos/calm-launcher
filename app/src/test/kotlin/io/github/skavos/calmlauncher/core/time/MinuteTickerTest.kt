package io.github.skavos.calmlauncher.core.time

import java.time.LocalDateTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MinuteTickerTest {

    @Test
    fun `emits now and then exactly on each minute boundary`() = runTest {
        val start = LocalDateTime.of(2026, 12, 21, 7, 41, 30)
        val now = { start.plusNanos(testScheduler.currentTime * 1_000_000) }

        val ticks = minuteTicks(now).take(3).toList()

        assertEquals(
            listOf(start, LocalDateTime.of(2026, 12, 21, 7, 42), LocalDateTime.of(2026, 12, 21, 7, 43)),
            ticks,
        )
    }

    @Test
    fun `coming back shows a changed clock at once`() = runTest {
        var clock = LocalDateTime.of(2026, 12, 21, 7, 41, 10)
        val returns = MutableStateFlow(0)
        val seen = mutableListOf<LocalDateTime>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { minuteTicks(returns) { clock }.collect { seen += it } }

        clock = clock.plusHours(5)
        assertEquals(1, seen.size)
        returns.value++
        runCurrent()
        assertEquals(clock, seen.last())
        assertEquals(2, seen.size)
    }
}
