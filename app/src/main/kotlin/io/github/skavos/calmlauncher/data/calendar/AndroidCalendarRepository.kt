package io.github.skavos.calmlauncher.data.calendar

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.database.SQLException
import android.provider.CalendarContract.Attendees
import android.provider.CalendarContract.Events
import android.provider.CalendarContract.Instances
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AndroidCalendarRepository(private val context: Context) : CalendarRepository {

    override fun hasPermission(): Boolean =
        context.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    override suspend fun today(): List<CalendarEvent>? = withContext(Dispatchers.IO) {
        if (!hasPermission()) return@withContext null
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val from = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val to = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
        try {
            read(from, to, zone)
        } catch (e: SecurityException) {
            null // taken away a moment ago
        } catch (e: SQLException) {
            null
        }
    }

    private fun read(from: Long, to: Long, zone: ZoneId): List<CalendarEvent>? {
        // Instances (not Events) resolves repeating appointments.
        val cursor = Instances.query(context.contentResolver, PROJECTION, from, to) ?: return null
        return cursor.use {
            buildList {
                while (it.moveToNext()) {
                    if (it.getInt(VISIBLE) == 0) continue
                    if (it.getInt(STATUS) == Events.STATUS_CANCELED) continue
                    if (it.getInt(MY_STATUS) == Attendees.ATTENDEE_STATUS_DECLINED) continue
                    add(
                        CalendarEvent(
                            title = it.getString(TITLE).orEmpty().trim(),
                            start = at(it.getLong(BEGIN), zone),
                            end = at(it.getLong(END), zone),
                            isAllDay = it.getInt(ALL_DAY) != 0,
                        ),
                    )
                }
            }
        }
    }

    private fun at(millis: Long, zone: ZoneId) = LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), zone)

    private companion object {
        val PROJECTION = arrayOf(
            Instances.TITLE,
            Instances.BEGIN,
            Instances.END,
            Instances.ALL_DAY,
            Instances.VISIBLE,
            Instances.STATUS,
            Instances.SELF_ATTENDEE_STATUS,
        )
        const val TITLE = 0
        const val BEGIN = 1
        const val END = 2
        const val ALL_DAY = 3
        const val VISIBLE = 4
        const val STATUS = 5
        const val MY_STATUS = 6
    }
}
