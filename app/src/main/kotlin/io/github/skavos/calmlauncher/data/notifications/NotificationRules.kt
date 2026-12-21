package io.github.skavos.calmlauncher.data.notifications

/** The parts of a posted notification the collection rules look at. */
data class IncomingNotification(
    val packageName: String,
    val category: String?,
    val isOngoing: Boolean,
    val isClearable: Boolean,
    val isGroupSummary: Boolean,
)

/**
 * Which notifications leave the shade for the silent hub. Only apps the user chose (distracting
 * apps plus extra "collected" apps) are touched; everything else stays exactly as the system
 * shows it. Calls, alarms, timers, navigation, media and other ongoing notifications are never
 * touched, even for collected apps.
 */
object NotificationRules {

    /** Notification.CATEGORY_* values that must always reach the user. */
    val PROTECTED_CATEGORIES = setOf("call", "alarm", "reminder", "stopwatch", "navigation", "transport", "sys", "progress")

    enum class Decision {
        /** Not ours to touch. */
        Keep,

        /** Remove from the shade and keep (in RAM) in the hub. */
        Collect,

        /** Remove from the shade without a hub entry (group summaries of collected apps). */
        Dismiss,
    }

    fun decide(notification: IncomingNotification, collected: Set<String>, ownPackage: String): Decision = when {
        notification.packageName == ownPackage -> Decision.Keep
        notification.packageName !in collected -> Decision.Keep
        notification.isOngoing || !notification.isClearable -> Decision.Keep
        notification.category in PROTECTED_CATEGORIES -> Decision.Keep
        notification.isGroupSummary -> Decision.Dismiss
        else -> Decision.Collect
    }
}
