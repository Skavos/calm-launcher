package io.github.skavos.calmlauncher.data.focus

import io.github.skavos.calmlauncher.data.settings.LauncherSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusPlanTest {

    private val night = LauncherSettings(nightRestEnabled = true, bedtimeMinute = 23 * 60, wakeMinute = 7 * 60, focusMinutes = 30)

    @Test
    fun `during the day a session lasts the chosen minutes`() {
        assertEquals(30, FocusPlan.minutesFrom(14 * 60, night))
        assertFalse(FocusPlan.isOvernight(14 * 60, night))
        assertEquals(50, FocusPlan.minutesFrom(14 * 60, night.copy(focusMinutes = 50)))
    }

    @Test
    fun `started in the evening or at night it lasts until the morning half hour is over`() {
        assertTrue(FocusPlan.isOvernight(22 * 60 + 40, night))
        assertEquals(8 * 60 + 50, FocusPlan.minutesFrom(22 * 60 + 40, night)) // 22:40 -> 7:30
        assertEquals(6 * 60 + 30, FocusPlan.minutesFrom(60, night)) // 1:00 -> 7:30
        assertEquals(20, FocusPlan.minutesFrom(7 * 60 + 10, night)) // 7:10 -> 7:30
    }

    @Test
    fun `without nachtruhe the evening is an ordinary session`() {
        val off = night.copy(nightRestEnabled = false)
        assertFalse(FocusPlan.isOvernight(23 * 60 + 30, off))
        assertEquals(30, FocusPlan.minutesFrom(23 * 60 + 30, off))
    }
}
