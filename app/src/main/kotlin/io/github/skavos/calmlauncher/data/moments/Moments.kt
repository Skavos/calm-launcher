package io.github.skavos.calmlauncher.data.moments

import io.github.skavos.calmlauncher.data.apps.AppEntry
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.calendar.CalendarDay
import io.github.skavos.calmlauncher.data.calendar.CalendarEvent
import io.github.skavos.calmlauncher.data.rest.NightRest
import io.github.skavos.calmlauncher.data.settings.LauncherSettings
import io.github.skavos.calmlauncher.data.settings.SleepTimes
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Which line stands above the favourites, and when: never more than one, never an alarm.
 * Plain functions over the clock, so that every minute of a day can be tested.
 */
object Moments {
    private const val DIARY_BEFORE_WAKE = 60L
    private const val DIARY_AFTER_WAKE = 5 * 60L
    private const val LIGHTS_BEFORE = 60L

    /** From here on "Licht aus" goes before a day that is not closed yet. */
    private const val LIGHTS_FIRST = 30L

    /** Opening the app some other way counts from here on; earlier it is about something else. */
    private const val LIGHTS_COUNT = 15L
    private const val LIGHTS_AFTER = 3 * 60L

    /** The same rule as in Klarheit: from 18:00 after the last appointment, at 21:00 at the latest. */
    private const val CLOSE_EARLIEST = 18
    private const val CLOSE_LATEST = 21

    /** @property from when the line appears. @property counts from when opening the app settles it. */
    data class Window(val moment: Moment, val from: LocalDateTime, val counts: LocalDateTime, val until: LocalDateTime) {
        fun isOpen(now: LocalDateTime) = !now.isBefore(from) && now.isBefore(until)
        fun isSettledBy(now: LocalDateTime) = !now.isBefore(counts) && now.isBefore(until)
    }

    /** The day all lines of one night are filed under: the morning that the night ends on. */
    fun dayOf(now: LocalDateTime): LocalDate = SleepTimes.morningOf(now)

    /** "06:00": from when the line can appear on an ordinary day, for the settings. */
    fun usualStart(moment: Moment, settings: LauncherSettings, knowsCalendar: Boolean): String = when (moment) {
        Moment.LastNight -> NightRest.format(settings.wakeMinute - DIARY_BEFORE_WAKE.toInt())
        Moment.CloseDay -> NightRest.format((if (knowsCalendar) CLOSE_EARLIEST else CLOSE_LATEST) * 60)
        Moment.LightsOut -> NightRest.format(settings.bedtimeMinute - LIGHTS_BEFORE.toInt())
    }

    /** The three windows around [now]; [events] is null if the calendar may not be read. */
    fun windows(now: LocalDateTime, settings: LauncherSettings, events: List<CalendarEvent>?): List<Window> {
        val morning = dayOf(now)
        val times = settings.sleepTimesFor(morning)
        val wake = times.wakeAt(morning)
        val bed = times.bedAt(morning)
        val evening = morning.minusDays(1)
        val latest = evening.atTime(CLOSE_LATEST, 0)
        val close = when {
            // Without the calendar only the time from which Klarheit offers it in any case.
            events == null -> latest
            else -> maxOf(evening.atTime(CLOSE_EARLIEST, 0), CalendarDay.lastEnd(events, now) ?: LocalDateTime.MIN).coerceAtMost(latest)
        }
        val diary = wake.minusMinutes(DIARY_BEFORE_WAKE)
        return listOf(
            Window(Moment.LastNight, diary, diary, wake.plusMinutes(DIARY_AFTER_WAKE)),
            Window(Moment.CloseDay, close, close, minOf(bed.minusMinutes(LIGHTS_FIRST), morning.atStartOfDay())),
            Window(
                Moment.LightsOut,
                from = bed.minusMinutes(LIGHTS_BEFORE),
                counts = bed.minusMinutes(LIGHTS_COUNT),
                until = minOf(bed.plusMinutes(LIGHTS_AFTER), diary),
            ),
        )
    }

    /** The line for [now], or null most of the day. */
    fun lineAt(
        now: LocalDateTime,
        settings: LauncherSettings,
        events: List<CalendarEvent>?,
        apps: List<AppEntry>,
    ): MomentLine? {
        val day = dayOf(now)
        // In this order: closing the day belongs before the light; near bedtime its window is over.
        val open = windows(now, settings, events).filter {
            it.isOpen(now) && it.moment !in settings.mutedMoments && settings.settledMoments[it.moment] != day
        }
        return open.firstNotNullOfOrNull { window ->
            val app = window.moment.app.findIn(apps) ?: return@firstNotNullOfOrNull null
            val time = if (window.moment == Moment.LightsOut) NightRest.format(settings.sleepTimesFor(day).bedtimeMinute) else ""
            MomentLine(window.moment, app.key, time)
        }
    }

    /**
     * What is settled by opening [app] now: always the line that was tapped, and from
     * [Window.counts] on any other way too, since the app itself then says the same.
     */
    fun settledBy(
        app: AppKey,
        byLine: Boolean,
        now: LocalDateTime,
        settings: LauncherSettings,
        events: List<CalendarEvent>?,
        apps: List<AppEntry>,
    ): List<Moment> =
        windows(now, settings, events)
            .filter { (if (byLine) it.isOpen(now) else it.isSettledBy(now)) && it.moment.app.findIn(apps)?.key == app }
            .map { it.moment }
}
