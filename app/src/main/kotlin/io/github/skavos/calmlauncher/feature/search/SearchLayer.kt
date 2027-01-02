package io.github.skavos.calmlauncher.feature.search

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import io.github.skavos.calmlauncher.R
import io.github.skavos.calmlauncher.core.designsystem.Dimens
import io.github.skavos.calmlauncher.core.designsystem.Scenery
import io.github.skavos.calmlauncher.core.designsystem.StageText
import io.github.skavos.calmlauncher.core.motion.progress
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.notifications.HubTarget
import io.github.skavos.calmlauncher.feature.stage.HoldEntry
import io.github.skavos.calmlauncher.feature.stage.HoldMenuState
import io.github.skavos.calmlauncher.feature.stage.HoldTrack
import io.github.skavos.calmlauncher.feature.stage.Place
import io.github.skavos.calmlauncher.feature.stage.StageMetrics
import io.github.skavos.calmlauncher.feature.stage.StageScene
import io.github.skavos.calmlauncher.feature.stage.StageState
import io.github.skavos.calmlauncher.feature.stage.parked
import io.github.skavos.calmlauncher.feature.stage.pressLight
import io.github.skavos.calmlauncher.feature.stage.pressable
import io.github.skavos.calmlauncher.feature.stage.pulled
import io.github.skavos.calmlauncher.feature.stage.rememberPressLight
import io.github.skavos.calmlauncher.feature.stage.silentBehind
import kotlin.math.abs
import kotlin.math.min
import kotlinx.coroutines.launch

/** Everything search and the A–Z list can be asked to do. */
@Immutable
class SearchActions(
    /** Also receives [HubTarget.KEY] when the entry "Gesammelt" is tapped. */
    val onOpen: (AppKey) -> Unit = {},
    val onCopy: (String) -> Unit = {},
    val onToggleFavorite: (AppKey) -> Unit = {},
    /** Key and the confirmation to show ("YouTube ist jetzt ablenkend"). */
    val onMarkDistracting: (AppKey, String) -> Unit = { _, _ -> },
    val onShowDetails: (AppKey) -> Unit = {},
    val onToggleHidden: (AppKey) -> Unit = {},
    val onRemoveShortcut: (AppKey) -> Unit = {},
    val onRename: (SearchItemUi) -> Unit = {},
)

/**
 * The sea filled with apps. Empty query: stable alphabetical list with an A–Z bar. Typed query:
 * ranked results right above the field, the best match closest to the thumb. Nothing is ever
 * launched automatically; the keyboard's "Go" opens the best match explicitly.
 */
@Composable
internal fun SearchSea(
    state: SearchUiState,
    actions: SearchActions,
    scene: StageScene,
    menu: HoldMenuState,
    colors: Scenery,
    /** Browsing means the person is done typing: the keyboard folds away and the list gets the whole screen. */
    onBrowse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stage = scene.stage
    val metrics = scene.metrics
    val density = LocalDensity.current.density
    val browse by rememberUpdatedState(onBrowse)
    val pullDown = remember(stage, metrics, density) { PullDown(stage, metrics.travel * density) { browse() } }

    Box(
        modifier
            .fillMaxSize()
            .parked { stage.isSearchShown }
            .silentBehind(menu)
            .drawWithContent { clipRect(top = scene.horizon.dp.toPx(), bottom = scene.fieldTop.dp.toPx()) { this@drawWithContent.drawContent() } }
            .nestedScroll(pullDown),
    ) {
        AppList(
            state = state,
            actions = actions,
            scene = scene,
            menu = menu,
            colors = colors,
            onScrub = onBrowse,
            modifier = Modifier.parked { state.isQueryEmpty },
        )
        if (!state.isQueryEmpty) ResultList(state, actions, scene, menu, colors)
    }
}

