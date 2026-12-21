package io.github.skavos.calmlauncher.data.settings

import io.github.skavos.calmlauncher.data.apps.AppKey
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
}
