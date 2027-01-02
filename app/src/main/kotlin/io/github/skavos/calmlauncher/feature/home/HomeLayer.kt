package io.github.skavos.calmlauncher.feature.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.skavos.calmlauncher.R
import io.github.skavos.calmlauncher.core.designsystem.Dimens
import io.github.skavos.calmlauncher.core.designsystem.Scenery
import io.github.skavos.calmlauncher.core.designsystem.StageText
import io.github.skavos.calmlauncher.core.designsystem.Weights
import io.github.skavos.calmlauncher.core.motion.mix
import io.github.skavos.calmlauncher.core.motion.progress
import io.github.skavos.calmlauncher.core.motion.shrinkToFit
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.moments.Moment
import io.github.skavos.calmlauncher.data.moments.MomentLine
import io.github.skavos.calmlauncher.data.rest.RestPhase
import io.github.skavos.calmlauncher.feature.stage.HoldEntry
import io.github.skavos.calmlauncher.feature.stage.HoldMenuState
import io.github.skavos.calmlauncher.feature.stage.HoldTrack
import io.github.skavos.calmlauncher.feature.stage.Place
import io.github.skavos.calmlauncher.feature.stage.StageMetrics
import io.github.skavos.calmlauncher.feature.stage.StageScene
import io.github.skavos.calmlauncher.feature.stage.parked
import io.github.skavos.calmlauncher.feature.stage.pressLight
import io.github.skavos.calmlauncher.feature.stage.pressable
import io.github.skavos.calmlauncher.feature.stage.rememberPressLight
import io.github.skavos.calmlauncher.feature.stage.silentBehind

/** Everything the home screen can be asked to do. */
@Immutable
class HomeActions(
    val onOpen: (AppKey) -> Unit = {},
    val onEditTools: (AppKey) -> Unit = {},
    val onShowDetails: (AppKey) -> Unit = {},
    val onRemoveFavorite: (AppKey) -> Unit = {},
    val onStartOfferedFocus: () -> Unit = {},
    val onMomentClick: (AppKey) -> Unit = {},
    val onMomentSeen: (Moment) -> Unit = {},
    val onSetDefaultHome: () -> Unit = {},
    val onChooseFavorites: () -> Unit = {},
    val onSettings: () -> Unit = {},
)

/**
 * Large at home, small in the corner during search and pause. Drawn once at full size and only
 * scaled: no second clock, no cross-fade, no relayout.
 */
@Composable
internal fun StageClock(time: String, scene: StageScene, color: Color, modifier: Modifier = Modifier) {
    val stage = scene.stage
    val scale = scene.metrics.skyScale
    val fontSize = with(LocalDensity.current) { (CLOCK * scale).dp.toSp() }
    val drop = CLOCK * scale * 1.1f
    val bearing = bearingOf(time) * CLOCK * scale
    Text(
        text = time.withRaisedColon(),
        style = StageText.Clock.copy(fontSize = fontSize, lineHeight = fontSize),
        color = color,
        maxLines = 1,
        softWrap = false,
        modifier = modifier
            .graphicsLayer {
                val shrink = scene.clockShrink
                val size = mix(1f, CLOCK_SMALL / (CLOCK * scale), shrink)
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = size
                scaleY = size
                // Placed by what one sees, the edge and the foot of the digits, not by the font's boxes.
                translationX = (INK_EDGE - bearing * size + stage.tugX.value * 0.5f).dp.toPx()
                translationY = (mix(CLOCK_FOOT * scale, CLOCK_FOOT_SMALL, shrink) - drop * size + stage.tugY.value * 0.5f).dp.toPx()
                alpha = 1 - progress(stage.page.value, 0f, 0.4f)
            }
            .paddingFromBaseline(top = drop.dp),
    )
}