@Composable
private fun AppList(
    state: SearchUiState,
    actions: SearchActions,
    scene: StageScene,
    menu: HoldMenuState,
    colors: Scenery,
    onScrub: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val stage = scene.stage
    val metrics = scene.metrics
    var isScrubbing by remember { mutableStateOf(false) }

    // The next look at the list begins at A again, without that being seen.
    val isAway by remember { derivedStateOf { !stage.isSearchShown } }
    LaunchedEffect(isAway) { if (isAway) listState.scrollToItem(0) }

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                top = (metrics.searchHorizon + LIST_GAP).dp,
                bottom = (metrics.height - metrics.fieldTop + LIST_GAP).dp,
            ),
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = (scene.horizon.coerceAtLeast(40f) - metrics.searchHorizon + menu.shift).dp.toPx()
                    alpha = progress(stage.pull.value, 0.34f, 0.8f) * (1 - 3 * stage.gate.value).coerceIn(0f, 1f)
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                },
        ) {
            itemsIndexed(state.allApps, key = { _, item -> "app-${item.key.value}" }) { index, item ->
                AppRow(item, index, AnnotatedString(item.displayLabel()), StageText.ListName, state.canAddFavorite, actions, menu, colors, metrics)
            }
        }
        if (state.letterPositions.size > 1) {
            AlphabetBar(
                letters = state.letterPositions.keys.toList(),
                scene = scene,
                color = Color(colors.onSeaMuted),
                // Shield the bar from the back gesture only while it rests or is scrubbed,
                // never while the list itself scrolls.
                excludeBackGesture = isScrubbing || !listState.isScrollInProgress,
                onScrubbingChange = {
                    isScrubbing = it
                    if (it) onScrub()
                },
                onLetter = { letter ->
                    state.letterPositions[letter]?.let { scope.launch { listState.scrollToItem(it) } }
                },
                modifier = Modifier.align(Alignment.TopEnd),
            )
        }
    }
}

