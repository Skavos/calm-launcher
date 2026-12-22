package io.github.skavos.calmlauncher.data.rest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NightRestTest {

    private val bed = 23 * 60
    private val wake = 7 * 60

    private fun phase(h: Int, m: Int = 0) = NightRest.phaseAt(h * 60 + m, bed, wake)

    @Test
    fun `phases across midnight`() {
        assertEquals(RestPhase.None, phase(22, 29))
        assertEquals(RestPhase.WindDown, phase(22, 30))
        assertEquals(RestPhase.WindDown, phase(22, 59))
        assertEquals(RestPhase.Night, phase(23, 0))
        assertEquals(RestPhase.Night, phase(0, 0))
        assertEquals(RestPhase.Night, phase(6, 59))
        assertEquals(RestPhase.Morning, phase(7, 0))
        assertEquals(RestPhase.Morning, phase(7, 29))
        assertEquals(RestPhase.None, phase(7, 30))
        assertEquals(RestPhase.None, phase(12, 0))
    }

    @Test
    fun `bedtime after midnight works too`() {
        assertEquals(RestPhase.WindDown, NightRest.phaseAt(0, 30, 8 * 60))
        assertEquals(RestPhase.Night, NightRest.phaseAt(60, 30, 8 * 60))
        assertEquals(RestPhase.None, NightRest.phaseAt(23 * 60, 30, 8 * 60))
    }

    @Test
    fun `equal times mean off`() {
        assertEquals(RestPhase.None, NightRest.phaseAt(0, 420, 420))
    }

    @Test
    fun `minutes until and formatting`() {
        assertEquals(25, NightRest.minutesUntil(22 * 60 + 35, bed))
        assertEquals(8 * 60, NightRest.minutesUntil(bed, wake))
        assertEquals("07:00", NightRest.format(wake))
        assertEquals("23:30", NightRest.format(23 * 60 + 30))
        assertEquals("00:05", NightRest.format(5))
    }

    @Test
    fun `home line counts down, then names the times`() {
        assertNull(NightRest.lineAt(22 * 60 + 35, enabled = false, bedtime = bed, wake = wake))
        assertNull(NightRest.lineAt(12 * 60, enabled = true, bedtime = bed, wake = wake))
        assertEquals(RestLine(RestPhase.WindDown, minutes = 25), NightRest.lineAt(22 * 60 + 35, true, bed, wake))
        assertEquals(RestLine(RestPhase.Night, time = "07:00"), NightRest.lineAt(1 * 60, true, bed, wake))
        assertEquals(RestLine(RestPhase.Morning, time = "07:30"), NightRest.lineAt(7 * 60 + 5, true, bed, wake))
    }
}
