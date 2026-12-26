package io.github.skavos.calmlauncher.feature.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.skavos.calmlauncher.R
import io.github.skavos.calmlauncher.core.designsystem.CalmTheme
import io.github.skavos.calmlauncher.core.designsystem.Dimens
import io.github.skavos.calmlauncher.core.designsystem.MenuAbove
import io.github.skavos.calmlauncher.core.designsystem.MenuEntry
import io.github.skavos.calmlauncher.core.gesture.SwipeClassifier
import io.github.skavos.calmlauncher.core.gesture.SwipeDirection
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.moments.Moment
import io.github.skavos.calmlauncher.data.moments.MomentLine
import io.github.skavos.calmlauncher.data.rest.RestLine
import io.github.skavos.calmlauncher.data.rest.RestPhase
import kotlin.math.roundToInt

/**
 * Stateless home screen: passive viewing area on top (~38 %), thumb-zone favourites and the
 * search field below (~62 %).
 *
 * Gestures: swipes anywhere (rows included) via [onSwipe]; long-press on *free space* opens
 * settings, long-press on a favourite opens its tool pop-up. Free-space gestures live on a
 * background layer, so they never fire through a row.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    showDefaultHomeHint: Boolean,
    onAppClick: (AppKey) -> Unit,
    onEditTools: (AppKey) -> Unit,
    onShowDetails: (AppKey) -> Unit,
    onRemoveFavorite: (AppKey) -> Unit,
    onStartOfferedFocus: () -> Unit,
    onMomentClick: (AppKey) -> Unit,
    onMomentSeen: (Moment) -> Unit,
    onSearch: () -> Unit,
    onSwipe: (SwipeDirection) -> Unit,
    onLongPress: () -> Unit,
    onDoubleTap: () -> Unit,
    onSetDefaultHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val minSwipePx = with(LocalDensity.current) { Dimens.MinSwipeDistance.toPx() }
    val currentOnSwipe by rememberUpdatedState(onSwipe)
    val currentOnLongPress by rememberUpdatedState(onLongPress)
    val currentOnDoubleTap by rememberUpdatedState(onDoubleTap)
    val haptics = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(minSwipePx) {
                var total = Offset.Zero
                detectDragGestures(
                    onDragStart = { total = Offset.Zero },
                    onDragEnd = {
                        SwipeClassifier.classify(total.x, total.y, minSwipePx)?.let { currentOnSwipe(it) }
                    },
                    onDragCancel = { total = Offset.Zero },
                ) { change, dragAmount ->
                    change.consume()
                    total += dragAmount
                }
            },
    ) {
        // Free space only: rows and the search field sit on top and take their own touches.
        Box(
            Modifier
                .matchParentSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { currentOnDoubleTap() },
                        onLongPress = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            currentOnLongPress()
                        },
                    )
                },
        )
        // Pads for the status bar even while it is hidden, so nothing jumps between screens.
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility.union(WindowInsets.safeDrawing)),
        ) {
            ViewingArea(
                time = state.time,
                date = state.date,
                nextEvent = state.nextEvent,
                screenTime = state.screenTime,
                restLine = state.restLine,
                focusUntil = state.focusUntil,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
            InteractionArea(
                state = state,
                showDefaultHomeHint = showDefaultHomeHint,
                onAppClick = onAppClick,
                onEditTools = onEditTools,
                onShowDetails = onShowDetails,
                onRemoveFavorite = onRemoveFavorite,
                onStartOfferedFocus = onStartOfferedFocus,
                onMomentClick = onMomentClick,
                onMomentSeen = onMomentSeen,
                onSearch = onSearch,
                onSetDefaultHome = onSetDefaultHome,
                modifier = Modifier
                    .atLeastShareOfHeight(Dimens.INTERACTION_AREA_SHARE)
                    .fillMaxWidth(),
            )
        }
    }
}

/**
 * Takes [share] of the height, or more if the content needs it. A fixed share squashed the
 * search field once six favourites and the evening focus offer were on screen together.
 */
private fun Modifier.atLeastShareOfHeight(share: Float) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minHeight = (constraints.maxHeight * share).roundToInt()))
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

