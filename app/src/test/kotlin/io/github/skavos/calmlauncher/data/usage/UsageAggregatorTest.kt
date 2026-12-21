package io.github.skavos.calmlauncher.data.usage

import io.github.skavos.calmlauncher.data.usage.UsageEventLite.Type.Paused
import io.github.skavos.calmlauncher.data.usage.UsageEventLite.Type.Resumed
import io.github.skavos.calmlauncher.data.usage.UsageEventLite.Type.ScreenOff
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class UsageAggregatorTest {

    private fun e(pkg: String, type: UsageEventLite.Type, t: Long, cls: String = "Main") =
        UsageEventLite(pkg, "$pkg.$cls", type, t)

    @Test
    fun `sums resumed-to-paused intervals per package`() {
        val events = listOf(
            e("video", Resumed, 100), e("video", Paused, 400),
            e("maps", Resumed, 400), e("maps", Paused, 500),
            e("video", Resumed, 600), e("video", Paused, 700),
        )
        assertEquals(mapOf("video" to 400L, "maps" to 100L), UsageAggregator.foregroundMillis(events, 0, 1_000))
    }

    @Test
    fun `activity hand-over inside one app is not double counted`() {
        val events = listOf(
            e("social", Resumed, 0, "Feed"),
            e("social", Resumed, 100, "Story"),
            e("social", Paused, 120, "Feed"),
            e("social", Paused, 300, "Story"),
        )
        assertEquals(mapOf("social" to 300L), UsageAggregator.foregroundMillis(events, 0, 1_000))
    }

    @Test
    fun `screen off closes intervals and open intervals end at the query end`() {
        val events = listOf(
            e("social", Resumed, 0), UsageEventLite("", "", ScreenOff, 50),
            e("maps", Resumed, 900),
        )
        assertEquals(mapOf("social" to 50L, "maps" to 100L), UsageAggregator.foregroundMillis(events, 0, 1_000))
    }

    @Test
    fun `intervals are clipped to the window and excluded packages dropped`() {
        val events = listOf(e("calm", Resumed, 0), e("calm", Paused, 500), e("news", Resumed, -100), e("news", Paused, 100))
        assertEquals(mapOf("news" to 100L), UsageAggregator.foregroundMillis(events, 0, 1_000, excluded = setOf("calm")))
    }

    @Test
    fun `empty result for the same day never overwrites a known value`() {
        val today = LocalDate.of(2026, 12, 21)
        val known = UsageSnapshot(today, mapOf("video" to 60_000L))
        assertSame(known, UsageSnapshot.merge(known, UsageSnapshot(today, emptyMap())))
        val tomorrow = UsageSnapshot(today.plusDays(1), emptyMap())
        assertSame(tomorrow, UsageSnapshot.merge(known, tomorrow))
        val fresh = UsageSnapshot(today, mapOf("video" to 90_000L))
        assertSame(fresh, UsageSnapshot.merge(known, fresh))
    }
}
