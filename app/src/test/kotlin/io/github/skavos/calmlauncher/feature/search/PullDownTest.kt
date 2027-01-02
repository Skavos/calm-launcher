package io.github.skavos.calmlauncher.feature.search

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import io.github.skavos.calmlauncher.feature.stage.Place
import io.github.skavos.calmlauncher.feature.stage.StageState
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PullDownTest {

    private val stage = StageState(Place.Search)
    private val pullDown = PullDown(stage, travelPx = 800f, onBrowse = {})

    /** The finger moves down; the list takes [byList] of it, the rest is left over. */
    private fun drag(byList: Float, left: Float) =
        pullDown.onPostScroll(Offset(0f, byList), Offset(0f, left), NestedScrollSource.UserInput)

    @Test
    fun `a brisk swipe back to the top only scrolls the list`() = runTest {
        drag(byList = 300f, left = 0f)
        assertEquals(Offset.Zero, drag(byList = 40f, left = 200f))
        assertEquals(Offset.Zero, drag(byList = 0f, left = 300f))
        pullDown.onPreFling(Velocity(0f, 9_000f))
        assertEquals(1f, stage.pull.value, 0.001f)
        assertEquals(Place.Search, stage.place)
    }

    @Test
    fun `the next pull, at the top, closes the search`() = runTest {
        drag(byList = 300f, left = 200f)
        pullDown.onPreFling(Velocity(0f, 9_000f))
        assertEquals(Offset(0f, 300f), drag(byList = 0f, left = 300f))
        assertTrue(stage.pull.value < 0.7f)
        pullDown.onPreFling(Velocity(0f, 3_000f))
        assertEquals(Place.Home, stage.place)
    }

    @Test
    fun `pushing back up keeps the search open`() = runTest {
        drag(byList = 0f, left = 500f)
        assertEquals(Offset(0f, -500f), pullDown.onPreScroll(Offset(0f, -600f), NestedScrollSource.UserInput))
        assertEquals(1f, stage.pull.value, 0.001f)
        pullDown.onPreFling(Velocity.Zero)
        assertEquals(Place.Search, stage.place)
    }
}
