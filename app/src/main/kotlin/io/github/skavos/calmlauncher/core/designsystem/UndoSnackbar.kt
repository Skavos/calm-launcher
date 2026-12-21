package io.github.skavos.calmlauncher.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** A quiet confirmation in Calm's colours (raised grey, not Material's bright inverse bar). */
@Composable
fun UndoSnackbarHost(hostState: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        Snackbar(
            snackbarData = data,
            shape = RoundedCornerShape(16.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onBackground,
            actionColor = MaterialTheme.colorScheme.onBackground,
        )
    }
}

/**
 * Shows [message] with [actionLabel] for a few seconds and runs [onUndo] if it was tapped.
 * A newer message replaces an older one, so only the latest action can be undone.
 */
suspend fun SnackbarHostState.offerUndo(message: String, actionLabel: String, onUndo: () -> Unit) {
    currentSnackbarData?.dismiss()
    val result = showSnackbar(message = message, actionLabel = actionLabel, duration = SnackbarDuration.Short)
    if (result == SnackbarResult.ActionPerformed) onUndo()
}
