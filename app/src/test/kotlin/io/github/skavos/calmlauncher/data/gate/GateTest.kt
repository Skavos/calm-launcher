package io.github.skavos.calmlauncher.data.gate

import io.github.skavos.calmlauncher.data.apps.AppKey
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
    fun `every opening is reported once, with its way and whether the pause came up`() {
        val apps = FakeAppsRepository()
        val reports = mutableListOf<Triple<String, OpenedFrom, Boolean>>()
        val opener = GatingAppOpener(
            apps,
            { it == "social" },
            GateGrace(now = { 0L }),
            onOpened = { key, from, paused -> reports += Triple(key.packageName, from, paused) },
        ) {}
        opener.open(AppKey.of("maps", "Main", 0), OpenedFrom.Favorite)
        opener.open(AppKey.of("social", "Main", 0), OpenedFrom.Search)
        opener.open(AppKey.ofShortcut("social", "web", 0), OpenedFrom.Line)
        assertEquals(
            listOf(
                Triple("maps", OpenedFrom.Favorite, false),
                Triple("social", OpenedFrom.Search, true),
                Triple("social", OpenedFrom.Line, false),
            ),
            reports,
        )
    }

    @Test
    fun `an app in use is never paused again, however long the visit`() {
        grace.allow("social")
        clock = 1_000_000
        assertTrue(grace.isAllowed("social"))
    }

    @Test
    fun `the free minutes begin with leaving and last exactly the configured time`() {
        grace.allow("social")
        clock = 50_000
        grace.left("social")
        clock = 50_999
        assertTrue(grace.isAllowed("social"))
        grace.left("social") // a second report, or a visit without "Trotzdem öffnen", prolongs nothing
        clock = 51_000
        assertFalse(grace.isAllowed("social"))
        grace.left("social")
        assertFalse(grace.isAllowed("social"))
    }

    @Test
    fun `calm in front means everything has been left, focus forgets it all`() {
        grace.allow("social")
        grace.allow("video")
        grace.leftAll()
        clock = 999
        assertTrue(grace.isAllowed("social") && grace.isAllowed("video"))
        clock = 1_000
        assertFalse(grace.isAllowed("social") || grace.isAllowed("video"))

        grace.allow("social")
        grace.clear()
        assertFalse(grace.isAllowed("social"))
    }

    @Test
    fun `the service reports leaving, the shade does not count as leaving`() {
        val gate = ForegroundGate({ it in distracting }, grace, isTransient = { it == "systemui" })
        gate.onForeground("calm")
        grace.allow("social")
        assertFalse(gate.onForeground("social"))
        clock = 60_000
        gate.onForeground("systemui")
        assertFalse(gate.onForeground("social"))
        gate.onForeground("maps") // left at 60 s
        clock = 60_999
        assertFalse(gate.onForeground("social"))
        gate.onForeground("maps") // came back in time, but the minutes keep running
        clock = 61_000
        assertTrue(gate.onForeground("social"))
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

        assertTrue(opener.open(maps.key, OpenedFrom.Search))
        assertTrue(opener.open(social.key, OpenedFrom.Search))
        assertEquals(listOf(maps.key), apps.launched)
        assertEquals(listOf("social"), gated)

        grace.allow("social")
        opener.open(social.key, OpenedFrom.Search)
        assertEquals(listOf(maps.key, social.key), apps.launched)
    }

    @Test
    fun `a web app of a distracting browser opens directly, the browser itself still pauses`() {
        val pass = EntryPass(now = { clock }, validMillis = 1_000)
        val apps = FakeAppsRepository()
        val gated = mutableListOf<AppKey>()
        val opener = GatingAppOpener(apps, { it == "browser" }, grace, showGate = { gated += it }, entryPass = pass)
        val gate = ForegroundGate({ it == "browser" }, grace, isTransient = { false }, entryPass = pass)
        val webApp = AppKey.ofShortcut("browser", "klarheit", 0)
        val browser = AppKey.of("browser", "Main", 0)

        gate.onForeground("calm")
        assertTrue(opener.open(webApp, OpenedFrom.Search))
        assertEquals(listOf(webApp), apps.launched)
        assertFalse(gate.onForeground("browser")) // the web app window: let through once

        gate.onForeground("calm")
        assertTrue(gate.onForeground("browser")) // the pass is used up

        opener.open(browser, OpenedFrom.Search)
        assertEquals(listOf(browser), gated)
    }

    @Test
    fun `an unused entry pass expires`() {
        val pass = EntryPass(now = { clock }, validMillis = 1_000)
        pass.allow("browser")
        clock = 1_000
        assertFalse(pass.consume("browser"))
        pass.allow("browser")
        assertFalse(pass.consume("other"))
        assertTrue(pass.consume("browser"))
        assertFalse(pass.consume("browser"))
    }
}
