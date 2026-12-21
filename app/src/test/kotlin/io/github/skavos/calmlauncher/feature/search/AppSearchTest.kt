package io.github.skavos.calmlauncher.feature.search

import io.github.skavos.calmlauncher.testing.app
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSearchTest {

    private val apps = listOf(
        "Aegis", "Bitwarden", "DB Navigator", "Eigene Dateien", "Kalender", "Kilo", "Klarheit",
        "PayByPhone", "PayPal", "Tankerkönig²", "Taschenrechner", "Telefon", "Trade Republic", "WhatsApp",
    ).map { app(it) }

    private fun labels(query: String) = AppSearch.search(query, apps).map { it.label }

    @Test
    fun `empty query returns nothing`() {
        assertEquals(emptyList<String>(), labels(""))
        assertEquals(emptyList<String>(), labels("   "))
    }

    @Test
    fun `prefix matches come first in alphabetical order`() {
        assertEquals(listOf("Kalender", "Kilo", "Klarheit"), labels("k").take(3))
        assertEquals("Kilo", labels("kil").first())
    }

    @Test
    fun `initials match multi-word and camelCase labels`() {
        assertEquals("DB Navigator", labels("dbn").first())
        assertEquals("Trade Republic", labels("tr").first())
        assertEquals("PayByPhone", labels("pbp").first())
    }

    @Test
    fun `word prefix finds the second word`() {
        assertEquals("Trade Republic", labels("rep").first())
        assertEquals("Eigene Dateien", labels("dat").first())
    }

    @Test
    fun `diacritics and case are ignored`() {
        assertEquals("Tankerkönig²", labels("TANKERKONIG").first())
        assertEquals("Tankerkönig²", labels("könig").first())
    }

    @Test
    fun `exact match beats prefix`() {
        assertEquals("Kilo", AppSearch.search("kilo", listOf(app("Kilometer"), app("Kilo"))).first().label)
    }

    @Test
    fun `subsequence needs at least three characters`() {
        assertTrue("WhatsApp" in labels("wtsp"))
        assertNull(AppSearch.score("wa", "Bxwxa"))
    }

    @Test
    fun `results are deterministic`() {
        assertEquals(labels("a"), labels("a"))
    }
}
