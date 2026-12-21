package io.github.skavos.calmlauncher.data.focus

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CurboxJsonTest {

    @Test
    fun `focus groups are read, sorted and broken entries skipped`() {
        val json = """[{"id":"b","name":"Study","apps":12,"exitable":false},{"name":"no id"},""" +
            """{"id":"a","name":"Arbeit","apps":3,"exitable":true}]"""
        val groups = CurboxJson.groups(json)
        assertEquals(listOf("Arbeit", "Study"), groups.map { it.name })
        assertEquals(false, groups.single { it.id == "b" }.canEndEarly)
        assertTrue(CurboxJson.groups(null).isEmpty())
        assertTrue(CurboxJson.groups("not json").isEmpty())
    }

    @Test
    fun `focus state gives the exact end, zero when idle, null when unusable`() {
        val now = 1_000_000L
        assertEquals(
            1_767_225_600_000L,
            CurboxJson.focusEnd("""{"active":"true","focus_remaining":"24","focus_ends_at":"1767225600000"}""", now),
        )
        assertEquals(0L, CurboxJson.focusEnd("""{"active":"false","focus_remaining":"0","focus_ends_at":"0"}""", now))
        // Older Curbox without the exact end: at least one minute from now.
        assertEquals(now + 60_000L, CurboxJson.focusEnd("""{"active":"true","focus_remaining":"0"}""", now))
        assertNull(CurboxJson.focusEnd(null, now))
        assertNull(CurboxJson.focusEnd("{", now))
    }
}
