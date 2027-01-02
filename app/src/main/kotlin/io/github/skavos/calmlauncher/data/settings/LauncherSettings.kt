package io.github.skavos.calmlauncher.data.settings

import androidx.compose.runtime.Immutable
import io.github.skavos.calmlauncher.core.gesture.SwipeDirection
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.moments.Moment
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

@Immutable
data class LauncherSettings(
    /** User-defined order; never re-sorted automatically. */
    val favorites: List<AppKey> = emptyList(),
    val swipeLeft: AppKey? = null,
    val swipeRight: AppKey? = null,
    /** Related tools shown on long-press of a favourite, in user order. */
    val tools: Map<AppKey, List<AppKey>> = emptyMap(),
    /** Track 2: hidden everywhere, reachable only by typing, always behind the gate. */
    val distractingPackages: Set<String> = emptySet(),
    /** Extra apps whose notifications go silently to the hub (distracting apps always do). */
    val collectedPackages: Set<String> = emptySet(),
    /** Not in the A–Z list, still found by search (no pause). Per app, not per package. */
    val hiddenApps: Set<AppKey> = emptySet(),
    /** Names the user gave apps ("Kilo" instead of "kilo"); used everywhere Calm shows the app. */
    val customLabels: Map<AppKey, String> = emptyMap(),
    /** Passive daily screen time under the date (needs usage access). */
    val showScreenTime: Boolean = true,
    /** The status bar on the home screen; hidden by default (its icons are pulls). */
    val showStatusBar: Boolean = false,
    /** "Immer dunkel": the evening's colours also by day. */
    val alwaysDark: Boolean = false,
    /** Nachtruhe: from bedtime until wake-up only "always allowed" apps open without the pause. */
    val nightRestEnabled: Boolean = false,
    /** Minutes of the day (0..1439), for Nachtruhe and the lines above the favourites. */
    val bedtimeMinute: Int = DEFAULT_BEDTIME,
    val wakeMinute: Int = DEFAULT_WAKE,
    /** Mornings with times of their own, taken over from Siebenschläfer; empty = none. */
    val freeDays: Set<DayOfWeek> = emptySet(),
    val freeDaysEnabled: Boolean = true,
    val freeBedtimeMinute: Int = DEFAULT_BEDTIME,
    val freeWakeMinute: Int = DEFAULT_WAKE,
    /** Lines above the favourites that are off: switched off, or optional and never switched on. */
    val mutedMoments: Set<Moment> = Moment.Optional,
    /** The night each line was last settled for (see Moments.dayOf); device state, not backed up. */
    val settledMoments: Map<Moment, LocalDate> = emptyMap(),
    /** The next appointment of today under the date (needs calendar access). */
    val showNextEvent: Boolean = true,
    /** Keeps the journal of what is opened when and from where (see Journal). */
    val keepJournal: Boolean = true,
    /** Apps that never get the night pause (alarm, phone, music). */
    val alwaysAllowedPackages: Set<String> = emptySet(),
    /** Length of a focus session started from the tile or the settings. */
    val focusMinutes: Int = DEFAULT_FOCUS_MINUTES,
    /** Curbox focus group that a session also starts; null = Calm alone. */
    val curboxGroupId: String? = null,
    /** Its name, kept for the settings summary without asking Curbox. */
    val curboxGroupName: String? = null,
    /** End of the running focus session (epoch millis); 0 = none. Not part of the backup. */
    val focusUntil: Long = 0L,
    /** Quick Settings tiles the user has added ([TILE_FOCUS], [TILE_HUB]). Not part of the backup. */
    val addedTiles: Set<String> = emptySet(),
) {
    companion object {
        const val DEFAULT_BEDTIME = 23 * 60
        const val DEFAULT_WAKE = 7 * 60
        const val DEFAULT_FOCUS_MINUTES = 30
        val FOCUS_MINUTE_CHOICES = listOf(25, 30, 50, 90)
        const val TILE_FOCUS = "focus"
        const val TILE_HUB = "hub"
    }

    /**
     * Track 2 applies to apps. A web app belongs to the browser's package but is judged on its
     * own: marking the browser distracting must not take Klarheit or Kilo with it.
     */
    fun isDistracting(app: AppKey): Boolean = !app.isShortcut && app.packageName in distractingPackages

    /** The times of the night that ends on [morning]. */
    fun sleepTimesFor(morning: LocalDate): SleepTimes =
        if (freeDaysEnabled && morning.dayOfWeek in freeDays) {
            SleepTimes(freeBedtimeMinute, freeWakeMinute)
        } else {
            SleepTimes(bedtimeMinute, wakeMinute)
        }

    /** These settings with the times of the night around [now], for everything that knows only one pair. */
    fun forNight(now: LocalDateTime): LauncherSettings {
        val times = sleepTimesFor(SleepTimes.morningOf(now))
        return copy(bedtimeMinute = times.bedtimeMinute, wakeMinute = times.wakeMinute)
    }

    /** Apps whose notifications leave the shade for the silent hub. */
    val hubPackages: Set<String> get() = distractingPackages + collectedPackages

    fun swipeTarget(direction: SwipeDirection): AppKey? = when (direction) {
        SwipeDirection.Left -> swipeLeft
        SwipeDirection.Right -> swipeRight
        SwipeDirection.Up, SwipeDirection.Down -> null
    }
}
