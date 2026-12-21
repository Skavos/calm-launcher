package io.github.skavos.calmlauncher.data.settings

import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.notifications.HubTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsBackupTest {

    private val calendar = AppKey.of("org.calendar", "Main", 0)
    private val tasks = AppKey.of("org.tasks", "Main", 0)
    private val camera = AppKey.of("org.camera", "Main", 10)

    @Test
    fun `round trip keeps every setting`() {
        val settings = LauncherSettings(
            favorites = listOf(tasks, calendar),
            swipeLeft = calendar,
            swipeRight = HubTarget.KEY,
            tools = mapOf(tasks to listOf(camera)),
            distractingPackages = setOf("com.video"),
            collectedPackages = setOf("com.mail"),
            hiddenApps = setOf(camera, AppKey.ofShortcut("org.mozilla.firefox", "klarheit", 0)),
            showScreenTime = false,
            showStatusBar = true,
            customLabels = mapOf(camera to "Foto"),
            nightRestEnabled = true,
            bedtimeMinute = 22 * 60 + 30,
            wakeMinute = 6 * 60 + 45,
            alwaysAllowedPackages = setOf("com.spotify.music"),
        )

        assertEquals(settings, SettingsBackup.decode(SettingsBackup.encode(settings)))
    }

    @Test
    fun `defaults round trip too`() {
        assertEquals(LauncherSettings(), SettingsBackup.decode(SettingsBackup.encode(LauncherSettings())))
    }

    @Test
    fun `other files are rejected`() {
        assertThrows(IllegalArgumentException::class.java) { SettingsBackup.decode("not json") }
        assertThrows(IllegalArgumentException::class.java) { SettingsBackup.decode("""{"favorites": []}""") }
        assertThrows(IllegalArgumentException::class.java) {
            SettingsBackup.decode("""{"format": "calm-settings", "version": 99}""")
        }
    }

    @Test
    fun `unknown fields are ignored and malformed keys dropped`() {
        val decoded = SettingsBackup.decode(
            """
            {"format": "calm-settings", "version": 1, "future": true,
             "favorites": ["org.tasks/Main#0", "garbage", "", "org.tasks/Main#0"],
             "swipeLeft": "nope", "swipeRight": null}
            """.trimIndent(),
        )
        assertEquals(listOf(tasks), decoded.favorites)
        assertEquals(null, decoded.swipeLeft)
        assertEquals(null, decoded.swipeRight)
        assertTrue(decoded.showScreenTime)
    }
}
