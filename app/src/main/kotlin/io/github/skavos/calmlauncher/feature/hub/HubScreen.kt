package io.github.skavos.calmlauncher.feature.hub

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.skavos.calmlauncher.R
import io.github.skavos.calmlauncher.core.designsystem.CalmTheme
import io.github.skavos.calmlauncher.core.designsystem.Dimens
import io.github.skavos.calmlauncher.core.designsystem.UndoSnackbarHost
import io.github.skavos.calmlauncher.core.designsystem.offerUndo
import kotlinx.coroutines.launch

/** The silent hub: reached deliberately, read at the user's pace, never announced by a counter. */
@Composable
fun HubScreen(
    state: HubUiState,
    hasAccess: Boolean,
    onOpen: (HubItemUi) -> Unit,
    onDismiss: (String) -> Unit,
    onClearApp: (String) -> Unit,
    onClearAll: () -> Unit,
    onUndo: () -> Unit,
    onGrantAccess: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)
    // Deleting is final otherwise (RAM only, no trash), so each delete can be taken back briefly.
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clearedMessage = stringResource(R.string.hub_cleared)
    val undoLabel = stringResource(R.string.undo)
    val currentUndo by rememberUpdatedState(onUndo)
    fun withUndo(delete: () -> Unit): () -> Unit = {
        delete()
        scope.launch { snackbar.offerUndo(clearedMessage, undoLabel) { currentUndo() } }
    }
    Box(modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = Dimens.EdgeMargin, end = 12.dp, top = 16.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.hub_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onClose) { Text(stringResource(R.string.settings_done)) }
                }
            }
            // On its own line: next to the title it left no room for "Benachrichtigungen", and
            // it sat right beside "Fertig". One app has its own "Löschen" already.
            if (state.groups.size > 1) {
                item {
                    Row(Modifier.fillMaxWidth().padding(end = 12.dp), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = withUndo(onClearAll)) { Text(stringResource(R.string.hub_clear_all)) }
                    }
                }
            }
            if (!hasAccess) {
                item {
                    Column(
                        Modifier
                            .padding(horizontal = Dimens.EdgeMargin)
                            .fillMaxWidth()
                            .clickable(onClick = onGrantAccess)
                            .padding(vertical = 12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.hub_no_access_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = stringResource(R.string.hub_no_access_text),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (state.isLoaded && state.isEmpty && hasAccess) {
                item {
                    Text(
                        text = stringResource(R.string.hub_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = Dimens.EdgeMargin, vertical = 12.dp),
                    )
                }
            }
            state.groups.forEach { group ->
                item(key = "group-${group.packageName}") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = Dimens.EdgeMargin, end = 12.dp, top = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = group.appLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = withUndo { onClearApp(group.packageName) }) {
                            Text(stringResource(R.string.hub_clear_app), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                items(group.items, key = { "item-${it.key}" }) { item ->
                    HubItemRow(item = item, onOpen = { onOpen(item) }, onDismiss = withUndo { onDismiss(item.key) })
                }
            }
        }
        UndoSnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun HubItemRow(item: HubItemUi, onOpen: () -> Unit, onDismiss: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.RowHeight)
            .clickable(onClick = onOpen)
            .padding(start = Dimens.EdgeMargin, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            if (item.title.isNotBlank()) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (item.text.isNotBlank()) {
                Text(
                    text = item.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = item.time,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        IconButton(onClick = onDismiss) {
            Icon(painter = painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.hub_clear_app))
        }
    }
}

@Preview(widthDp = 360, heightDp = 780)
@Composable
private fun HubScreenPreview() {
    CalmTheme {
        HubScreen(
            state = HubUiState(
                groups = listOf(
                    HubGroupUi(
                        packageName = "preview.video",
                        appLabel = "Video",
                        items = listOf(
                            HubItemUi("1", "preview.video", "Neues Video", "Ein Kanal, dem du folgst, hat etwas hochgeladen.", "09:12"),
                            HubItemUi("2", "preview.video", "Empfehlung", "Das könnte dir gefallen.", "gestern, 21:40"),
                        ),
                    ),
                ),
                isLoaded = true,
            ),
            hasAccess = true,
            onOpen = {},
            onDismiss = {},
            onClearApp = {},
            onClearAll = {},
            onUndo = {},
            onGrantAccess = {},
            onClose = {},
        )
    }
}
