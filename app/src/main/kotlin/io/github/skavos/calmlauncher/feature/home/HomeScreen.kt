package io.github.skavos.calmlauncher.feature.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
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
import io.github.skavos.calmlauncher.core.designsystem.Palette
import io.github.skavos.calmlauncher.core.gesture.SwipeClassifier
import io.github.skavos.calmlauncher.core.gesture.SwipeDirection
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.rest.RestLine
import io.github.skavos.calmlauncher.data.rest.RestPhase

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
    onSearch: () -> Unit,
    onSwipe: (SwipeDirection) -> Unit,
    onLongPress: () -> Unit,
    onDoubleTap: () -> Unit,
    onSetDefaultHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val background by animateColorAsState(
        targetValue = Color(state.backgroundArgb),
        animationSpec = tween(durationMillis = 2_000),
        label = "circadianBackground",
    )
    val minSwipePx = with(LocalDensity.current) { Dimens.MinSwipeDistance.toPx() }
    val currentOnSwipe by rememberUpdatedState(onSwipe)
    val currentOnLongPress by rememberUpdatedState(onLongPress)
    val currentOnDoubleTap by rememberUpdatedState(onDoubleTap)
    val haptics = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(background)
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
                screenTime = state.screenTime,
                restLine = state.restLine,
                focusUntil = state.focusUntil,
                modifier = Modifier
                    .weight(Dimens.VIEWING_AREA_WEIGHT)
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
                onSearch = onSearch,
                onSetDefaultHome = onSetDefaultHome,
                modifier = Modifier
                    .weight(Dimens.INTERACTION_AREA_WEIGHT)
                    .fillMaxWidth(),
            )
        }
    }
}

/** Purely passive: no click targets up here. */
@Composable
private fun ViewingArea(
    time: String,
    date: String,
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
        if (screenTime != null) {
            // Neutral information, no judgement: same muted style as the date, no colour coding.
            Text(
                text = stringResource(R.string.home_screen_time, screenTime),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        if (focusUntil != null) {
            Text(
                text = stringResource(R.string.home_focus, focusUntil),
                style = MaterialTheme.typography.bodyMedium,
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
                style = MaterialTheme.typography.bodyMedium,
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
                text = if (offer.overnight) {
                    stringResource(R.string.home_focus_offer_night)
                } else {
                    stringResource(R.string.home_focus_offer_morning, offer.until)
                },
                muted = true,
                onClick = onStartOfferedFocus,
            )
            Spacer(Modifier.height(8.dp))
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
        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            offset = androidx.compose.ui.unit.DpOffset(Dimens.EdgeMargin, 0.dp),
            shape = RoundedCornerShape(16.dp),
        ) {
            favorite.tools.forEach { tool ->
                DropdownMenuItem(
                    text = { Text(tool.label, style = MaterialTheme.typography.titleMedium) },
                    onClick = {
                        menuOpen = false
                        onAppClick(tool.key)
                    },
                )
            }
            if (favorite.tools.isNotEmpty()) HorizontalDivider()
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(
                            if (favorite.tools.isEmpty()) R.string.home_related_choose else R.string.home_related_edit,
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                onClick = {
                    menuOpen = false
                    onEditTools(favorite.key)
                },
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.search_remove_favorite),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                onClick = {
                    menuOpen = false
                    onRemoveFavorite(favorite.key)
                },
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.app_info),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                onClick = {
                    menuOpen = false
                    onShowDetails(favorite.key)
                },
            )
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
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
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
                backgroundArgb = Palette.BACKGROUND_DAY,
                favorites = listOf("Telefon", "Kamera", "Karten", "Notizen", "Signal", "Musik").map {
                    FavoriteUi(AppKey.of("preview.$it", "Main", 0), it)
                },
                screenTime = "1 Std. 12 Min.",
                isLoaded = true,
            ),
            showDefaultHomeHint = false,
            onAppClick = {},
            onEditTools = {},
            onShowDetails = {},
            onRemoveFavorite = {},
            onStartOfferedFocus = {},
            onSearch = {},
            onSwipe = {},
            onLongPress = {},
            onDoubleTap = {},
            onSetDefaultHome = {},
        )
    }
}
