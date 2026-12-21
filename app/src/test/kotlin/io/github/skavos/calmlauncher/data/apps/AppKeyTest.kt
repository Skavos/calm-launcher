package io.github.skavos.calmlauncher.data.apps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppKeyTest {

    @Test
    fun `parts round-trip`() {
        val key = AppKey.of("org.example", "org.example.ui.MainActivity", 10)
        assertEquals("org.example", key.packageName)
        assertEquals("org.example.ui.MainActivity", key.activityName)
        assertEquals(10L, key.userSerial)
    }

    @Test
    fun `pinned shortcuts are told apart from apps`() {
        val web = AppKey.ofShortcut("org.mozilla.firefox", "pwa-klarheit:42", 0)
        assertEquals("org.mozilla.firefox", web.packageName)
        assertEquals("pwa-klarheit:42", web.shortcutId)
        assertEquals(0L, web.userSerial)
        assertTrue(web.isShortcut)

        val app = AppKey.of("org.mozilla.firefox", "org.mozilla.fenix.HomeActivity", 0)
        assertFalse(app.isShortcut)
        assertNull(app.shortcutId)
    }

    @Test
    fun `missing serial is null`() {
        assertNull(AppKey("org.example/Main").userSerial)
    }
}
