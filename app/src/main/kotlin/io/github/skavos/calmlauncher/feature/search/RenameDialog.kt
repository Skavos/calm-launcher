package io.github.skavos.calmlauncher.feature.search

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import io.github.skavos.calmlauncher.R
import io.github.skavos.calmlauncher.data.settings.SettingsCodec

/** A name of one's own; "Originalname" brings the app's own name back. */
@Composable
internal fun RenameDialog(item: SearchItemUi, onSave: (String?) -> Unit, onDismiss: () -> Unit) {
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
