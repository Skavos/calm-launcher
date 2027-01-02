package io.github.skavos.calmlauncher.feature.hub

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.skavos.calmlauncher.R
import io.github.skavos.calmlauncher.core.designsystem.Dimens
import io.github.skavos.calmlauncher.core.designsystem.UndoSnackbarHost
import io.github.skavos.calmlauncher.core.designsystem.offerUndo
import io.github.skavos.calmlauncher.feature.page.ActionRow
import io.github.skavos.calmlauncher.feature.page.PageFrame
import io.github.skavos.calmlauncher.feature.page.RowButton
import io.github.skavos.calmlauncher.feature.stage.LocalStageMetrics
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
    val metrics = LocalStageMetrics.current
    Box(modifier.fillMaxSize()) {
        PageFrame(stringResource(R.string.tile_hub), onLeave = onClose) {
            if (!hasAccess) {
                item {
                    ActionRow(stringResource(R.string.hub_no_access_title), stringResource(R.string.hub_no_access_text), onGrantAccess)
                }
            }
            if (state.isLoaded && state.isEmpty && hasAccess) {
                item {
                    Text(
                        text = stringResource(R.string.hub_empty),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = Dimens.EdgeMargin, vertical = 18.dp),
                    )
                }
            }
            state.groups.forEach { group ->
                item(key = "group-${group.packageName}") {
                    Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = group.appLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f).padding(start = Dimens.EdgeMargin).semantics { heading() },
                        )
                        Clear(stringResource(R.string.hub_clear_app), withUndo { onClearApp(group.packageName) })
                    }
                }
                items(group.items, key = { "item-${it.key}" }) { item ->
                    HubItemRow(item = item, onOpen = { onOpen(item) }, onDismiss = withUndo { onDismiss(item.key) })
                }
            }
            // After the last one, where one has read them all. One app has its own "Löschen" already.
            if (state.groups.size > 1) {
                item(key = "clear-all") {
                    Box(Modifier.fillMaxWidth().padding(top = 18.dp), Alignment.CenterEnd) {
                        Clear(stringResource(R.string.hub_clear_all), withUndo(onClearAll))
                    }
                }
            }
        }
        UndoSnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = (metrics.height - metrics.fieldTop + 8).dp)
                .padding(horizontal = 16.dp),
        )
    }
}

@Composable
private fun Clear(text: String, onClick: () -> Unit) {
    Box(
        Modifier
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Dimens.EdgeMargin),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground)
    }
}

@Composable
private fun HubItemRow(item: HubItemUi, onOpen: () -> Unit, onDismiss: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.RowHeight)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(start = Dimens.EdgeMargin, end = 12.dp, top = 9.dp, bottom = 9.dp),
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
                    color = MaterialTheme.colorScheme.onBackground,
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
        RowButton(R.drawable.ic_close, stringResource(R.string.hub_clear_app), onDismiss)
    }
}
