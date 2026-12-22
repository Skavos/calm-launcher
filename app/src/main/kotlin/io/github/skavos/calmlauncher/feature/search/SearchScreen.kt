package io.github.skavos.calmlauncher.feature.search

import android.content.ClipData
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.skavos.calmlauncher.R
import io.github.skavos.calmlauncher.core.designsystem.CalmTheme
import io.github.skavos.calmlauncher.core.designsystem.Dimens
import io.github.skavos.calmlauncher.core.designsystem.MenuAbove
import io.github.skavos.calmlauncher.core.designsystem.MenuEntry
import io.github.skavos.calmlauncher.core.designsystem.UndoSnackbarHost
import io.github.skavos.calmlauncher.core.designsystem.offerUndo
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.notifications.HubTarget
import io.github.skavos.calmlauncher.data.settings.SettingsCodec
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.launch

/**
 * Search and A–Z list. Empty query: stable alphabetical list with an A–Z bar. Typed query:
 * ranked results anchored next to the field (best match closest to the thumb). Nothing is
 * ever launched automatically; the keyboard's "Go" opens the best match explicitly.
 * [onLaunch] also receives [HubTarget.KEY] when the hub entry is tapped.
 */
@Composable
fun SearchScreen(
    state: SearchUiState,
    query: String,
    onQueryChange: (String) -> Unit,
    onLaunch: (AppKey) -> Unit,
    onLaunchBestMatch: () -> Unit,
    onToggleFavorite: (AppKey) -> Unit,
    onMarkDistracting: (AppKey) -> Unit,
    onUndoMarkDistracting: (AppKey) -> Unit,
    onShowDetails: (AppKey) -> Unit,
    onToggleHidden: (AppKey) -> Unit,
    onRemoveShortcut: (AppKey) -> Unit,
    onRename: (AppKey, String?) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)
    var renaming by remember { mutableStateOf<SearchItemUi?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val undoLabel = stringResource(R.string.undo)
    val currentUndo by rememberUpdatedState(onUndoMarkDistracting)
    // The app vanishes from the list at once; say where it went and offer the way back.
    val markWithUndo: (AppKey, String) -> Unit = remember(onMarkDistracting, undoLabel) {
        { key, message ->
            onMarkDistracting(key)
            scope.launch { snackbar.offerUndo(message, undoLabel) { currentUndo(key) } }
        }
    }
    val actions = remember(onLaunch, onToggleFavorite, markWithUndo, onShowDetails, onToggleHidden, onRemoveShortcut) {
        AppActions(
            onLaunch, onToggleFavorite, markWithUndo, onShowDetails, onToggleHidden, onRemoveShortcut,
            onRename = { item -> renaming = item },
        )
    }
    renaming?.let { item ->
        RenameDialog(
            item = item,
            onSave = { label ->
                renaming = null
                onRename(item.key, label)
            },
            onDismiss = { renaming = null },
        )
    }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    // Browsing the list means the person is done typing: fold the keyboard away so the list
    // gets the whole screen. Tapping the field brings it back.
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val hideKeyboardOnScroll = remember(keyboard, focusManager) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) {
                    keyboard?.hide()
                    focusManager.clearFocus()
                }
                return Offset.Zero
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
    ) {
        Box(Modifier.weight(1f).fillMaxWidth().nestedScroll(hideKeyboardOnScroll)) {
            if (state.isQueryEmpty) {
                AllAppsList(state = state, actions = actions)
            } else {
                ResultList(state = state, actions = actions)
            }
            UndoSnackbarHost(
                hostState = snackbar,
                modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp),
            )
        }
        SearchField(
            query = query,
            onQueryChange = onQueryChange,
            onGo = onLaunchBestMatch,
            focusRequester = focusRequester,
        )
    }
}