@Composable
private fun ResultList(
    state: SearchUiState,
    actions: SearchActions,
    scene: StageScene,
    menu: HoldMenuState,
    colors: Scenery,
) {
    val metrics = scene.metrics
    val listState = rememberLazyListState()
    // A new letter means a new best match: it belongs right above the field, wherever one had scrolled.
    LaunchedEffect(state.query) { listState.scrollToItem(0) }
    LazyColumn(
        state = listState,
        reverseLayout = true, // best match sits right above the field
        contentPadding = PaddingValues(
            // Room to scroll to the last match although the list is lifted by the keyboard.
            top = (metrics.searchHorizon + LIST_GAP + metrics.lift(scene.keyboard.target)).dp,
            bottom = LIST_GAP.dp,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(metrics.fieldTop.dp)
            .graphicsLayer {
                translationY = (scene.fieldTop - metrics.fieldTop + 260 * (1 - scene.stage.pull.value) + menu.shift).dp.toPx()
                alpha = progress(scene.stage.pull.value, 0.5f, 1f) * (1 - 3 * scene.stage.gate.value).coerceIn(0f, 1f)
                compositingStrategy = CompositingStrategy.ModulateAlpha
            },
    ) {
        results(state, actions, menu, colors, metrics)
    }
}

private fun LazyListScope.results(
    state: SearchUiState,
    actions: SearchActions,
    menu: HoldMenuState,
    colors: Scenery,
    metrics: StageMetrics,
) {
    val calculation = state.calculation
    if (state.showHubEntry) {
        item(key = "hub") {
            // Named like its Quick Settings tile; the full title does not fit on one line here.
            SpecialRow(
                text = stringResource(R.string.tile_hub),
                note = stringResource(R.string.tile_hub_subtitle),
                colors = colors,
                onTap = { actions.onOpen(HubTarget.KEY) },
            )
        }
    }
    if (calculation != null) {
        item(key = "calculation") {
            SpecialRow(
                text = stringResource(R.string.search_calculation, calculation),
                note = stringResource(R.string.search_calculation_hint),
                tapLabel = stringResource(R.string.search_calculation_copy),
                colors = colors,
                onTap = { actions.onCopy(calculation) },
            )
        }
    }
    val leads = !state.showHubEntry && calculation == null
    itemsIndexed(state.results, key = { _, item -> "result-${item.key.value}" }) { index, item ->
        val isBest = leads && index == 0
        val label = item.displayLabel()
        AppRow(
            item = item,
            order = -index, // the list grows upwards
            text = if (isBest) AnnotatedString(label) else label.withTyped(state.query, Color(colors.onSea), Color(colors.onSeaMuted)),
            style = if (isBest) StageText.BestMatch else StageText.ListName,
            canAddFavorite = state.canAddFavorite,
            actions = actions,
            menu = menu,
            colors = colors,
            metrics = metrics,
        )
    }
    if (state.foundNothing) {
        item(key = "empty") {
            Text(
                text = stringResource(R.string.search_no_results),
                style = StageText.Line,
                color = Color(colors.onSeaMuted),
                modifier = Modifier.padding(horizontal = Dimens.EdgeMargin, vertical = 16.dp),
            )
        }
    }
}

/** What was typed stands out a little from what Calm added. */
private fun String.withTyped(query: String, typed: Color, rest: Color): AnnotatedString = buildAnnotatedString {
    append(this@withTyped)
    val start = indexOf(query.trim(), ignoreCase = true)
    if (start < 0) return@buildAnnotatedString // found by another word or spelling
    addStyle(SpanStyle(color = rest), 0, length)
    addStyle(SpanStyle(color = typed), start, start + query.trim().length)
}

/** Tap opens; long-press offers the few things one does with an app, right where it is. */
@Composable
private fun AppRow(
    item: SearchItemUi,
    order: Int,
    text: AnnotatedString,
    style: TextStyle,
    canAddFavorite: Boolean,
    actions: SearchActions,
    menu: HoldMenuState,
    colors: Scenery,
    metrics: StageMetrics,
) {
    val entries = appEntries(item, canAddFavorite, actions)
    val light = rememberPressLight()
    val density = LocalDensity.current.density
    val id = "list-${item.key.value}"
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(ROW.dp)
            .graphicsLayer {
                alpha = menu.dim(id, order)
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
            .pressLight(light)
            .pressable(
                light = light,
                onTap = { actions.onOpen(item.key) },
                holdLabel = stringResource(R.string.row_menu),
                isInList = true,
                onHold = { top ->
                    menu.open(id, order, top / density, ceiling = metrics.searchHorizon, isFixed = false, entries = entries)
                    HoldTrack(onSlide = { y -> menu.slide(y / density) }, onLetGo = menu::letGo)
                },
            )
            .padding(start = Dimens.EdgeMargin, end = Dimens.EdgeMargin + 16.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(text = text, style = style, color = Color(colors.onSea), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** The favourite toggle comes first, right above the thumb. */
@Composable
private fun appEntries(item: SearchItemUi, canAddFavorite: Boolean, actions: SearchActions): List<HoldEntry> {
    val label = item.displayLabel()
    val favorite = stringResource(
        when {
            item.isFavorite -> R.string.search_remove_favorite
            canAddFavorite -> R.string.search_add_favorite
            else -> R.string.search_favorites_full
        },
    )
    val hide = stringResource(if (item.isHidden) R.string.search_unhide else R.string.search_hide)
    val rename = stringResource(R.string.search_rename)
    val distracting = stringResource(R.string.search_mark_distracting)
    val marked = stringResource(R.string.search_marked_distracting, label)
    val info = stringResource(R.string.app_info)
    val removeShortcut = stringResource(R.string.search_remove_shortcut)
    return remember(item, canAddFavorite, actions) {
        buildList {
            add(HoldEntry(favorite, isRare = true, isEnabled = item.isFavorite || canAddFavorite) { actions.onToggleFavorite(item.key) })
            add(HoldEntry(hide, isRare = true) { actions.onToggleHidden(item.key) })
            add(HoldEntry(rename, isRare = true) { actions.onRename(item) })
            if (item.isShortcut) {
                // A web app belongs to the browser: marking it would mark the whole browser.
                add(HoldEntry(removeShortcut, isRare = true) { actions.onRemoveShortcut(item.key) })
            } else {
                if (!item.isDistracting) {
                    add(HoldEntry(distracting, isRare = true) { actions.onMarkDistracting(item.key, marked) })
                }
                add(HoldEntry(info, isRare = true) { actions.onShowDetails(item.key) })
            }
        }
    }
}

/** A result that is no app; [note] says what a tap does where the text alone does not. */
@Composable
private fun SpecialRow(text: String, note: String, colors: Scenery, onTap: () -> Unit, tapLabel: String? = null) {
    val light = rememberPressLight()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(ROW.dp)
            .pressLight(light)
            .pressable(light, onTap = onTap, tapLabel = tapLabel, isInList = true)
            .padding(horizontal = Dimens.EdgeMargin),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = StageText.BestMatch,
            color = Color(colors.onSea),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(text = note, style = StageText.Info, color = Color(colors.onSeaMuted), maxLines = 1)
    }
}

/**
 * Compact A–Z bar between horizon and field. A tap jumps directly; dragging scrubs once the
 * finger has moved 6 dp, so a horizontal back swipe that starts here is not mistaken for
 * scrubbing. Drawn, not laid out: it follows the keyboard without a layout per frame.
 */
@Composable
private fun AlphabetBar(
    letters: List<Char>,
    scene: StageScene,
    color: Color,
    excludeBackGesture: Boolean,
    onScrubbingChange: (Boolean) -> Unit,
    onLetter: (Char) -> Unit,
    modifier: Modifier = Modifier,
) {
    val letterChosen by rememberUpdatedState(onLetter)
    val scrubbingChanged by rememberUpdatedState(onScrubbingChange)
    val haptics = LocalHapticFeedback.current
    val measurer = rememberTextMeasurer(cacheSize = 32)
    val glyphs = remember(letters, measurer) { letters.map { measurer.measure(it.toString(), StageText.Letter) } }
    val slop = with(LocalDensity.current) { 6.dp.toPx() }
    val largestExclusion = with(LocalDensity.current) { 200.dp.toPx() } // system limit per edge
    var touchY by remember { mutableFloatStateOf(-1f) }

    // In dp and live, because the field rises with the keyboard.
    fun room() = scene.fieldTop - scene.metrics.searchHorizon - 2 * LIST_GAP
    fun step() = (room() / letters.size).coerceIn(1f, LARGEST_LETTER_STEP)
    fun first() = scene.metrics.searchHorizon + LIST_GAP + (room() - letters.size * step()) / 2

    val exclusion = if (excludeBackGesture) {
        Modifier.systemGestureExclusion { coordinates ->
            val height = coordinates.size.height.toFloat()
            val center = if (touchY >= 0f) touchY else height / 2f
            val edge = (center - largestExclusion / 2f).coerceIn(0f, (height - largestExclusion).coerceAtLeast(0f))
            Rect(0f, edge, coordinates.size.width.toFloat(), min(height, edge + largestExclusion))
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(36.dp)
            // Letters alone mean nothing to TalkBack; the list itself is read and scrolled.
            .clearAndSetSemantics { }
            .then(exclusion)
            .graphicsLayer {
                alpha = progress(scene.stage.pull.value, 0.6f, 1f) * (1 - 3 * scene.stage.gate.value).coerceIn(0f, 1f) *
                    (1 - scene.stage.menu.value).coerceIn(0f, 1f)
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
            .drawBehind {
                val first = first()
                glyphs.forEachIndexed { index, glyph ->
                    val center = (first + (index + 0.5f) * step()).dp.toPx()
                    drawText(glyph, color, topLeft = Offset(18.dp.toPx() - glyph.size.width / 2f, center - glyph.size.height / 2f))
                }
            }
            .pointerInput(letters) {
                var chosen = -1
                fun select(y: Float) {
                    val index = ((y.toDp().value - first()) / step()).toInt().coerceIn(0, letters.lastIndex)
                    if (index == chosen) return
                    chosen = index
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    letterChosen(letters[index])
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    chosen = -1
                    touchY = down.position.y
                    var isScrubbing = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            if (!isScrubbing && !change.isConsumed) {
                                change.consume()
                                select(change.position.y)
                            }
                            break
                        }
                        if (!isScrubbing && abs(change.position.y - down.position.y) > slop) {
                            isScrubbing = true
                            scrubbingChanged(true)
                        }
                        if (isScrubbing) {
                            touchY = change.position.y
                            select(change.position.y)
                            change.consume()
                        }
                    }
                    if (isScrubbing) scrubbingChanged(false)
                }
            },
    )
}

/**
 * A list resting at its upper end hands the finger over to the horizon: pulling down closes the
 * search, pushing back up opens it again. A movement that has scrolled the list belongs to the
 * list until the finger is lifted, otherwise a brisk swipe back to A would close the search.
 */
internal class PullDown(
    private val stage: StageState,
    private val travelPx: Float,
    private val onBrowse: () -> Unit,
) : NestedScrollConnection {
    private var pulledPx = 0f
    private var belongsToList = false

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || available.y == 0f) return Offset.Zero
        onBrowse()
        if (pulledPx <= 0f || available.y > 0f) return Offset.Zero
        val back = available.y.coerceAtLeast(-pulledPx)
        pull(back)
        return Offset(0f, back)
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput) return Offset.Zero
        if (consumed.y != 0f) belongsToList = true
        if (belongsToList || available.y <= 0f || stage.place != Place.Search) return Offset.Zero
        pull(available.y)
        return Offset(0f, available.y)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        belongsToList = false
        if (pulledPx <= 0f) return Velocity.Zero
        pulledPx = 0f
        stage.letGo(-available.y / travelPx)
        return available
    }

    private fun pull(byPx: Float) {
        pulledPx += byPx
        stage.pull.hold(pulled(1f, -pulledPx / travelPx))
    }
}

@Composable
private fun SearchItemUi.displayLabel(): String =
    if (isWorkProfile) stringResource(R.string.app_label_work, label) else label

private const val ROW = 52f
private const val LIST_GAP = 8f
private const val LARGEST_LETTER_STEP = 22f
