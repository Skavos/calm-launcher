package io.github.skavos.calmlauncher.feature.search

import io.github.skavos.calmlauncher.testing.app
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchUiStateTest {

    private val apps = listOf(app("Aegis"), app("Bitwarden"), app("Kalender"), app("Kilo"))

    @Test
    fun `empty query lists all apps alphabetically with letter positions`() {
        val state = SearchUiState.from("", apps)
        assertTrue(state.isQueryEmpty)
        assertEquals(listOf("Aegis", "Bitwarden", "Kalender", "Kilo"), state.allApps.map { it.label })
        assertEquals(mapOf('A' to 0, 'B' to 1, 'K' to 2), state.letterPositions)
        assertTrue(state.results.isEmpty())
        assertNull(state.calculation)
    }

    @Test
    fun `typed query ranks results and expressions show a calculation`() {
        assertEquals("Kilo", SearchUiState.from("kil", apps).results.first().label)
        assertEquals("2,5", SearchUiState.from("10/4", apps).calculation)
    }
}
