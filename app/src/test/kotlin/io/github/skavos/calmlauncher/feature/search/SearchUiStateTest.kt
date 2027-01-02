package io.github.skavos.calmlauncher.feature.search

import io.github.skavos.calmlauncher.testing.app
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchUiStateTest {

    private val apps = listOf(app("Aegis"), app("Bitwarden"), app("Kalender"), app("Kilo"))

    @Test
    fun `hidden apps leave the list but are found from the first letter`() {
        val hidden = apps.first { it.label == "Kilo" }.key
        val state = SearchUiState.from("", apps, hiddenApps = setOf(hidden))
        assertTrue(state.allApps.none { it.key == hidden })

        val typed = SearchUiState.from("k", apps, hiddenApps = setOf(hidden))
        val kilo = typed.results.single { it.key == hidden }
        assertTrue(kilo.isHidden)
    }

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

    @Test
    fun `distracting apps are never listed and need a deliberate query`() {
        val distracting = setOf(apps[1].key.packageName) // Bitwarden stands in for a distracting app
        val browse = SearchUiState.from("", apps, distracting)
        assertEquals(listOf("Aegis", "Kalender", "Kilo"), browse.allApps.map { it.label })

        assertTrue(SearchUiState.from("b", apps, distracting).results.isEmpty())
        assertTrue(SearchUiState.from("bi", apps, distracting).results.isEmpty())
        assertTrue(SearchUiState.from("twa", apps, distracting).results.isEmpty()) // substring only
        assertEquals(listOf("Bitwarden"), SearchUiState.from("bit", apps, distracting).results.map { it.label })
        assertTrue(SearchUiState.from("bit", apps, distracting).results.single().isDistracting)
        assertTrue(SearchUiState.from("kil", apps, distracting).results.none { it.isDistracting })
    }

    @Test
    fun `nothing found is said only once every app has been looked up`() {
        val distracting = setOf(apps[1].key.packageName)
        assertFalse(SearchUiState.from("bi", apps, distracting).foundNothing)
        assertFalse(SearchUiState.from("b i", apps, distracting).foundNothing)
        assertFalse(SearchUiState.from("bit", apps, distracting).foundNothing)
        assertTrue(SearchUiState.from("bix", apps, distracting).foundNothing)
        assertFalse(SearchUiState.from("10/4", apps).foundNothing)
        assertFalse(SearchUiState.from("mit", apps).foundNothing)
        assertFalse(SearchUiState.from("", apps).foundNothing)
    }

    @Test
    fun `the notification hub appears only when deliberately typed`() {
        assertFalse(SearchUiState.from("mi", apps).showHubEntry)
        assertTrue(SearchUiState.from("mit", apps).showHubEntry)
        assertTrue(SearchUiState.from("Benach", apps).showHubEntry)
        assertFalse(SearchUiState.from("", apps).showHubEntry)
        assertFalse(SearchUiState.from("kilo", apps).showHubEntry)
    }
}
