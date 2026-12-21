package io.github.skavos.calmlauncher.feature.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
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

/**
 * Stateless home screen: passive viewing area on top (~38 %), thumb-zone favourites below
 * (~62 %). Gestures on free space: swipes (see [SwipeDirection]) and long-press for settings.
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    showDefaultHomeHint: Boolean,
    onFavoriteClick: (AppKey) -> Unit,
    onSwipe: (SwipeDirection) -> Unit,
    onLongPress: () -> Unit,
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

    Column(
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
            }
            .pointerInput(Unit) {
                detectTapGestures(onLongPress = { currentOnLongPress() })
            }
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        ViewingArea(
            time = state.time,
            date = state.date,
            modifier = Modifier
                .weight(Dimens.VIEWING_AREA_WEIGHT)
                .fillMaxWidth(),
        )
        InteractionArea(
            state = state,
            showDefaultHomeHint = showDefaultHomeHint,
            onFavoriteClick = onFavoriteClick,
            onSetDefaultHome = onSetDefaultHome,
            modifier = Modifier
                .weight(Dimens.INTERACTION_AREA_WEIGHT)
                .fillMaxWidth(),
        )
    }
}

/** Purely passive: no click targets up here. */
@Composable
private fun ViewingArea(time: String, date: String, modifier: Modifier = Modifier) {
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
    }
}

@Composable
private fun InteractionArea(
    state: HomeUiState,
    showDefaultHomeHint: Boolean,
    onFavoriteClick: (AppKey) -> Unit,
    onSetDefaultHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(bottom = Dimens.EdgeMargin),
        verticalArrangement = Arrangement.Bottom,
    ) {
        if (showDefaultHomeHint) {
            TextRow(
                text = stringResource(R.string.home_set_default),
                muted = true,
                onClick = onSetDefaultHome,
            )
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
        state.favorites.forEach { favorite ->
            TextRow(
                text = if (favorite.isWorkProfile) {
                    stringResource(R.string.app_label_work, favorite.label)
                } else {
                    favorite.label
                },
                onClick = { onFavoriteClick(favorite.key) },
            )
        }
    }
}

/** One thumb-friendly row; the 24 dp side margins stay outside the touch target. */
@Composable
private fun TextRow(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    muted: Boolean = false,
) {
    Box(
        modifier = modifier
            .padding(horizontal = Dimens.EdgeMargin)
            .fillMaxWidth()
            .height(Dimens.RowHeight)
            .clickable(onClick = onClick),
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
                isLoaded = true,
            ),
            showDefaultHomeHint = false,
            onFavoriteClick = {},
            onSwipe = {},
            onLongPress = {},
            onSetDefaultHome = {},
        )
    }
}
