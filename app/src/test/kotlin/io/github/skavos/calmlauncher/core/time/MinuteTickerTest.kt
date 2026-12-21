package io.github.skavos.calmlauncher.core.time

import java.time.LocalDateTime
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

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
}