@Composable
private fun ResultList(state: SearchUiState, actions: AppActions) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        reverseLayout = true, // best match sits right above the field
    ) {
        val calculation = state.calculation
        if (state.showHubEntry) {
            item(key = "hub") {
                // Named like its Quick Settings tile; the full title does not fit on one line here.
                ResultRow(
                    text = stringResource(R.string.tile_hub),
                    action = stringResource(R.string.tile_hub_subtitle),
                    onClick = { actions.onLaunch(HubTarget.KEY) },
                )
            }
        }
        if (calculation != null) {
            item(key = "calculation") {
                val copyLabel = stringResource(R.string.search_calculation_copy)
                ResultRow(
                    text = stringResource(R.string.search_calculation, calculation),
                    onClickLabel = copyLabel,
                    action = stringResource(R.string.search_calculation_hint),
                    onClick = {
                        scope.launch {
                            clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(copyLabel, calculation)))
                        }
                    },
                )
            }
        }
        itemsIndexed(state.results, key = { _, item -> "result-${item.key.value}" }) { _, item ->
            AppRow(item = item, canAddFavorite = state.canAddFavorite, actions = actions)
        }
        if (calculation == null && state.results.isEmpty() && !state.showHubEntry) {
            item(key = "empty") {
                Text(
                    text = stringResource(R.string.search_no_results),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Dimens.EdgeMargin, vertical = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun AllAppsList(state: SearchUiState, actions: AppActions) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var scrubbing by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
        ) {
            itemsIndexed(state.allApps, key = { _, item -> "app-${item.key.value}" }) { index, item ->
                AppRow(
                    item = item,
                    canAddFavorite = state.canAddFavorite,
                    actions = actions,
                    // Edge fade per item in the draw phase (no full-screen offscreen layer).
                    modifier = Modifier.graphicsLayer { alpha = listState.edgeAlpha(index) },
                )
            }
        }
        if (state.letterPositions.size > 1) {
            AlphabetBar(
                letters = state.letterPositions.keys.toList(),
                // Shield the bar from the back gesture only while it rests or is scrubbed,
                // never while the list itself scrolls.
                excludeBackGesture = scrubbing || !listState.isScrollInProgress,
                onScrubbingChange = {
                    scrubbing = it
                    if (it) {
                        keyboard?.hide()
                        focusManager.clearFocus()
                    }
                },
                onLetter = { letter ->
                    state.letterPositions[letter]?.let { scope.launch { listState.scrollToItem(it) } }
                },
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }
}

/**
 * Alpha for the item at [index]: a row fades as it slides out at the top or bottom edge.
 * Fully visible rows keep full contrast; grey means "not available" elsewhere in Calm.
 */
private fun LazyListState.edgeAlpha(index: Int): Float {
    val info = layoutInfo
    val item = info.visibleItemsInfo.firstOrNull { it.index == index } ?: return 1f
    val cutOff = max(info.viewportStartOffset - item.offset, item.offset + item.size - info.viewportEndOffset)
    return (1f - cutOff.toFloat() / item.size).coerceIn(0.15f, 1f)
}

/**
 * Compact A–Z bar. A tap jumps directly; dragging scrubs once the finger has moved 6 dp, so a
 * horizontal back swipe that starts here is not mistaken for scrubbing.
 */
@Composable
private fun AlphabetBar(
    letters: List<Char>,
    excludeBackGesture: Boolean,
    onScrubbingChange: (Boolean) -> Unit,
    onLetter: (Char) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnLetter by rememberUpdatedState(onLetter)
    val currentOnScrubbingChange by rememberUpdatedState(onScrubbingChange)
    val density = LocalDensity.current
    val slopPx = with(density) { 6.dp.toPx() }
    val maxExclusionPx = with(density) { 200.dp.toPx() } // system limit per edge
    var touchY by remember { mutableFloatStateOf(-1f) }

    val exclusion = if (excludeBackGesture) {
        Modifier.systemGestureExclusion { coordinates ->
            val height = coordinates.size.height.toFloat()
            val center = if (touchY >= 0f) touchY else height / 2f
            val top = (center - maxExclusionPx / 2f).coerceIn(0f, (height - maxExclusionPx).coerceAtLeast(0f))
            Rect(0f, top, coordinates.size.width.toFloat(), min(height, top + maxExclusionPx))
        }
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .fillMaxHeight(0.8f)
            .width(32.dp)
            .then(exclusion)
            .pointerInput(letters) {
                fun select(y: Float) {
                    val index = ((y / size.height) * letters.size).toInt().coerceIn(0, letters.lastIndex)
                    currentOnLetter(letters[index])
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    touchY = down.position.y
                    var scrubbing = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            if (!scrubbing) select(change.position.y)
                            break
                        }
                        if (!scrubbing && abs(change.position.y - down.position.y) > slopPx) {
                            scrubbing = true
                            currentOnScrubbingChange(true)
                        }
                        if (scrubbing) {
                            touchY = change.position.y
                            select(change.position.y)
                            change.consume()
                        }
                    }
                    if (scrubbing) currentOnScrubbingChange(false)
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Equal slots, exactly what [select] divides the height into. With the keyboard open a
        // long alphabet is tighter than the line height: without `unbounded` the last letters
        // got no space and vanished.
        letters.forEach { letter ->
            Text(
                text = letter.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).wrapContentHeight(unbounded = true),
            )
        }
    }
}

/** Everything a row can do; one stable holder instead of four lambdas per row. */
@Stable
private class AppActions(
    val onLaunch: (AppKey) -> Unit,
    val onToggleFavorite: (AppKey) -> Unit,
    /** Key and the confirmation to show ("YouTube ist jetzt ablenkend"). */
    val onMarkDistracting: (AppKey, String) -> Unit,
    val onShowDetails: (AppKey) -> Unit,
    val onToggleHidden: (AppKey) -> Unit,
    val onRemoveShortcut: (AppKey) -> Unit,
    val onRename: (SearchItemUi) -> Unit,
)

/** Tap opens; long-press offers the few things one does with an app, right where it is. */
@Composable
private fun AppRow(
    item: SearchItemUi,
    canAddFavorite: Boolean,
    actions: AppActions,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val label = item.displayLabel()
    Box(modifier) {
        ResultRow(
            text = label,
            onClick = { actions.onLaunch(item.key) },
            onLongClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                menuOpen = true
            },
        )
        // Same menu as on the home screen: above the pressed app, rare entries on top,
        // the favourite toggle last, right above the thumb.
        MenuAbove(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            if (item.isShortcut) {
                // A web app belongs to the browser: marking it would mark the whole browser.
                MenuEntry(stringResource(R.string.search_remove_shortcut)) {
                    menuOpen = false
                    actions.onRemoveShortcut(item.key)
                }
            } else {
                MenuEntry(stringResource(R.string.app_info)) {
                    menuOpen = false
                    actions.onShowDetails(item.key)
                }
                if (!item.isDistracting) {
                    val marked = stringResource(R.string.search_marked_distracting, label)
                    MenuEntry(stringResource(R.string.search_mark_distracting)) {
                        menuOpen = false
                        actions.onMarkDistracting(item.key, marked)
                    }
                }
            }
            MenuEntry(stringResource(R.string.search_rename)) {
                menuOpen = false
                actions.onRename(item)
            }
            MenuEntry(stringResource(if (item.isHidden) R.string.search_unhide else R.string.search_hide)) {
                menuOpen = false
                actions.onToggleHidden(item.key)
            }
            when {
                item.isFavorite -> MenuEntry(stringResource(R.string.search_remove_favorite)) {
                    menuOpen = false
                    actions.onToggleFavorite(item.key)
                }
                canAddFavorite -> MenuEntry(stringResource(R.string.search_add_favorite)) {
                    menuOpen = false
                    actions.onToggleFavorite(item.key)
                }
                // Muted but readable (not Material's 38 % disabled grey): it explains, it is no button.
                else -> MenuEntry(stringResource(R.string.search_favorites_full), enabled = false) {}
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ResultRow(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onClickLabel: String? = null,
    /** Muted addition at the end of the row, where the text alone does not say what a tap does. */
    action: String? = null,
    onLongClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .padding(start = Dimens.EdgeMargin, end = Dimens.EdgeMargin + 16.dp)
            .fillMaxWidth()
            .height(Dimens.RowHeight)
            .combinedClickable(
                onClickLabel = onClickLabel,
                onLongClickLabel = if (onLongClick != null) stringResource(R.string.row_menu) else null,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (action != null) {
            Text(
                text = action,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onGo: () -> Unit,
    focusRequester: FocusRequester,
) {
    Row(
        modifier = Modifier
            .padding(horizontal = Dimens.EdgeMargin, vertical = 12.dp)
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(start = 18.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_search),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        // The hint lives inside the field's decoration so it belongs to the field for
        // TalkBack; as a sibling underneath, the field covered it and it was never read.
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onBackground),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.onBackground),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Go,
            ),
            keyboardActions = KeyboardActions(onGo = { onGo() }),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search_hint),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    innerTextField()
                }
            },
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester),
        )
        if (query.isNotEmpty()) {
            IconButton(
                onClick = {
                    onQueryChange("")
                    focusRequester.requestFocus()
                },
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.search_clear),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/** A name of one's own; "Originalname" brings the app's own name back. */
@Composable
private fun RenameDialog(item: SearchItemUi, onSave: (String?) -> Unit, onDismiss: () -> Unit) {
    var text by remember(item.key) {
        mutableStateOf(TextFieldValue(item.label, selection = TextRange(0, item.label.length)))
    }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.search_rename_title)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.text.length <= SettingsCodec.MAX_LABEL) text = it },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSave(text.text) }),
                modifier = Modifier.focusRequester(focusRequester),
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(text.text) }) { Text(stringResource(R.string.search_rename_save)) }
        },
        dismissButton = {
            if (item.isRenamed) {
                TextButton(onClick = { onSave(null) }) { Text(stringResource(R.string.search_rename_reset)) }
            } else {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_cancel)) }
            }
        },
    )
}

@Composable
private fun SearchItemUi.displayLabel(): String =
    if (isWorkProfile) stringResource(R.string.app_label_work, label) else label

@Preview(widthDp = 360, heightDp = 780)
@Composable
private fun SearchScreenPreview() {
    val apps = listOf("Aegis", "Bitwarden", "Kalender", "Kilo", "Klarheit", "Telefon").map {
        io.github.skavos.calmlauncher.data.apps.AppEntry(AppKey.of("preview.$it", "Main", 0), it)
    }
    CalmTheme {
        SearchScreen(
            state = SearchUiState.from("k", apps),
            query = "k",
            onQueryChange = {},
            onLaunch = {},
            onLaunchBestMatch = {},
            onToggleFavorite = {},
            onMarkDistracting = {},
            onUndoMarkDistracting = {},
            onShowDetails = {},
            onToggleHidden = {},
            onRemoveShortcut = {},
            onRename = { _, _ -> },
            onClose = {},
        )
    }
}
