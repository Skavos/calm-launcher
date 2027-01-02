package io.github.skavos.calmlauncher.feature.stage

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.skavos.calmlauncher.core.motion.mix
import io.github.skavos.calmlauncher.data.settings.Favorites

/**
 * Every place on the stage, in dp, drawn on 384 x 832 (Galaxy S24 FE) and fitted to other heights.
 *
 * The favourites hang on the bottom edge and nothing above them can push them: an appointment, a
 * running focus or a line for now never moves an app to another finger position.
 */
@Immutable
data class StageMetrics(
    val width: Float,
    val height: Float,
    val statusBar: Float = 0f,
    val navigationBar: Float = 0f,
) {
    /** A phone lying on its side; only the pause is ever shown like that. */
    val isFlat = height < 500f

    val rowHeight = (58f * height / 832f).coerceIn(48f, 58f)

    /** The search field at rest, with room for the navigation bar below it. */
    private val fieldBottom = maxOf(22f, navigationBar)
    val fieldTop = height - fieldBottom - FIELD_HEIGHT
    private val rowsBottom = fieldTop - 6f

    /** Room for six favourites and one line, whether or not they are all there. */
    val homeHorizon = rowsBottom - Favorites.MAX * rowHeight - LINE_HEIGHT

    /** What stands in the sky shrinks with it on smaller screens. */
    val skyScale = (homeHorizon / 344f).coerceIn(0.5f, 1.12f)

    /** While searching only a strip of sky with the time is left. */
    val searchHorizon = 64f
    val gateHorizon = height * 452f / 832f
    val gateScale = (gateHorizon / 452f).coerceIn(0.4f, 1.12f)

    /** Settings and collected notifications: the title stands in the sky, the rest in the sea. */
    val pageHorizon = statusBar + 72f

    /** The way of the finger from home to search. */
    val travel = maxOf(homeHorizon - searchHorizon, 120f)

    fun rowTop(index: Int, count: Int) = rowsBottom - (count - index) * rowHeight

    /** How much sky a second line for now costs; only with six favourites there is no room left for it. */
    fun raiseFor(lines: Int, count: Int) = (homeHorizon - lineTop(lines - 1, count)).coerceAtLeast(0f).takeIf { lines > 0 } ?: 0f

    fun lineTop(line: Int, count: Int) = rowTop(0, count) - LINE_HEIGHT * (line + 1)

    /** Height of the keyboard that really lifts the field. */
    fun lift(keyboard: Float) = (keyboard - fieldBottom).coerceAtLeast(0f)

    val exitHeight = if (isFlat) 72f else maxOf(96f, 74f + navigationBar)
    val exitTop = height - exitHeight
    val labelTop = gateHorizon + if (isFlat) 12f else 30f
    val throughTop = if (isFlat) labelTop - 8f else exitTop - 72f

    /**
     * Where sky and sea meet. All movements share this one line: [pull] home to search, [menu] with
     * the height it [needed], [page] and [gate], each from wherever the line is at that moment.
     */
    fun horizon(pull: Float, gate: Float, menu: Float, needed: Float, page: Float, raise: Float, tug: Float): Float {
        val rest = homeHorizon - raise
        var y = mix(rest, searchHorizon, pull) + tug
        y = mix(y, minOf(rest, needed), menu * (1 - pull))
        y = mix(y, pageHorizon, page)
        return mix(y, gateHorizon, gate)
    }

    companion object {
        const val FIELD_HEIGHT = 56f
        const val LINE_HEIGHT = 56f
        const val ENTRY_HEIGHT = 52f
    }
}

/** For pages, which stand in the same picture as home. */
val LocalStageMetrics = staticCompositionLocalOf { StageMetrics(width = 384f, height = 832f, statusBar = 24f, navigationBar = 24f) }
