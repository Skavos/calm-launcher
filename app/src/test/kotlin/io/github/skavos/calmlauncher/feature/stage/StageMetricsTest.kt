package io.github.skavos.calmlauncher.feature.stage

import io.github.skavos.calmlauncher.data.settings.Favorites
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StageMetricsTest {

    private val phone = StageMetrics(width = 384f, height = 832f, statusBar = 34f, navigationBar = 24f)
    private val small = StageMetrics(width = 360f, height = 640f, statusBar = 24f, navigationBar = 24f)

    @Test
    fun `a favourite keeps its place whatever else is on the home screen`() {
        // Counted from the bottom, and nothing but the favourites themselves goes into it.
        for (metrics in listOf(phone, small)) {
            for (count in 1..Favorites.MAX) {
                assertEquals(metrics.rowTop(0, 1), metrics.rowTop(count - 1, count), 0.01f)
            }
        }
    }

    @Test
    fun `six favourites and a line fit below the horizon, a second line lifts it`() {
        for (metrics in listOf(phone, small)) {
            assertTrue(metrics.lineTop(0, Favorites.MAX) >= metrics.homeHorizon - 0.01f)
            assertEquals(0f, metrics.raiseFor(lines = 1, count = Favorites.MAX), 0.01f)
            assertEquals(StageMetrics.LINE_HEIGHT, metrics.raiseFor(lines = 2, count = Favorites.MAX), 0.01f)
            assertEquals(0f, metrics.raiseFor(lines = 2, count = 4), 0.01f)
        }
    }

    @Test
    fun `rows stay comfortable for a thumb and end above the field`() {
        for (metrics in listOf(phone, small)) {
            assertTrue(metrics.rowHeight >= 48f)
            val lastRowBottom = metrics.rowTop(Favorites.MAX - 1, Favorites.MAX) + metrics.rowHeight
            assertTrue(lastRowBottom <= metrics.fieldTop)
        }
    }

    @Test
    fun `the horizon stands exactly where each place wants it`() {
        fun horizon(pull: Float = 0f, gate: Float = 0f, page: Float = 0f) =
            phone.horizon(pull, gate, menu = 0f, needed = 0f, page = page, raise = 0f, tug = 0f)
        assertEquals(phone.homeHorizon, horizon(), 0.01f)
        assertEquals(phone.searchHorizon, horizon(pull = 1f), 0.01f)
        assertEquals(phone.gateHorizon, horizon(pull = 1f, gate = 1f), 0.01f)
        assertEquals(phone.pageHorizon, horizon(page = 1f), 0.01f)
    }

    @Test
    fun `the keyboard lifts the field by what it covers and no more`() {
        assertEquals(0f, phone.lift(0f), 0.01f)
        assertEquals(0f, phone.lift(20f), 0.01f)
        assertEquals(300f - 24f, phone.lift(300f), 0.01f)
    }
}
