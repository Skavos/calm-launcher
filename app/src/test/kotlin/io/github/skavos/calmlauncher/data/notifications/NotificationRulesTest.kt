package io.github.skavos.calmlauncher.data.notifications

import io.github.skavos.calmlauncher.data.notifications.NotificationRules.Decision
import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationRulesTest {

    private val collected = setOf("com.video")

    private fun incoming(
        packageName: String = "com.video",
        category: String? = null,
        isOngoing: Boolean = false,
        isClearable: Boolean = true,
        isGroupSummary: Boolean = false,
    ) = IncomingNotification(packageName, category, isOngoing, isClearable, isGroupSummary)

    private fun decide(notification: IncomingNotification) = NotificationRules.decide(notification, collected, "calm")

    @Test
    fun `only collected apps are touched`() {
        assertEquals(Decision.Collect, decide(incoming()))
        assertEquals(Decision.Keep, decide(incoming(packageName = "com.bank")))
        assertEquals(Decision.Keep, NotificationRules.decide(incoming(packageName = "calm"), setOf("calm"), "calm"))
    }

    @Test
    fun `calls, alarms, navigation and ongoing notifications always stay`() {
        listOf("call", "alarm", "navigation", "stopwatch").forEach {
            assertEquals(it, Decision.Keep, decide(incoming(category = it)))
        }
        assertEquals(Decision.Keep, decide(incoming(isOngoing = true)))
        assertEquals(Decision.Keep, decide(incoming(isClearable = false)))
        assertEquals(Decision.Collect, decide(incoming(category = "social")))
    }

    @Test
    fun `group summaries are dismissed without a hub entry`() {
        assertEquals(Decision.Dismiss, decide(incoming(isGroupSummary = true)))
    }
}
