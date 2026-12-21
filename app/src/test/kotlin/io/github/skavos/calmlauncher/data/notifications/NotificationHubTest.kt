package io.github.skavos.calmlauncher.data.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationHubTest {

    private fun n(key: String, at: Long, pkg: String = "com.video") = HubNotification(key, pkg, "t$key", "", at)

    @Test
    fun `newest first and re-posts replace by key`() {
        val hub = NotificationHub()
        hub.add(n("a", 1))
        hub.add(n("b", 3))
        hub.add(n("a", 5))

        assertEquals(listOf("a", "b"), hub.notifications.value.map { it.key })
        assertEquals(5L, hub.notifications.value.first().postedAtMillis)
    }

    @Test
    fun `capacity drops the oldest`() {
        val hub = NotificationHub(capacity = 2)
        hub.add(n("a", 1))
        hub.add(n("b", 2))
        hub.add(n("c", 3))

        assertEquals(listOf("c", "b"), hub.notifications.value.map { it.key })
    }

    @Test
    fun `take removes the entry and hands out its action once`() {
        val hub = NotificationHub()
        var opened = false
        hub.add(n("a", 1)) { opened = true; true }

        val action = hub.take("a")
        assertTrue(hub.notifications.value.isEmpty())
        assertTrue(action!!.invoke())
        assertTrue(opened)
        assertNull(hub.take("a"))
    }

    @Test
    fun `clearing per app and entirely`() {
        val hub = NotificationHub()
        hub.add(n("a", 1, pkg = "x"))
        hub.add(n("b", 2, pkg = "y"))

        hub.clearPackage("x")
        assertEquals(listOf("b"), hub.notifications.value.map { it.key })

        hub.clear()
        assertTrue(hub.notifications.value.isEmpty())
    }
}
