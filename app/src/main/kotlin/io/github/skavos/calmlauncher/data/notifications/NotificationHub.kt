package io.github.skavos.calmlauncher.data.notifications

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@Immutable
data class HubNotification(
    /** StatusBarNotification key: a re-posted notification replaces its earlier version. */
    val key: String,
    val packageName: String,
    val title: String,
    val text: String,
    val postedAtMillis: Long,
)

/**
 * The silent notification hub. **RAM only** (CLAUDE.md): never written to disk, DataStore or a
 * database; a reboot or process death empties it. Newest first, capped at [capacity].
 */
class NotificationHub(private val capacity: Int = DEFAULT_CAPACITY) {

    private class Entry(val notification: HubNotification, val open: (() -> Boolean)?)

    private val entries = MutableStateFlow<List<Entry>>(emptyList())

    /** What the last remove/clear took away, for one "Rückgängig". RAM only, like the rest. */
    private var lastRemoved: List<Entry> = emptyList()
    private val _notifications = MutableStateFlow<List<HubNotification>>(emptyList())
    val notifications: StateFlow<List<HubNotification>> = _notifications.asStateFlow()

    /** [open] performs the notification's own tap action (if any); kept out of the UI model. */
    fun add(notification: HubNotification, open: (() -> Boolean)? = null) = edit { current ->
        (listOf(Entry(notification, open)) + current.filterNot { it.notification.key == notification.key })
            .sortedByDescending { it.notification.postedAtMillis }
            .take(capacity)
    }

    fun remove(key: String) = removeWhere { it.notification.key == key }

    fun clearPackage(packageName: String) = removeWhere { it.notification.packageName == packageName }

    fun clear() = removeWhere { true }

    /**
     * Brings back what the last [remove], [clearPackage] or [clear] took away. A notification
     * that was posted again in the meantime keeps its newer version. Returns whether anything
     * came back; a second call does nothing.
     */
    @Synchronized
    fun undoLastRemoval(): Boolean {
        val restore = lastRemoved
        lastRemoved = emptyList()
        if (restore.isEmpty()) return false
        edit { current ->
            val present = current.map { it.notification.key }.toSet()
            (current + restore.filterNot { it.notification.key in present })
                .sortedByDescending { it.notification.postedAtMillis }
                .take(capacity)
        }
        return true
    }

    @Synchronized
    private fun removeWhere(predicate: (Entry) -> Boolean) {
        val removed = entries.value.filter(predicate)
        if (removed.isEmpty()) return
        lastRemoved = removed
        edit { current -> current.filterNot(predicate) }
    }

    /** Removes the entry and returns its tap action, if it had one. */
    fun take(key: String): (() -> Boolean)? {
        var action: (() -> Boolean)? = null
        edit { current ->
            action = current.firstOrNull { it.notification.key == key }?.open
            current.filterNot { it.notification.key == key }
        }
        return action
    }

    @Synchronized
    private fun edit(transform: (List<Entry>) -> List<Entry>) {
        entries.update(transform)
        _notifications.value = entries.value.map { it.notification }
    }

    companion object {
        const val DEFAULT_CAPACITY = 200
    }
}