/** The sky: what time it is and what is coming. Purely to read, nothing here reacts to a tap. */
@Composable
internal fun HomeSky(state: HomeUiState, actions: HomeActions, scene: StageScene, colors: Scenery, modifier: Modifier = Modifier) {
    val metrics = scene.metrics
    val stage = scene.stage
    val scale = metrics.skyScale
    val ink = Color(colors.onSky)
    Box(modifier.fillMaxSize()) {
        val settings = stringResource(R.string.settings_title)
        StageClock(
            time = state.time,
            scene = scene,
            color = ink,
            // The long press on free space, for those who cannot find free space by touch.
            modifier = Modifier.semantics {
                customActions = listOf(
                    CustomAccessibilityAction(settings) {
                        actions.onSettings()
                        true
                    },
                )
            },
        )
        Box(
            Modifier
                .padding(start = Dimens.EdgeMargin)
                // Ends before the sun begins, so no line ever runs across it.
                .width((metrics.width - 24 - SUN_ROOM).dp)
                .fillMaxSize()
                .parked { stage.isHomeShown }
                .graphicsLayer {
                    alpha = (1 - 3 * stage.gate.value).coerceIn(0f, 1f) * (1 - progress(stage.page.value, 0f, 0.4f))
                    translationX = (stage.tugX.value * 0.5f).dp.toPx()
                    translationY = (stage.tugY.value * 0.5f).dp.toPx()
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                },
        ) {
            val lines = listOfNotNull(
                AnnotatedString(state.date),
                state.nextEvent?.let { event ->
                    val title = event.title.ifBlank { stringResource(R.string.home_event_untitled) }
                    strong(stringResource(R.string.home_next_event, event.time, title), event.time)
                },
                state.focusLine() ?: state.restText(),
            )
            val screenTime = state.screenTime?.let { stringResource(R.string.home_screen_time, it) }
            val style = skyStyle(width = metrics.width - 24 - SUN_ROOM, state.date, screenTime)
            // Three lines and the screen time always fit, also in large type on a small screen.
            val first = 166 * scale
            val last = metrics.homeHorizon - 12 - LINE
            val step = minOf(LINE * LocalDensity.current.fontScale, (last - first) / MAX_SKY_LINES)
            lines.take(MAX_SKY_LINES).forEachIndexed { index, text -> SkyLine(text, style, ink, first + index * step) }
            screenTime?.let {
                // Neutral information, no judgement: same look as the date, no colour coding.
                SkyLine(
                    text = AnnotatedString(it),
                    style = style,
                    color = ink,
                    top = last,
                    modifier = Modifier.graphicsLayer { translationY = -stage.raise.value.dp.toPx() },
                )
            }
        }
    }
}

@Composable
private fun SkyLine(text: AnnotatedString, style: TextStyle, color: Color, top: Float, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = style,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.offset(y = top.dp).height(LINE.dp).wrapContentHeight(unbounded = true),
    )
}

/**
 * One size for everything in the sky. Large type gives way until date and screen time fit in one
 * line; only an appointment, whose title can have any length, may be cut.
 */
@Composable
private fun skyStyle(width: Float, vararg mustFit: String?): TextStyle {
    val measurer = rememberTextMeasurer(cacheSize = 2)
    val density = LocalDensity.current
    return remember(density, width, *mustFit) {
        val widest = mustFit.filterNotNull().maxOf { measurer.measure(it, StageText.Info, density = density).size.width }
        val factor = shrinkToFit(width * density.density, widest.toFloat(), SMALLEST_SKY_TEXT / (StageText.Info.fontSize.value * density.fontScale))
        StageText.Info.copy(fontSize = StageText.Info.fontSize * factor)
    }
}

/** The colon sits between the digits instead of on the line they stand on. */
private fun String.withRaisedColon(): AnnotatedString = buildAnnotatedString {
    append(this@withRaisedColon)
    val at = indexOf(':')
    if (at >= 0) addStyle(SpanStyle(baselineShift = BaselineShift(0.1f)), at, at + 1)
}

