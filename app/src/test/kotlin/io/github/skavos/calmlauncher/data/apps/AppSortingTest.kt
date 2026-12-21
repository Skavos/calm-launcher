package io.github.skavos.calmlauncher.data.apps

import io.github.skavos.calmlauncher.testing.app
import org.junit.Assert.assertEquals
import org.junit.Test

class AppSortingTest {

    @Test
    fun `sorts case-insensitively with umlauts next to their base letter`() {
        val sorted = AppSorting.byLabel(listOf(app("zoom"), app("Banking"), app("apple"), app("Äpfel")))
        assertEquals(listOf("Äpfel", "apple", "Banking", "zoom"), sorted.map { it.label })
    }

    @Test
    fun `identical labels keep a deterministic order`() {
        val personal = app("Mail")
        val work = app("Mail", isWorkProfile = true)
        assertEquals(AppSorting.byLabel(listOf(work, personal)), AppSorting.byLabel(listOf(personal, work)))
    }
}
