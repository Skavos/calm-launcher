package io.github.skavos.calmlauncher.data.settings

import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.moments.Moment
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeParseException

/** Ordered list <-> single preference string (string sets would lose the order). */
object SettingsCodec {

    private const val SEPARATOR = "\n"

    fun encodeKeys(keys: List<AppKey>): String = keys.joinToString(SEPARATOR) { it.value }

    fun decodeKeys(encoded: String?): List<AppKey> =
        encoded.orEmpty()
            .split(SEPARATOR)
            .filter { it.isNotBlank() }
            .distinct()
            .map(::AppKey)

    private const val FIELD = "|"

    /** One line per favourite: `favourite|tool|tool`. '|' never occurs in package/class names. */
    fun encodeTools(tools: Map<AppKey, List<AppKey>>): String =
        tools.entries
            .filter { it.value.isNotEmpty() }
            .joinToString(SEPARATOR) { (favorite, list) -> (listOf(favorite) + list).joinToString(FIELD) { it.value } }

    fun decodeTools(encoded: String?): Map<AppKey, List<AppKey>> =
        encoded.orEmpty()
            .split(SEPARATOR)
            .mapNotNull { line ->
                val parts = line.split(FIELD).filter { it.isNotBlank() }
                if (parts.size < 2) null else AppKey(parts.first()) to parts.drop(1).distinct().map(::AppKey)
            }
            .toMap()

    /** One line per renamed app: `key|name`. Keys never contain '|'; the name may. */
    fun encodeLabels(labels: Map<AppKey, String>): String =
        labels.entries
            .mapNotNull { (key, label) -> cleanLabel(label)?.let { "${key.value}$FIELD$it" } }
            .sorted()
            .joinToString(SEPARATOR)

    fun decodeLabels(encoded: String?): Map<AppKey, String> =
        encoded.orEmpty()
            .split(SEPARATOR)
            .mapNotNull { line ->
                val key = line.substringBefore(FIELD, "")
                val label = cleanLabel(line.substringAfter(FIELD, ""))
                if (key.isBlank() || label == null) null else AppKey(key) to label
            }
            .toMap()

    /** Single line, trimmed, at most [MAX_LABEL] characters; null if nothing is left. */
    fun cleanLabel(label: String): String? =
        label.replace(WHITESPACE, " ").trim().take(MAX_LABEL).trim().takeIf(String::isNotEmpty)

    /** Names of lines; unknown ones (from a newer version) are left out. */
    fun decodeMoments(names: Collection<String>): Set<Moment> = names.mapNotNullTo(LinkedHashSet(), ::momentOrNull)

    /**
     * Which lines are off. Optional ones need an explicit yes: in data from before 0.9.0, where
     * [wanted] is missing, they are off.
     */
    fun mutedMoments(muted: Collection<String>, wanted: Collection<String>): Set<Moment> =
        decodeMoments(muted) + (Moment.Optional - decodeMoments(wanted))

    /** The counterpart of [mutedMoments]: optional lines that were switched on. */
    fun wantedMoments(muted: Set<Moment>): Set<String> = (Moment.Optional - muted).mapTo(LinkedHashSet()) { it.name }

    /** One line each: `name|2026-12-26`. */
    fun encodeSettled(settled: Map<Moment, LocalDate>): String =
        settled.entries.joinToString(SEPARATOR) { (moment, day) -> "${moment.name}$FIELD$day" }

    fun decodeSettled(encoded: String?): Map<Moment, LocalDate> =
        encoded.orEmpty()
            .split(SEPARATOR)
            .mapNotNull { line ->
                val moment = momentOrNull(line.substringBefore(FIELD))
                val day = dayOrNull(line.substringAfter(FIELD, ""))
                if (moment == null || day == null) null else moment to day
            }
            .toMap()

    /** Weekdays as 1 (Monday) to 7 (Sunday). */
    fun decodeDays(numbers: Collection<String>): Set<DayOfWeek> =
        numbers.mapNotNull { it.toIntOrNull()?.takeIf { day -> day in 1..7 } }.sorted().mapTo(LinkedHashSet(), DayOfWeek::of)

    private fun momentOrNull(name: String): Moment? = Moment.entries.firstOrNull { it.name == name }

    private fun dayOrNull(text: String): LocalDate? = try {
        LocalDate.parse(text)
    } catch (e: DateTimeParseException) {
        null
    }

    const val MAX_LABEL = 40
    private val WHITESPACE = Regex("\\s+")
}