/** Empty space before the first digit in Hanken Grotesk, in em. */
private fun bearingOf(time: String): Float = when (time.firstOrNull()) {
    '1' -> 0.104f
    '0' -> 0.053f
    else -> 0.046f
}

@Composable
private fun HomeUiState.focusLine(): AnnotatedString? = focusUntil?.let {
    strong(stringResource(if (focusLacksCurbox) R.string.home_focus_without_curbox else R.string.home_focus, it), it)
}

@Composable
private fun HomeUiState.restText(): AnnotatedString? = restLine?.let { line ->
    when (line.phase) {
        RestPhase.WindDown -> AnnotatedString(stringResource(R.string.home_rest_wind_down, line.minutes))
        RestPhase.Night -> strong(stringResource(R.string.home_rest_night, line.time), line.time)
        RestPhase.Morning -> strong(stringResource(R.string.home_rest_morning, line.time), line.time)
        RestPhase.None -> null
    }
}

/** Times carry the weight: they are what the eye looks for. */
private fun strong(text: String, part: String): AnnotatedString = buildAnnotatedString {
    append(text)
    val start = text.indexOf(part)
    if (part.isNotEmpty() && start >= 0) addStyle(SpanStyle(fontWeight = Weights.Exit), start, start + part.length)
}

/** The sea: one line for now and the favourites, always at the same height above the lower edge. */
@Composable
internal fun HomeSea(
    state: HomeUiState,
    showDefaultHomeHint: Boolean,
    actions: HomeActions,
    scene: StageScene,
    menu: HoldMenuState,
    colors: Scenery,
    modifier: Modifier = Modifier,
) {
    val metrics = scene.metrics
    val stage = scene.stage
    val count = state.favorites.size
    val lines = homeLines(state, showDefaultHomeHint, actions).take(MAX_LINES)
    val raise = metrics.raiseFor(lines.size, count)
    LaunchedEffect(raise) { stage.go(stage.raise, raise) }

    Box(
        modifier
            .fillMaxSize()
            .parked { stage.isHomeShown }
            .silentBehind(menu)
            // The field is still up while the keyboard leaves: the rows come out from behind it.
            .drawWithContent { clipRect(bottom = scene.fieldTop.dp.toPx()) { this@drawWithContent.drawContent() } }
            .graphicsLayer {
                translationX = stage.tugX.value.dp.toPx()
                translationY = (-metrics.travel * stage.pull.value + stage.tugY.value).dp.toPx()
                alpha = (1 - 3 * stage.pull.value).coerceIn(0f, 1f) *
                    (1 - 3 * stage.gate.value).coerceIn(0f, 1f) *
                    (1 - 3 * stage.page.value).coerceIn(0f, 1f)
                compositingStrategy = CompositingStrategy.ModulateAlpha
            },
    ) {
        lines.forEachIndexed { index, line ->
            HomeRow(
                id = line.text,
                order = -1 - index,
                text = line.text,
                style = StageText.Line,
                color = Color(if (line.isForNow) colors.accent else colors.onSeaMuted),
                top = metrics.lineTop(index, count),
                height = StageMetrics.LINE_HEIGHT,
                menu = menu,
                onTap = { if (stage.place == Place.Home) line.onTap() },
            )
        }
        state.favorites.forEachIndexed { index, favorite ->
            val label = if (favorite.isWorkProfile) stringResource(R.string.app_label_work, favorite.label) else favorite.label
            val top = metrics.rowTop(index, count)
            val entries = favoriteEntries(favorite, actions, menu)
            HomeRow(
                id = favorite.key,
                order = index,
                text = label,
                style = StageText.Name,
                color = Color(colors.onSea),
                top = top,
                height = metrics.rowHeight,
                menu = menu,
                // A second tap while the pause is already rising must not count again.
                onTap = { if (stage.place == Place.Home) actions.onOpen(favorite.key) },
                onHold = { menu.open(favorite.key, index, top, ceiling = 24f, isFixed = true, entries = entries) },
            )
        }
    }
}

private class HomeLine(val text: String, val isForNow: Boolean, val onTap: () -> Unit)

