package io.github.skavos.calmlauncher.data.notifications

import android.app.ActivityOptions
import android.app.Notification
import android.app.PendingIntent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import io.github.skavos.calmlauncher.CalmApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/**
 * Moves notifications of the user's chosen apps (distracting + collected) out of the shade into
 * the silent hub. Everything stays in RAM (see [NotificationHub]); nothing is persisted.
 */
class CalmNotificationListener : NotificationListenerService() {

    private var scope: CoroutineScope? = null

    private val container get() = (application as CalmApplication).container

    override fun onListenerConnected() {
        super.onListenerConnected()
        val newScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        scope = newScope
        sweep()
        // When the user adds an app to the hub, collect what it already shows.
        newScope.launch { container.hubPackages.drop(1).collect { sweep() } }
    }

    override fun onListenerDisconnected() {
        scope?.cancel()
        scope = null
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn?.let(::handle)
    }

    private fun sweep() {
        val active = try {
            activeNotifications
        } catch (e: SecurityException) {
            null // Access was revoked in the meantime.
        }
        active?.forEach(::handle)
    }

    private fun handle(sbn: StatusBarNotification) {
        val notification = sbn.notification ?: return
        val incoming = IncomingNotification(
            packageName = sbn.packageName,
            category = notification.category,
            isOngoing = sbn.isOngoing,
            isClearable = sbn.isClearable,
            isGroupSummary = notification.flags and Notification.FLAG_GROUP_SUMMARY != 0,
        )
        when (NotificationRules.decide(incoming, container.hubPackages.value, packageName)) {
            NotificationRules.Decision.Keep -> Unit
            NotificationRules.Decision.Dismiss -> cancel(sbn.key)
            NotificationRules.Decision.Collect -> {
                val extras = notification.extras
                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
                val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: extras.getCharSequence(Notification.EXTRA_TEXT))
                    ?.toString()
                    .orEmpty()
                if (title.isNotBlank() || text.isNotBlank()) {
                    container.notificationHub.add(
                        HubNotification(
                            key = sbn.key,
                            packageName = sbn.packageName,
                            title = title.take(MAX_TITLE),
                            text = text.take(MAX_TEXT),
                            postedAtMillis = sbn.postTime,
                        ),
                        open = notification.contentIntent?.let(::opener),
                    )
                }
                cancel(sbn.key)
            }
        }
    }

    private fun cancel(key: String) {
        try {
            cancelNotification(key)
        } catch (e: SecurityException) {
            // Listener no longer bound; the notification simply stays in the shade.
        }
    }

    /** Sent only from a tap in Calm's visible hub, so Calm may start the target activity. */
    private fun opener(intent: PendingIntent): () -> Boolean = {
        @Suppress("DEPRECATION")
        val options = ActivityOptions.makeBasic()
            .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
        try {
            intent.send(applicationContext, 0, null, null, null, null, options.toBundle())
            true
        } catch (e: PendingIntent.CanceledException) {
            false
        }
    }

    override fun onDestroy() {
        scope?.cancel()
        scope = null
        super.onDestroy()
    }

    private companion object {
        const val MAX_TITLE = 120
        const val MAX_TEXT = 400
    }
}
