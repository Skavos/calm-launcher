package io.github.skavos.calmlauncher.feature.stage

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HoldMenuStateTest {

    private val stage = StageState().apply { reducedMotion = true }
    private val menu = HoldMenuState(
        stage,
        object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
        },
    )
    private val picked = mutableListOf<String>()
    private val entries = listOf("Als Favorit", "Ausblenden", "Als ablenkend markieren", "App-Info").map { HoldEntry(it) { picked += it } }

    /** The second row of the list: no room above it, so the entries end up under the finger. */
    private fun openNearTheTop(): Float {
        menu.open("Kamera", order = 1, top = 110f, ceiling = 60f, isFixed = false, entries = entries)
        val finger = 130f
        assertTrue(entries.indices.any { finger in menu.entryTop(it)..menu.entryTop(it) + menu.heightOfEntry })
        return finger
    }

    @Test
    fun `a resting finger picks nothing, even if an entry has moved under it`() {
        val finger = openNearTheTop()
        listOf(0f, 2f, -3f, 6f).forEach { menu.slide(finger + it) }
        assertEquals(-1, menu.hovered)
        menu.letGo()
        assertTrue(menu.isOpen)
        assertEquals(emptyList<String>(), picked)
    }

    @Test
    fun `one movement onto an entry picks it`() {
        val finger = openNearTheTop()
        menu.slide(finger)
        val target = menu.entryTop(0) + menu.heightOfEntry / 2
        menu.slide(target)
        menu.letGo()
        assertFalse(menu.isOpen)
        assertEquals(listOf("Als Favorit"), picked)
    }

    @Test
    fun `sliding back to the row leaves the menu open`() {
        menu.open("Karten", order = 3, top = 630f, ceiling = 60f, isFixed = true, entries = entries)
        menu.slide(655f)
        menu.slide(menu.entryTop(1) + 10f)
        assertEquals(1, menu.hovered)
        menu.slide(655f)
        menu.letGo()
        assertTrue(menu.isOpen)
        assertEquals(emptyList<String>(), picked)
    }
}