/** Purely passive: no click targets up here. */
@Composable
private fun ViewingArea(
    time: String,
    date: String,
    nextEvent: EventUi?,
    screenTime: String?,
    restLine: RestLine?,
    focusUntil: String?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = Dimens.EdgeMargin),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = time,
            style = MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.Light,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = date,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (nextEvent != null) {
            Text(
                text = stringResource(
                    R.string.home_next_event,
                    nextEvent.time,
                    nextEvent.title.ifBlank { stringResource(R.string.home_event_untitled) },
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        if (screenTime != null) {
            // Neutral information, no judgement: same muted style as the date, no colour coding.
            Text(
                text = stringResource(R.string.home_screen_time, screenTime),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        if (focusUntil != null) {
            Text(
                text = stringResource(R.string.home_focus, focusUntil),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        } else if (restLine != null) {
            Text(
                text = when (restLine.phase) {
                    RestPhase.WindDown -> stringResource(R.string.home_rest_wind_down, restLine.minutes)
                    RestPhase.Night -> stringResource(R.string.home_rest_night, restLine.time)
                    RestPhase.Morning -> stringResource(R.string.home_rest_morning, restLine.time)
                    RestPhase.None -> ""
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun InteractionArea(
    state: HomeUiState,
    showDefaultHomeHint: Boolean,
    onAppClick: (AppKey) -> Unit,
    onEditTools: (AppKey) -> Unit,
    onShowDetails: (AppKey) -> Unit,
    onRemoveFavorite: (AppKey) -> Unit,
    onStartOfferedFocus: () -> Unit,
    onMomentClick: (AppKey) -> Unit,
    onMomentSeen: (Moment) -> Unit,
    onSearch: () -> Unit,
    onSetDefaultHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(bottom = 12.dp),
        verticalArrangement = Arrangement.Bottom,
    ) {
        if (showDefaultHomeHint) {
            HomeRow(text = stringResource(R.string.home_set_default), muted = true, onClick = onSetDefaultHome)
            Spacer(Modifier.height(8.dp))
        }
        if (state.isLoaded && state.favorites.isEmpty()) {
            Text(
                text = stringResource(R.string.home_no_favorites),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Dimens.EdgeMargin),
            )
        }
        state.focusOffer?.let { offer ->
            // Only in the evening, at night and right after waking: the moments that matter.
            HomeRow(
                text = stringResource(R.string.home_focus_offer, offer.until),
                muted = true,
                onClick = onStartOfferedFocus,
            )
            Spacer(Modifier.height(8.dp))
        }
        state.moment?.let { line ->
            LaunchedEffect(line.moment) { onMomentSeen(line.moment) }
            HomeRow(text = line.text(), onClick = { onMomentClick(line.app) })
            // Sets the one thing for now apart from the favourites, which never change.
            HorizontalDivider(Modifier.padding(horizontal = Dimens.EdgeMargin, vertical = 4.dp))
        }
        state.favorites.forEach { favorite ->
            FavoriteRow(
                favorite = favorite,
                onAppClick = onAppClick,
                onEditTools = onEditTools,
                onShowDetails = onShowDetails,
                onRemoveFavorite = onRemoveFavorite,
            )
        }
        Spacer(Modifier.height(16.dp))
        SearchPill(onClick = onSearch)
    }
}

@Composable
private fun MomentLine.text(): String = when (moment) {
    Moment.LastNight -> stringResource(R.string.moment_last_night)
    Moment.CloseDay -> stringResource(R.string.moment_close_day)
    Moment.LightsOut -> stringResource(R.string.moment_lights_out, time)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoriteRow(
    favorite: FavoriteUi,
    onAppClick: (AppKey) -> Unit,
    onEditTools: (AppKey) -> Unit,
    onShowDetails: (AppKey) -> Unit,
    onRemoveFavorite: (AppKey) -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val label = if (favorite.isWorkProfile) stringResource(R.string.app_label_work, favorite.label) else favorite.label

    Box {
        HomeRow(
            text = label,
            onClick = { onAppClick(favorite.key) },
            onLongClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                menuOpen = true
            },
        )
        // Rare actions on top, the related apps last: closest to the thumb and the pressed app.
        MenuAbove(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            MenuEntry(stringResource(R.string.app_info)) {
                menuOpen = false
                onShowDetails(favorite.key)
            }
            MenuEntry(stringResource(R.string.search_remove_favorite)) {
                menuOpen = false
                onRemoveFavorite(favorite.key)
            }
            MenuEntry(
                stringResource(if (favorite.tools.isEmpty()) R.string.home_related_choose else R.string.home_related_edit),
            ) {
                menuOpen = false
                onEditTools(favorite.key)
            }
            if (favorite.tools.isNotEmpty()) HorizontalDivider(Modifier.padding(vertical = 4.dp))
            favorite.tools.forEach { tool ->
                MenuEntry(tool.label, primary = true) {
                    menuOpen = false
                    onAppClick(tool.key)
                }
            }
        }
    }
}

/** One thumb-friendly row; the 24 dp side margins stay outside the touch target. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeRow(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    muted: Boolean = false,
    onLongClick: (() -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .padding(horizontal = Dimens.EdgeMargin)
            .fillMaxWidth()
            .height(Dimens.RowHeight)
            .combinedClickable(
                onLongClickLabel = if (onLongClick != null) stringResource(R.string.row_menu) else null,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = text,
            style = if (muted) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.titleLarge,
            color = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Docked search affordance in the thumb zone; opens search with the keyboard. */
@Composable
private fun SearchPill(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .padding(horizontal = Dimens.EdgeMargin)
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_search),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.home_search),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(widthDp = 360, heightDp = 780)
@Composable
private fun HomeScreenPreview() {
    CalmTheme {
        HomeScreen(
            state = HomeUiState(
                time = "07:42",
                date = "Montag, 21. Dezember",
                favorites = listOf("Telefon", "Kamera", "Karten", "Notizen", "Signal", "Musik").map {
                    FavoriteUi(AppKey.of("preview.$it", "Main", 0), it)
                },
                nextEvent = EventUi("14:00", "Zahnarzt"),
                screenTime = "1 Std. 12 Min.",
                moment = MomentLine(Moment.CloseDay, AppKey.of("preview.klarheit", "Main", 0)),
                isLoaded = true,
            ),
            showDefaultHomeHint = false,
            onAppClick = {},
            onEditTools = {},
            onShowDetails = {},
            onRemoveFavorite = {},
            onStartOfferedFocus = {},
            onMomentClick = {},
            onMomentSeen = {},
            onSearch = {},
            onSwipe = {},
            onLongPress = {},
            onDoubleTap = {},
            onSetDefaultHome = {},
        )
    }
}
