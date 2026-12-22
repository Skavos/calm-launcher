package io.github.skavos.calmlauncher.core.format

import org.junit.Assert.assertEquals
import org.junit.Test

class DurationFormatTest {

    private fun min(m: Long) = m * 60_000

    @Test
    fun `formats compact German durations`() {
        assertEquals("unter 1 Min.", DurationFormat.format(59_000))
        assertEquals("12 Min.", DurationFormat.format(min(12)))
        assertEquals("1 Std.", DurationFormat.format(min(60)))
        assertEquals("1 Std. 5 Min.", DurationFormat.format(min(65)))
        assertEquals("unter 1 Min.", DurationFormat.format(-5))
    }
}
