package io.github.skavos.calmlauncher.feature.stage

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.skavos.calmlauncher.core.designsystem.PRESS_ALPHA
import io.github.skavos.calmlauncher.core.designsystem.Dimens
import io.github.skavos.calmlauncher.core.designsystem.Scenery
import io.github.skavos.calmlauncher.core.designsystem.StageText
import kotlin.math.abs

/** One thing a long press offers. */
@Immutable
class HoldEntry(
    val text: String,
    /** Smaller and muted: managing instead of opening. */
    val isRare: Boolean = false,
    /** False: it only explains ("Favoriten sind voll"). */
    val isEnabled: Boolean = true,
    /** Leads to further entries in the same place instead of closing. */
    val staysOpen: Boolean = false,
    val onPick: () -> Unit,
)

/**
 * The long-press menu: entries rise above the pressed row, which stays where it is. One
 * movement is enough (press, slide to an entry, let go); letting go on the row leaves the menu
 * open for a second tap. The first entry lies right above the thumb.
 */
@Stable
class HoldMenuState(private val stage: StageState, private val haptics: HapticFeedback) {

    var isOpen by mutableStateOf(false)
        private set

    /** The pressed row stays bright while all others step back, also while the menu closes. */
    private var row by mutableStateOf<Any?>(null)
    private var order by mutableIntStateOf(0)
    var entries by mutableStateOf<List<HoldEntry>>(emptyList())
        private set

    /** The entry under the finger, or -1. */
    var hovered by mutableIntStateOf(-1)
        private set

    /** Top edge of the pressed row in dp. */
    private var rowTop by mutableFloatStateOf(0f)

    /** Entries must not go higher than this. */
    private var ceiling = 0f
    private var fixedRow = true

    /** Where the finger rested when the menu opened; NaN until it reports for the first time. */
    private var restingAt = Float.NaN
    private var isSliding = false

    /** The horizon makes room at home. */
    var neededHorizon by mutableFloatStateOf(Float.MAX_VALUE)
        private set

    private var entryHeight by mutableFloatStateOf(StageMetrics.ENTRY_HEIGHT)

    /** In a list the whole group glides down if there is not enough room above it. */
    val shift: Float get() = stage.menu.value * fullShift
    private val fullShift: Float
        get() = if (fixedRow) 0f else (ceiling + GAP + entries.size * entryHeight - rowTop).coerceAtLeast(0f)

    /** [order] counts downwards, [top] is in dp. At home the row never moves ([isFixed]) and the horizon rises instead. */
    fun open(row: Any, order: Int, top: Float, ceiling: Float, isFixed: Boolean, entries: List<HoldEntry>) {
        if (entries.isEmpty()) return
        isOpen = true
        this.row = row
        this.order = order
        this.entries = entries
        this.ceiling = ceiling
        rowTop = top
        fixedRow = isFixed
        hovered = -1
        restingAt = Float.NaN
        isSliding = false
        entryHeight = heightFor(entries.size)
        neededHorizon = if (isFixed) top - entries.size * entryHeight - GAP else Float.MAX_VALUE
        stage.swap.snap(1f)
        stage.go(stage.menu, 1f)
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    /** "Bearbeiten": other entries at the same place. */
    fun replace(entries: List<HoldEntry>) {
        this.entries = entries
        hovered = -1
        entryHeight = heightFor(entries.size)
        if (fixedRow) neededHorizon = minOf(neededHorizon, rowTop - entries.size * entryHeight - GAP)
        stage.swap.snap(0f)
        stage.go(stage.swap, 1f)
    }

    private fun heightFor(count: Int): Float {
        if (!fixedRow) return StageMetrics.ENTRY_HEIGHT
        return ((rowTop - ceiling - GAP) / count).coerceIn(SMALLEST_ENTRY, StageMetrics.ENTRY_HEIGHT)
    }

    fun entryTop(index: Int): Float = rowTop + shift - (index + 1) * entryHeight

    val heightOfEntry: Float get() = entryHeight

    /**
     * The finger that opened the menu is at [y] (dp) and has not been lifted yet. No finger rests
     * perfectly still, and in a list the entries may glide under it: only a clear movement counts,
     * otherwise letting go would pick something nobody aimed at.
     */
    fun slide(y: Float) {
        if (restingAt.isNaN()) restingAt = y
        if (!isSliding && abs(y - restingAt) < RESTING) return
        isSliding = true
        val index = entries.indices.firstOrNull { y in entryTop(it)..(entryTop(it) + entryHeight) && entries[it].isEnabled } ?: -1
        if (index == hovered) return
        hovered = index
        if (index >= 0) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }

    /** That finger is lifted: on an entry it chooses, elsewhere the menu stays for a tap. */
    fun letGo() {
        val entry = entries.getOrNull(hovered)
        hovered = -1
        if (entry != null) pick(entry)
    }

    fun pick(entry: HoldEntry) {
        if (!entry.isEnabled) return
        if (!entry.staysOpen) close()
        entry.onPick()
    }

    fun close() {
        if (!isOpen) return
        isOpen = false
        hovered = -1
        stage.go(stage.menu, 0f)
    }

    /** How visible a row is: those above make way for the entries, those below step back. */
    fun dim(row: Any, order: Int): Float {
        val open = stage.menu.value.coerceIn(0f, 1f)
        return when {
            this.row == row -> 1f
            order < this.order -> 1f - open
            else -> 1f - DIM * open
        }
    }

    private companion object {
        const val GAP = 16f
        const val RESTING = 12f
        const val SMALLEST_ENTRY = 44f
        const val DIM = 0.72f
    }
}

/** The entries; only composed while there are any. */
@Composable
internal fun HoldMenuLayer(menu: HoldMenuState, scene: StageScene, colors: Scenery, modifier: Modifier = Modifier) {
    val stage = scene.stage
    Box(
        modifier
            .fillMaxSize()
            .clipToBounds()
            // Anywhere else closes. Not while it is fading out: then the row below is meant.
            .then(if (menu.isOpen) Modifier.pointerInput(menu) { detectTapGestures { menu.close() } } else Modifier),
    ) {
        menu.entries.forEachIndexed { index, entry ->
            val light = rememberPressLight()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(menu.heightOfEntry.dp)
                    .graphicsLayer {
                        val shown = minOf(stage.menu.value, stage.swap.value)
                        translationY = (menu.entryTop(index) + (1 - shown) * (14 + 12 * index)).dp.toPx()
                        alpha = shown.coerceIn(0f, 1f)
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                    }
                    .drawBehind {
                        val bright = if (menu.hovered == index) 1f else light.brightness
                        if (bright > 0f) drawRect(Color.White, alpha = PRESS_ALPHA * bright)
                    }
                    .then(
                        if (menu.isOpen && entry.isEnabled) Modifier.pressable(light, onTap = { menu.pick(entry) }) else Modifier,
                    )
                    .padding(start = ENTRY_INSET, end = Dimens.EdgeMargin),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = entry.text,
                    style = if (entry.isRare) StageText.RareEntry else StageText.Entry,
                    color = Color(if (entry.isRare) colors.onSeaMuted else colors.onSea),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private val ENTRY_INSET = 52.dp
