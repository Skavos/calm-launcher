package io.github.skavos.calmlauncher.data.moments

import io.github.skavos.calmlauncher.data.apps.AppEntry
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.calendar.CalendarEvent
import io.github.skavos.calmlauncher.data.settings.LauncherSettings
import io.github.skavos.calmlauncher.testing.FakeAppsRepository
import io.github.skavos.calmlauncher.testing.FakeCalendarRepository
import io.github.skavos.calmlauncher.testing.FakeSettingsRepository
import io.github.skavos.calmlauncher.testing.app
import io.github.skavos.calmlauncher.testing.webApp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MomentsTest {

    private val diary = webApp("Siebenschläfer", "siebenschlaefer")
    private val tasks = webApp("Klarheit", "klarheit")
    private val apps = listOf(app("Kamera"), tasks, diary)

    /** Monday. */
    private fun at(hour: Int, minute: Int = 0, day: Int = 21) = LocalDateTime.of(2026, 12, day, hour, minute)

    private val times = LauncherSettings(bedtimeMinute = 22 * 60 + 45, wakeMinute = 6 * 60 + 45, mutedMoments = emptySet())

    private fun line(
        now: LocalDateTime,
        settings: LauncherSettings = times,
        events: List<CalendarEvent>? = emptyList(),
        apps: List<AppEntry> = this.apps,
    ) = Moments.lineAt(now, settings, events, apps)

    @Test
    fun `without a yes only the day's end is offered, even with the diary in the list`() {
        val fresh = LauncherSettings(bedtimeMinute = times.bedtimeMinute, wakeMinute = times.wakeMinute)
        val offered = (0 until 24 * 60).mapNotNull { line(at(0).plusMinutes(it.toLong()), fresh)?.moment }.toSet()
        assertEquals(setOf(Moment.CloseDay), offered)
    }

    @Test
    fun `in the morning the diary, until five hours after getting up`() {
        assertNull(line(at(5, 44)))
        assertEquals(MomentLine(Moment.LastNight, diary.key), line(at(5, 45)))
        assertEquals(Moment.LastNight, line(at(11, 44))?.moment)
        assertNull(line(at(11, 45)))
    }

    @Test
    fun `most of the day there is nothing`() {
        for (hour in 12..17) assertNull(line(at(hour, 30)))
    }

    @Test
    fun `closing the day comes at six on a free evening`() {
        assertNull(line(at(17, 59)))
        assertEquals(MomentLine(Moment.CloseDay, tasks.key), line(at(18)))
    }

    @Test
    fun `closing the day waits for the last appointment, at most until nine`() {
        val course = listOf(CalendarEvent("Kurs", at(18), at(19, 30)))
        assertNull(line(at(19, 29), events = course))
        assertEquals(Moment.CloseDay, line(at(19, 30), events = course)?.moment)

        val late = listOf(CalendarEvent("Konzert", at(20), at(23)))
        assertNull(line(at(20, 59), events = late))
        assertEquals(Moment.CloseDay, line(at(21), events = late)?.moment)
    }

    @Test
    fun `an all-day entry holds nothing up`() {
        val holiday = listOf(CalendarEvent("Frei", at(0), at(0, day = 22), isAllDay = true))
        assertEquals(Moment.CloseDay, line(at(18), events = holiday)?.moment)
    }

    @Test
    fun `without the calendar closing the day waits until nine`() {
        assertNull(line(at(20, 59), events = null))
        assertEquals(Moment.CloseDay, line(at(21), events = null)?.moment)
    }

    @Test
    fun `half an hour before lights out the light takes over`() {
        assertEquals(Moment.CloseDay, line(at(22, 14))?.moment)
        assertEquals(MomentLine(Moment.LightsOut, diary.key, "22:45"), line(at(22, 15)))
        assertEquals(Moment.LightsOut, line(at(1, 44, day = 22))?.moment)
        assertNull(line(at(1, 45, day = 22)))
    }

    @Test
    fun `a day that is closed already makes room for the light one hour before`() {
        val closed = times.copy(settledMoments = mapOf(Moment.CloseDay to LocalDate.of(2026, 12, 22)))
        assertNull(line(at(21, 44), closed))
        assertEquals(Moment.LightsOut, line(at(21, 45), closed)?.moment)
    }

    @Test
    fun `settled stays settled past midnight and comes back the next evening`() {
        val dark = times.copy(settledMoments = mapOf(Moment.LightsOut to LocalDate.of(2026, 12, 22)))
        assertNull(line(at(23), dark))
        assertNull(line(at(0, 30, day = 22), dark))
        assertEquals(Moment.LightsOut, line(at(23, day = 22), dark)?.moment)
    }

    @Test
    fun `lights out after midnight belongs to the evening before`() {
        val late = LauncherSettings(bedtimeMinute = 30, wakeMinute = 8 * 60, mutedMoments = emptySet())
        assertEquals(Moment.CloseDay, line(at(23, 59), late)?.moment)
        assertEquals("00:30", line(at(0, 10, day = 22), late)?.time)
        assertEquals(Moment.LightsOut, line(at(3, 29, day = 22), late)?.moment)
        assertNull(line(at(3, 30, day = 22), late))
        assertEquals(Moment.LastNight, line(at(7, day = 22), late)?.moment)
    }

    @Test
    fun `free days have their own evening and morning`() {
        val plan = times.copy(freeDays = setOf(DayOfWeek.SATURDAY), freeBedtimeMinute = 23 * 60 + 45, freeWakeMinute = 8 * 60)
        val friday = 25
        assertEquals("23:45", line(at(23, 15, day = friday), plan)?.time)
        assertNull(line(at(6, 59, day = friday + 1), plan))
        assertEquals(Moment.LastNight, line(at(7, day = friday + 1), plan)?.moment)
        // Switched off, Saturday is a day like any other.
        assertEquals(Moment.LastNight, line(at(5, 45, day = friday + 1), plan.copy(freeDaysEnabled = false))?.moment)
    }

    @Test
    fun `without the app or switched off there is no line, and the next one may come`() {
        assertNull(line(at(8), apps = listOf(tasks)))
        assertNull(line(at(8), times.copy(mutedMoments = setOf(Moment.LastNight))))
        assertEquals(Moment.LightsOut, line(at(22), apps = listOf(diary))?.moment)
        assertEquals(Moment.LightsOut, line(at(22), times.copy(mutedMoments = setOf(Moment.CloseDay)))?.moment)
    }

    @Test
    fun `the web app is found by its address or its name, never by a part of a name`() {
        val renamed = webApp("Schlaf", "siebenschlaefer")
        val fromChrome = AppEntry(AppKey.ofShortcut("com.android.chrome", "a1b2", 0), "Siebenschläfer")
        val other = webApp("Klarheit Notizen", "notizen")
        assertEquals(renamed, MomentApp.Siebenschlaefer.findIn(listOf(other, renamed)))
        assertEquals(fromChrome, MomentApp.Siebenschlaefer.findIn(listOf(other, fromChrome)))
        assertNull(MomentApp.Klarheit.findIn(listOf(other)))
    }

    @Test
    fun `every minute of a week has at most the line that fits`() {
        var now = at(0)
        var seen = 0
        while (now < at(0).plusDays(7)) {
            val line = line(now)
            if (line != null) seen++
            when (line?.moment) {
                Moment.LastNight -> assertTrue("$now", now.hour in 5..11)
                Moment.CloseDay -> assertTrue("$now", now.hour in 18..22)
                Moment.LightsOut -> assertTrue("$now", now.hour in 22..23 || now.hour < 2)
                null -> Unit
            }
            now = now.plusMinutes(1)
        }
        // 6 h diary, 4:15 closing the day, 3:30 light.
        assertEquals(7 * (6 * 60 + 255 + 210), seen)
    }

    private suspend fun open(entry: AppEntry, now: LocalDateTime, byLine: Boolean): Set<Moment> {
        val settings = FakeSettingsRepository(times)
        MomentKeeper(settings, FakeAppsRepository(apps), FakeCalendarRepository(), clock = { now }).onOpened(entry.key, byLine)
        return settings.settings.value.settledMoments.keys
    }

    @Test
    fun `tapping the line settles it at once`() = runTest {
        assertEquals(setOf(Moment.LightsOut), open(diary, at(21, 50), byLine = true))
        assertEquals(setOf(Moment.CloseDay), open(tasks, at(18), byLine = true))
    }

    @Test
    fun `opening the app another way settles what it is about by then`() = runTest {
        assertEquals(setOf(Moment.LastNight), open(diary, at(7), byLine = false))
        assertEquals(setOf(Moment.CloseDay), open(tasks, at(20), byLine = false))
        assertEquals(setOf(Moment.LightsOut), open(diary, at(22, 30), byLine = false))
        // Too early to be about the light, and by day about nothing at all.
        assertEquals(emptySet<Moment>(), open(diary, at(21, 50), byLine = false))
        assertEquals(emptySet<Moment>(), open(tasks, at(10), byLine = false))
        assertEquals(emptySet<Moment>(), open(apps.first(), at(7), byLine = false))
    }
}
