package io.github.skavos.calmlauncher.data.calendar

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalendarDayTest {

    private fun at(hour: Int, minute: Int = 0, day: Int = 21) = LocalDateTime.of(2026, 12, day, hour, minute)

    private val holiday = CalendarEvent("Frei", at(0), at(0, day = 22), isAllDay = true)
    private val dentist = CalendarEvent("Zahnarzt", at(14), at(15))
    private val course = CalendarEvent("Kurs", at(17), at(18, 30))
    private val events = listOf(course, holiday, dentist)

    @Test
    fun `the next appointment of today, without all-day entries`() {
        assertEquals(dentist, CalendarDay.next(events, at(8)))
        assertEquals(course, CalendarDay.next(events, at(15)))
        assertNull(CalendarDay.next(events, at(20)))
        assertNull(CalendarDay.next(listOf(holiday), at(8)))
    }

    @Test
    fun `it stays for ten minutes after its start`() {
        assertEquals(dentist, CalendarDay.next(events, at(14, 9)))
        assertEquals(course, CalendarDay.next(events, at(14, 10)))
    }

    @Test
    fun `neither tomorrow's nor one that began yesterday`() {
        val tomorrow = CalendarEvent("Morgen", at(0, day = 22), at(1, day = 22))
        val night = CalendarEvent("Nachtzug", at(23, 55, day = 20), at(6))
        assertNull(CalendarDay.next(listOf(tomorrow, night), at(0, 1)))
    }

    @Test
    fun `the last end counts what still runs`() {
        assertEquals(at(18, 30), CalendarDay.lastEnd(events, at(19)))
        assertNull(CalendarDay.lastEnd(listOf(holiday), at(19)))
        assertNull(CalendarDay.lastEnd(emptyList(), at(19)))
    }
}
