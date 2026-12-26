package io.github.skavos.calmlauncher.data.calendar

import androidx.compose.runtime.Immutable
import java.time.LocalDateTime

/** One appointment of the day; cancelled, declined and hidden ones never get this far. */
@Immutable
data class CalendarEvent(
    val title: String,
    val start: LocalDateTime,
    val end: LocalDateTime,
    val isAllDay: Boolean = false,
)

object CalendarDay {
    /** An appointment stays that long after its start: late is exactly when one looks it up. */
    const val STAYS_MINUTES = 10L

    /** The appointment under the date: the next one of today, never tomorrow's. */
    fun next(events: List<CalendarEvent>, now: LocalDateTime): CalendarEvent? =
        events
            .filter { !it.isAllDay && it.start.toLocalDate() == now.toLocalDate() }
            .filter { it.start.plusMinutes(STAYS_MINUTES).isAfter(now) }
            .minWithOrNull(compareBy({ it.start }, { it.end }, { it.title }))

    /** When the last appointment of today is over, or null on a day without one. */
    fun lastEnd(events: List<CalendarEvent>, now: LocalDateTime): LocalDateTime? =
        events
            .filter { !it.isAllDay && it.start.toLocalDate() <= now.toLocalDate() }
            .maxOfOrNull { it.end }
}
