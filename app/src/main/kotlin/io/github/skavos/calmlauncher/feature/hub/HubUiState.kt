package io.github.skavos.calmlauncher.feature.hub

import androidx.compose.runtime.Immutable
import io.github.skavos.calmlauncher.data.apps.AppEntry
import io.github.skavos.calmlauncher.data.notifications.HubNotification
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import io.github.skavos.calmlauncher.core.AppLocale

@Immutable
data class HubItemUi(
    val key: String,
    val packageName: String,
    val title: String,
    val text: String,
    val time: String,
)

@Immutable
data class HubGroupUi(
    val packageName: String,
    val appLabel: String,
    val items: List<HubItemUi>,
)

/** Grouped by app, the app with the newest notification first. No counts anywhere. */
@Immutable
data class HubUiState(val groups: List<HubGroupUi>, val isLoaded: Boolean) {

    val isEmpty: Boolean get() = groups.isEmpty()

    companion object {
        val Initial = HubUiState(emptyList(), isLoaded = false)

        private val timeOnly = DateTimeFormatter.ofPattern("HH:mm", AppLocale)
        private val dayAndTime = DateTimeFormatter.ofPattern("d. MMM, HH:mm", AppLocale)

        fun from(
            notifications: List<HubNotification>,
            apps: List<AppEntry>,
            now: LocalDateTime,
            zone: ZoneId,
        ): HubUiState {
            val labels = HashMap<String, String>()
            apps.forEach { labels.putIfAbsent(it.key.packageName, it.label) }
            val groups = notifications
                .groupBy { it.packageName } // keeps newest-first order inside and between groups
                .map { (packageName, items) ->
                    HubGroupUi(
                        packageName = packageName,
                        appLabel = labels[packageName] ?: packageName,
                        items = items.map { it.toUi(now, zone) },
                    )
                }
            return HubUiState(groups, isLoaded = true)
        }

        fun formatTime(postedAtMillis: Long, now: LocalDateTime, zone: ZoneId): String {
            val posted = LocalDateTime.ofInstant(Instant.ofEpochMilli(postedAtMillis), zone)
            return when (posted.toLocalDate()) {
                now.toLocalDate() -> timeOnly.format(posted)
                now.toLocalDate().minusDays(1) -> "gestern, " + timeOnly.format(posted)
                else -> dayAndTime.format(posted)
            }
        }

        private fun HubNotification.toUi(now: LocalDateTime, zone: ZoneId) =
            HubItemUi(key, packageName, title, text, formatTime(postedAtMillis, now, zone))
    }
}
