package io.github.skavos.calmlauncher.data.settings

import java.time.DayOfWeek
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SleepPlanTest {

    private fun parse(vararg parts: Pair<String, String>) = SleepPlanLink.parse(parts.toMap()::get)

    @Test
    fun `times and free days from Siebenschlaefer`() {
        assertEquals(SleepPlan(SleepTimes(22 * 60 + 45, 7 * 60)), parse("licht" to "22:45", "auf" to "07:00"))
        assertEquals(
            SleepPlan(
                usual = SleepTimes(22 * 60 + 45, 7 * 60),
                freeDays = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY),
                free = SleepTimes(23 * 60 + 45, 8 * 60),
            ),
            parse("licht" to "22:45", "auf" to "07:00", "frei" to "7,6", "licht_frei" to "23:45", "auf_frei" to "08:00"),
        )
        assertEquals(SleepPlan(SleepTimes(15, 480)), parse("licht" to "0:15", "auf" to "8:00", "frei" to ""))
    }

    @Test
    fun `anything odd is refused as a whole`() {
        assertNull(parse())
        assertNull(parse("licht" to "22:45"))
        assertNull(parse("licht" to "24:00", "auf" to "07:00"))
        assertNull(parse("licht" to "22:60", "auf" to "07:00"))
        assertNull(parse("licht" to "22:45 ", "auf" to "07:00"))
        assertNull(parse("licht" to "07:00", "auf" to "07:00"))
        assertNull(parse("licht" to "22:45", "auf" to "07:00", "frei" to "6"))
        assertNull(parse("licht" to "22:45", "auf" to "07:00", "frei" to "8", "licht_frei" to "23:45", "auf_frei" to "08:00"))
    }

    @Test
    fun `everything that knows one pair of times gets the one of the night around it`() {
        val settings = LauncherSettings(
            bedtimeMinute = 22 * 60 + 45,
            wakeMinute = 7 * 60,
            freeDays = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY),
            freeBedtimeMinute = 23 * 60 + 45,
            freeWakeMinute = 8 * 60,
        )
        fun wakeAt(day: Int, hour: Int) = settings.forNight(LocalDateTime.of(2026, 12, day, hour, 0)).wakeMinute / 60
        assertEquals(7, wakeAt(24, 23)) // Thursday night
        assertEquals(8, wakeAt(25, 23)) // Friday night
        assertEquals(8, wakeAt(26, 7)) // Saturday morning
        assertEquals(8, wakeAt(26, 23))
        assertEquals(7, wakeAt(27, 23)) // Sunday night
        assertEquals(7, settings.copy(freeDaysEnabled = false).forNight(LocalDateTime.of(2026, 12, 25, 23, 0)).wakeMinute / 60)
    }
}
