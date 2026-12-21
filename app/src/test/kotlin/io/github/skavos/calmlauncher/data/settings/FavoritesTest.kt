package io.github.skavos.calmlauncher.data.settings

import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.testing.app
import org.junit.Assert.assertEquals
import org.junit.Test

class FavoritesTest {

    private val a = AppKey("a/A#0")
    private val b = AppKey("b/B#0")
    private val c = AppKey("c/C#0")

    @Test
    fun `resolve keeps stored order and skips uninstalled apps`() {
        val maps = app("Karten")
        val notes = app("Notizen")
        val resolved = Favorites.resolve(listOf(notes.key, AppKey("gone/X#0"), maps.key), listOf(maps, notes))
        assertEquals(listOf("Notizen", "Karten"), resolved.map { it.label })
    }

    @Test
    fun `toggle appends and removes`() {
        assertEquals(listOf(a, b), Favorites.toggle(listOf(a), b))
        assertEquals(listOf(b), Favorites.toggle(listOf(a, b), a))
    }

    @Test
    fun `toggle never exceeds the maximum`() {
        val full = (1..Favorites.MAX).map { AppKey("p$it/A#0") }
        assertEquals(full, Favorites.toggle(full, AppKey("extra/A#0")))
    }

    @Test
    fun `move shifts by offset and clamps at the ends`() {
        assertEquals(listOf(b, a, c), Favorites.move(listOf(a, b, c), b, -1))
        assertEquals(listOf(a, c, b), Favorites.move(listOf(a, b, c), b, 1))
        assertEquals(listOf(a, b, c), Favorites.move(listOf(a, b, c), a, -1))
        assertEquals(listOf(a, b, c), Favorites.move(listOf(a, b, c), AppKey("x/X#0"), 1))
    }
}
