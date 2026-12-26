package io.github.skavos.calmlauncher.data.settings

import androidx.compose.runtime.Immutable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

/** "Licht aus" and "Aufstehen" of one night, in minutes of the day (0..1439). */
@Immutable
data class SleepTimes(val bedtimeMinute: Int, val wakeMinute: Int) {

    fun wakeAt(morning: LocalDate): LocalDateTime = morning.atStartOfDay().plusMinutes(wakeMinute.toLong())

    /** The evening before [morning], or after midnight already on it. */
    fun bedAt(morning: LocalDate): LocalDateTime {
        val day = if (bedtimeMinute >= NOON) morning.minusDays(1) else morning
        return day.atStartOfDay().plusMinutes(bedtimeMinute.toLong())
    }

    companion object {
        private const val NOON = 12 * 60

        /** In the afternoon "today's" night is over and the coming one begins to count. */
        private const val SWITCH_HOUR = 15

        /** A night is named after the morning it ends on. */
        fun morningOf(now: LocalDateTime): LocalDate =
            if (now.hour < SWITCH_HOUR) now.toLocalDate() else now.toLocalDate().plusDays(1)
    }
}

/** Everything a sleep plan needs, taken over as a whole from Siebenschläfer. */
@Immutable
data class SleepPlan(
    val usual: SleepTimes,
    /** Mornings with other times, e.g. Saturday and Sunday. */
    val freeDays: Set<DayOfWeek> = emptySet(),
    val free: SleepTimes = usual,
)

/** `calm://zeiten?licht=22:45&auf=07:00&frei=6,7&licht_frei=23:45&auf_frei=08:00` */
object SleepPlanLink {
    private val TIME = Regex("""([01]?\d|2[0-3]):([0-5]\d)""")

    /** Null unless every part makes sense: a link can come from any page. */
    fun parse(parameter: (String) -> String?): SleepPlan? {
        val usual = times(parameter("licht"), parameter("auf")) ?: return null
        val days = parameter("frei").orEmpty().split(',').filter { it.isNotBlank() }
            .map { part -> part.trim().toIntOrNull()?.takeIf { it in 1..7 } ?: return null }
            .mapTo(sortedSetOf(), DayOfWeek::of)
        if (days.isEmpty()) return SleepPlan(usual)
        val free = times(parameter("licht_frei"), parameter("auf_frei")) ?: return null
        return SleepPlan(usual, days, free)
    }

    private fun times(bedtime: String?, wake: String?): SleepTimes? {
        val bed = minute(bedtime) ?: return null
        val up = minute(wake) ?: return null
        return if (bed == up) null else SleepTimes(bed, up)
    }

    private fun minute(text: String?): Int? =
        text?.let(TIME::matchEntire)?.destructured?.let { (hour, minute) -> hour.toInt() * 60 + minute.toInt() }
}
