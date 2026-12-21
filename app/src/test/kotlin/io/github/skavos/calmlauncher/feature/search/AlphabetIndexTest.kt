package io.github.skavos.calmlauncher.feature.search

import org.junit.Assert.assertEquals
import org.junit.Test

class AlphabetIndexTest {

    @Test
    fun `letters ignore case and umlauts, other characters go to hash`() {
        assertEquals('A', AlphabetIndex.letterOf("aegis"))
        assertEquals('O', AlphabetIndex.letterOf("Öffi"))
        assertEquals('#', AlphabetIndex.letterOf("1Password"))
        assertEquals('#', AlphabetIndex.letterOf(""))
    }

    @Test
    fun `first positions point at the first entry per letter`() {
        val positions = AlphabetIndex.firstPositions(listOf("Aegis", "Äpfel", "Bitwarden", "Kalender", "Kilo"))
        assertEquals(mapOf('A' to 0, 'B' to 2, 'K' to 3), positions)
    }
}