/** At most two, the most important one right above the favourites. */
@Composable
private fun homeLines(state: HomeUiState, showDefaultHomeHint: Boolean, actions: HomeActions): List<HomeLine> = buildList {
    if (showDefaultHomeHint) add(HomeLine(stringResource(R.string.home_set_default), false, actions.onSetDefaultHome))
    if (state.isLoaded && state.favorites.isEmpty()) {
        add(HomeLine(stringResource(R.string.home_no_favorites), false, actions.onChooseFavorites))
    }
    state.moment?.let { moment ->
        LaunchedEffect(moment.moment) { actions.onMomentSeen(moment.moment) }
        add(HomeLine(moment.text(), true) { actions.onMomentClick(moment.app) })
    }
    // Only in the evening, at night and right after waking: the moments that matter.
    state.focusOffer?.let { add(HomeLine(stringResource(R.string.home_focus_offer, it.until), false, actions.onStartOfferedFocus)) }
}

@Composable
private fun MomentLine.text(): String = when (moment) {
    Moment.LastNight -> stringResource(R.string.moment_last_night)
    Moment.CloseDay -> stringResource(R.string.moment_close_day)
    Moment.LightsOut -> stringResource(R.string.moment_lights_out, time)
}

/** Related apps first, right above the thumb; what changes the home screen waits behind "Bearbeiten". */
@Composable
private fun favoriteEntries(favorite: FavoriteUi, actions: HomeActions, menu: HoldMenuState): List<HoldEntry> {
    val related = stringResource(if (favorite.tools.isEmpty()) R.string.home_related_choose else R.string.home_related_edit)
    val info = stringResource(R.string.app_info)
    val remove = stringResource(R.string.search_remove_favorite)
    val edit = stringResource(R.string.home_edit)
    return remember(favorite, actions, menu, related, info, remove, edit) {
        val manage = listOf(
            HoldEntry(related, isRare = true) { actions.onEditTools(favorite.key) },
            HoldEntry(info, isRare = true) { actions.onShowDetails(favorite.key) },
            HoldEntry(remove, isRare = true) { actions.onRemoveFavorite(favorite.key) },
        )
        if (favorite.tools.isEmpty()) {
            manage
        } else {
            // The list reads from top to bottom, the thumb from bottom to top.
            favorite.tools.asReversed().map { tool -> HoldEntry(tool.label) { actions.onOpen(tool.key) } } +
                HoldEntry(edit, isRare = true, staysOpen = true) { menu.replace(manage) }
        }
    }
}

@Composable
private fun HomeRow(
    id: Any,
    order: Int,
    text: String,
    style: TextStyle,
    color: Color,
    top: Float,
    height: Float,
    menu: HoldMenuState,
    onTap: () -> Unit,
    onHold: (() -> Unit)? = null,
) {
    val light = rememberPressLight()
    val density = LocalDensity.current.density
    Box(
        modifier = Modifier
            .offset(y = top.dp)
            .fillMaxWidth()
            .height(height.dp)
            .graphicsLayer {
                alpha = menu.dim(id, order)
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
            .pressLight(light)
            .pressable(
                light = light,
                onTap = onTap,
                holdLabel = stringResource(R.string.row_menu),
                onHold = onHold?.let { open ->
                    {
                        open()
                        HoldTrack(onSlide = { y -> menu.slide(y / density) }, onLetGo = menu::letGo)
                    }
                },
            )
            .padding(horizontal = Dimens.EdgeMargin),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(text = text, style = style, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private const val CLOCK = 102f
private const val CLOCK_FOOT = 140f
private const val CLOCK_FOOT_SMALL = 41f
private const val INK_EDGE = 25f
private const val LINE = 27f
private const val MAX_SKY_LINES = 3
private const val SUN_ROOM = 84f
private const val SMALLEST_SKY_TEXT = 15f
private const val CLOCK_SMALL = 24f
private const val MAX_LINES = 2
