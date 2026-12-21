package io.github.skavos.calmlauncher.core.time

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class ClockFormatterTest {

    private val formatter = ClockFormatter()

    @Test
    fun `24 hour time is zero padded`() {
        assertEquals("07:42", formatter.time(LocalTime.of(7, 42), is24Hour = true))
        assertEquals("19:05", formatter.time(LocalTime.of(19, 5), is24Hour = true))
    }

    @Test
    fun `12 hour time has no padding and no am-pm marker`() {
        assertEquals("7:05", formatter.time(LocalTime.of(19, 5), is24Hour = false))
    }

    @Test
    fun `date is written out in German`() {
        assertEquals("Montag, 21. Dezember", formatter.date(LocalDate.of(2026, 12, 21)))
    }
}
