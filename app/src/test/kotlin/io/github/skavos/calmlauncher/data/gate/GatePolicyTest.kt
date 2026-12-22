package io.github.skavos.calmlauncher.data.gate

import io.github.skavos.calmlauncher.data.settings.LauncherSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GatePolicyTest {

    private val settings = LauncherSettings(
        distractingPackages = setOf("video"),
        nightRestEnabled = true,
        bedtimeMinute = 23 * 60,
        wakeMinute = 7 * 60,
        alwaysAllowedPackages = setOf("music"),
    )
    private val essential = { pkg: String -> pkg == "phone" }

    private fun reason(pkg: String, h: Int, m: Int = 0, s: LauncherSettings = settings) =
        GatePolicy.reasonFor(pkg, s, h * 60 + m, essential)

    @Test
    fun `daytime pauses only distracting apps`() {
        assertEquals(GateReason.Distracting, reason("video", 12))
        assertNull(reason("mail", 12))
        assertNull(reason("mail", 22, 45)) // wind-down is only a line on the home screen
    }

    @Test
    fun `at night everything pauses except allowed and essential apps`() {
        assertEquals(GateReason.Night, reason("mail", 23, 30))
        assertEquals(GateReason.Night, reason("video", 2))
        assertNull(reason("music", 2))
        assertNull(reason("phone", 2))
    }

    @Test
    fun `first half hour after waking says get up first`() {
        assertEquals(GateReason.Morning, reason("mail", 7, 10))
        assertNull(reason("mail", 7, 30))
    }

    @Test
    fun `switched off means daytime rules all night`() {
        assertNull(reason("mail", 2, s = settings.copy(nightRestEnabled = false)))
        assertEquals(GateReason.Distracting, reason("video", 2, s = settings.copy(nightRestEnabled = false)))
    }

    @Test
    fun `the pause names wake-up at night and the end of the morning half hour`() {
        assertEquals("07:00", GatePolicy.untilFor(GateReason.Night, settings))
        assertEquals("07:30", GatePolicy.untilFor(GateReason.Morning, settings))
        assertNull(GatePolicy.untilFor(GateReason.Distracting, settings))
    }

    @Test
    fun `during focus distracting apps get the focus pause, others keep their rule`() {
        val focus = { pkg: String, h: Int -> GatePolicy.reasonFor(pkg, settings, h * 60, essential, focusActive = true) }
        assertEquals(GateReason.Focus, focus("video", 14))
        assertEquals(GateReason.Focus, focus("video", 2))
        assertNull(focus("mail", 14))
        assertEquals(GateReason.Night, focus("mail", 2))
        assertEquals("14:30", GatePolicy.untilFor(GateReason.Focus, settings, 14 * 60 + 30))
    }
}
