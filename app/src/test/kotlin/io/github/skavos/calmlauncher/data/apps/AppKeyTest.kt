package io.github.skavos.calmlauncher.data.apps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    fun `missing serial is null`() {
        assertNull(AppKey("org.example/Main").userSerial)
    }
}
