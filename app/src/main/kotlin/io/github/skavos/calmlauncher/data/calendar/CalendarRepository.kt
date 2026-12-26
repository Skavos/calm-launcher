package io.github.skavos.calmlauncher.data.calendar

/** Reads the calendars that are on the phone anyway; nothing is stored or sent. */
interface CalendarRepository {

    fun hasPermission(): Boolean

    /** Today's appointments; null if Calm may not read them (which is not the same as none). */
    suspend fun today(): List<CalendarEvent>?
}
