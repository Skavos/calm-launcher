package io.github.skavos.calmlauncher.data.settings

import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.moments.Moment
import io.github.skavos.calmlauncher.data.notifications.HubTarget
import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
            alwaysDark = true,
            customLabels = mapOf(camera to "Foto"),
            nightRestEnabled = true,
            bedtimeMinute = 22 * 60 + 30,
            wakeMinute = 6 * 60 + 45,
            alwaysAllowedPackages = setOf("com.spotify.music"),
            freeDays = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY),
            freeDaysEnabled = false,
            freeBedtimeMinute = 23 * 60 + 30,
            freeWakeMinute = 8 * 60,
            mutedMoments = setOf(Moment.CloseDay),
            showNextEvent = false,
            keepJournal = false,
        )

        assertEquals(settings, SettingsBackup.decode(SettingsBackup.encode(settings)))
    }

    @Test
    fun `an optional line that was switched on stays on`() {
        val settings = LauncherSettings(mutedMoments = setOf(Moment.LightsOut))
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
    fun `a backup from before the lines stays readable`() {
        val decoded = SettingsBackup.decode(
            """{"format": "calm-settings", "version": 1, "bedtimeMinute": 1350, "mutedMoments": ["Neues"], "freeDays": [0, 6, 9]}""",
        )
        assertEquals(1350, decoded.bedtimeMinute)
        assertEquals(setOf(Moment.LastNight, Moment.LightsOut), decoded.mutedMoments) // optional since 0.9.0
        assertEquals(setOf(DayOfWeek.SATURDAY), decoded.freeDays)
        assertTrue(decoded.showNextEvent && decoded.keepJournal)
        assertFalse(decoded.alwaysDark)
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
