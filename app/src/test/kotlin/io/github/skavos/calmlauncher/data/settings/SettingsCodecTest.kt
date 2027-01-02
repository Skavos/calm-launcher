package io.github.skavos.calmlauncher.data.settings

import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.moments.Moment
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsCodecTest {

    @Test
    fun `ordered keys round-trip`() {
        val keys = listOf(AppKey("b/B#0"), AppKey("a/A#0"), AppKey("c/C#10"))
        assertEquals(keys, SettingsCodec.decodeKeys(SettingsCodec.encodeKeys(keys)))
    }

    @Test
    fun `missing or blank values decode to an empty list`() {
        assertEquals(emptyList<AppKey>(), SettingsCodec.decodeKeys(null))
        assertEquals(emptyList<AppKey>(), SettingsCodec.decodeKeys(""))
    }

    @Test
    fun `duplicates are dropped`() {
        assertEquals(listOf(AppKey("a/A#0")), SettingsCodec.decodeKeys("a/A#0\na/A#0"))
    }

    @Test
    fun `tools round-trip and empty lists are dropped`() {
        val maps = AppKey("maps/M#0")
        val tools = mapOf(
            maps to listOf(AppKey("mvg/A#0"), AppKey("parking/P#0")),
            AppKey("notes/N#0") to emptyList(),
        )
        assertEquals(mapOf(maps to tools.getValue(maps)), SettingsCodec.decodeTools(SettingsCodec.encodeTools(tools)))
        assertEquals(emptyMap<AppKey, List<AppKey>>(), SettingsCodec.decodeTools(null))
    }

    @Test
    fun `custom labels round-trip, even with the separator in the name`() {
        val labels = mapOf(AppKey("a/A#0") to "Kilo", AppKey("b/B#10") to "Mail | Arbeit")
        assertEquals(labels, SettingsCodec.decodeLabels(SettingsCodec.encodeLabels(labels)))
    }

    @Test
    fun `labels are cleaned to one trimmed line and blanks are dropped`() {
        assertEquals("Kilo App", SettingsCodec.cleanLabel("  Kilo\n  App "))
        assertEquals(null, SettingsCodec.cleanLabel("   "))
        assertEquals(SettingsCodec.MAX_LABEL, SettingsCodec.cleanLabel("x".repeat(100))!!.length)
        assertEquals(emptyMap<AppKey, String>(), SettingsCodec.decodeLabels(SettingsCodec.encodeLabels(mapOf(AppKey("a/A#0") to " "))))
        assertEquals(emptyMap<AppKey, String>(), SettingsCodec.decodeLabels(null))
    }

    @Test
    fun `optional lines are off until wanted, whatever was stored before`() {
        val all = Moment.entries.toSet()
        assertEquals(setOf(Moment.LastNight, Moment.LightsOut), SettingsCodec.mutedMoments(emptyList(), emptyList()))
        assertEquals(all, SettingsCodec.mutedMoments(listOf("CloseDay"), emptyList()))
        assertEquals(setOf(Moment.LastNight), SettingsCodec.mutedMoments(emptyList(), listOf("LightsOut", "Neues")))
        for (muted in listOf(emptySet(), setOf(Moment.CloseDay), setOf(Moment.LastNight), all)) {
            assertEquals(muted, SettingsCodec.mutedMoments(muted.map { it.name }, SettingsCodec.wantedMoments(muted)))
        }
    }

    @Test
    fun `settled lines round-trip and garbage is dropped`() {
        val settled = mapOf(Moment.LastNight to LocalDate.of(2026, 12, 21), Moment.LightsOut to LocalDate.of(2026, 12, 22))
        assertEquals(settled, SettingsCodec.decodeSettled(SettingsCodec.encodeSettled(settled)))
        assertEquals(emptyMap<Moment, LocalDate>(), SettingsCodec.decodeSettled("LastNight|gestern\nNeu|2026-12-21\n"))
        assertEquals(emptyMap<Moment, LocalDate>(), SettingsCodec.decodeSettled(null))
    }
}
