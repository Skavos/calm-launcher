package io.github.skavos.calmlauncher.data.gate

import io.github.skavos.calmlauncher.testing.FakeAppsRepository
import io.github.skavos.calmlauncher.testing.app
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GateTest {

    private var clock = 0L
    private val grace = GateGrace(now = { clock }, graceMillis = 1_000)
    private val distracting = setOf("social")

    @Test
    fun `grace lasts exactly the configured time`() {
        grace.allow("social")
        clock = 999
        assertTrue(grace.isAllowed("social"))
        clock = 1_000
        assertFalse(grace.isAllowed("social"))
    }

    @Test
    fun `foreground gate fires only on transitions into distracting apps`() {
        val gate = ForegroundGate({ it in distracting }, grace, isTransient = { it == "systemui" })
        assertFalse(gate.onForeground("maps"))
        assertTrue(gate.onForeground("social"))
        assertFalse(gate.onForeground("social")) // same app, e.g. a dialog
        assertFalse(gate.onForeground("systemui")) // shade pulled down
        assertFalse(gate.onForeground("social")) // back from the shade: still the same app
        assertFalse(gate.onForeground("calm"))
        assertTrue(gate.onForeground("social")) // re-entered from somewhere else
    }

    @Test
    fun `foreground gate respects grace`() {
        val gate = ForegroundGate({ it in distracting }, grace, isTransient = { false })
        grace.allow("social")
        assertFalse(gate.onForeground("social"))
    }

    @Test
    fun `opener gates distracting apps and launches the rest`() {
        val social = app("Social").copy(key = io.github.skavos.calmlauncher.data.apps.AppKey.of("social", "Main", 0))
        val maps = app("Maps")
        val apps = FakeAppsRepository(listOf(social, maps))
        val gated = mutableListOf<String>()
        val opener = GatingAppOpener(apps, { it in distracting }, grace) { gated += it.packageName }

        assertTrue(opener.open(maps.key))
        assertTrue(opener.open(social.key))
        assertEquals(listOf(maps.key), apps.launched)
        assertEquals(listOf("social"), gated)

        grace.allow("social")
        opener.open(social.key)
        assertEquals(listOf(maps.key, social.key), apps.launched)
    }
}
