package io.github.skavos.calmlauncher.feature.settings

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.skavos.calmlauncher.R
import io.github.skavos.calmlauncher.core.designsystem.CalmTheme
import io.github.skavos.calmlauncher.core.designsystem.Dimens
import io.github.skavos.calmlauncher.core.gesture.SwipeDirection
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.notifications.HubTarget

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    isDefaultHome: Boolean,
    isAccessibilityServiceEnabled: Boolean,
    hasUsageAccess: Boolean,
    hasNotificationAccess: Boolean,
    onToggleFavorite: (AppKey) -> Unit,
    onMoveFavorite: (AppKey, Int) -> Unit,
    onSetSwipeTarget: (SwipeDirection, AppKey?) -> Unit,
    onSetDefaultHome: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onToggleDistracting: (String) -> Unit,
    onSetShowScreenTime: (Boolean) -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    onToggleCollected: (String) -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var picking by rememberSaveable { mutableStateOf<SwipeDirection?>(null) }
    var pickingDistracting by rememberSaveable { mutableStateOf(false) }
    var pickingCollected by rememberSaveable { mutableStateOf(false) }

    BackHandler {
        when {
            picking != null -> picking = null
            pickingDistracting -> pickingDistracting = false
            pickingCollected -> pickingCollected = false
            else -> onClose()
        }
    }

    if (pickingDistracting) {
        PackagePicker(
            title = stringResource(R.string.settings_distracting_apps),
            hint = stringResource(R.string.settings_distracting_hint),
            packages = state.packages,
            isChecked = { it.isChecked },
            isEnabled = { true },
            onToggle = onToggleDistracting,
            onDone = { pickingDistracting = false },
            modifier = modifier,
        )
        return
    }
    if (pickingCollected) {
        PackagePicker(
            title = stringResource(R.string.settings_collected_apps),
            hint = stringResource(R.string.settings_collected_hint),
            packages = state.packages,
            isChecked = { it.isCollected },
            // Distracting apps are always collected.
            isEnabled = { !it.isChecked },
            onToggle = onToggleCollected,
            onDone = { pickingCollected = false },
            modifier = modifier,
        )
        return
    }

    val target = picking
    if (target != null) {
        SwipeTargetPicker(
            direction = target,
            apps = state.allApps,
            onPick = { key ->
                onSetSwipeTarget(target, key)
                picking = null
            },
            modifier = modifier,
        )
        return
    }

    SettingsList(modifier) {
        item {
            Header(title = stringResource(R.string.settings_title), onDone = onClose)
        }
        if (!isDefaultHome) {
            item {
                ValueRow(title = stringResource(R.string.settings_default_home), value = null, onClick = onSetDefaultHome)
            }
        }

        sectionTitle { stringResource(R.string.settings_favorites_title, state.favorites.size, state.maxFavorites) }
        if (state.isLoaded && state.favorites.isEmpty()) {
            item { MutedText(stringResource(R.string.settings_favorites_empty, state.maxFavorites)) }
        }
        itemsIndexed(state.favorites, key = { _, app -> "favorite-${app.key.value}" }) { index, app ->
            FavoriteEditRow(
                app = app,
                canMoveUp = index > 0,
                canMoveDown = index < state.favorites.lastIndex,
                onMove = { offset -> onMoveFavorite(app.key, offset) },
                onRemove = { onToggleFavorite(app.key) },
            )
        }

        sectionTitle { stringResource(R.string.settings_gestures_title) }
        item {
            ValueRow(
                title = stringResource(R.string.settings_swipe_right),
                value = when {
                    state.swipeRightIsHub -> stringResource(R.string.hub_title)
                    else -> state.swipeRightLabel ?: stringResource(R.string.settings_swipe_none)
                },
                onClick = { picking = SwipeDirection.Right },
            )
        }
        item {
            ValueRow(
                title = stringResource(R.string.settings_swipe_left),
                value = when {
                    state.swipeLeftIsHub -> stringResource(R.string.hub_title)
                    else -> state.swipeLeftLabel ?: stringResource(R.string.settings_swipe_none)
                },
                onClick = { picking = SwipeDirection.Left },
            )
        }

        sectionTitle { stringResource(R.string.settings_distraction_title) }
        item {
            ValueRow(
                title = stringResource(R.string.settings_distracting_apps),
                value = if (state.distractingCount == 0) {
                    stringResource(R.string.settings_distracting_none)
                } else {
                    pluralStringResource(R.plurals.settings_distracting_count, state.distractingCount, state.distractingCount)
                },
                onClick = { pickingDistracting = true },
            )
        }
        item {
            ValueRow(
                title = stringResource(R.string.settings_usage_access),
                value = stringResource(if (hasUsageAccess) R.string.settings_usage_access_on else R.string.settings_usage_access_off),
                onClick = onOpenUsageAccessSettings,
            )
        }
        item {
            SwitchRow(
                title = stringResource(R.string.settings_show_screen_time),
                checked = state.showScreenTime,
                onCheckedChange = onSetShowScreenTime,
            )
        }

        sectionTitle { stringResource(R.string.settings_notifications_title) }
        item {
            ValueRow(
                title = stringResource(R.string.settings_notification_access),
                value = stringResource(
                    if (hasNotificationAccess) R.string.settings_notification_access_on else R.string.settings_notification_access_off,
                ),
                onClick = onOpenNotificationAccessSettings,
            )
        }
        item {
            ValueRow(
                title = stringResource(R.string.settings_collected_apps),
                value = if (state.collectedCount == 0) {
                    stringResource(R.string.settings_collected_none)
                } else {
                    pluralStringResource(R.plurals.settings_collected_count, state.collectedCount, state.collectedCount)
                },
                onClick = { pickingCollected = true },
            )
        }

        sectionTitle { stringResource(R.string.settings_accessibility_title) }
        item {
            ValueRow(
                title = stringResource(R.string.settings_accessibility_service),
                value = stringResource(
                    if (isAccessibilityServiceEnabled) R.string.settings_accessibility_on else R.string.settings_accessibility_off,
                ),
                onClick = onOpenAccessibilitySettings,
            )
        }

        sectionTitle { stringResource(R.string.settings_backup_title) }
        item {
            ValueRow(
                title = stringResource(R.string.settings_export),
                value = stringResource(R.string.settings_export_hint),
                onClick = onExport,
            )
        }
        item {
            ValueRow(
                title = stringResource(R.string.settings_import),
                value = stringResource(R.string.settings_import_hint),
                onClick = onImport,
            )
        }

        sectionTitle { stringResource(R.string.settings_all_apps) }
        items(state.allApps, key = { "app-${it.key.value}" }) { app ->
            AppCheckRow(
                app = app,
                enabled = app.isFavorite || state.canAddFavorite,
                onToggle = { onToggleFavorite(app.key) },
            )
        }
    }
}

/** Multi-select of up to [SettingsUiState.maxTools] related apps for one favourite's pop-up. */
@Composable
fun ToolEditorScreen(
    state: SettingsUiState,
    favorite: AppKey,
    onToggleTool: (favorite: AppKey, tool: AppKey) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)
    val favoriteRow = state.allApps.firstOrNull { it.key == favorite }
    val selected = state.tools[favorite].orEmpty()
    val canAdd = selected.size < state.maxTools
    SettingsList(modifier) {
        item {
            Header(
                title = stringResource(R.string.tools_title, favoriteRow?.displayLabel().orEmpty()),
                onDone = onClose,
            )
        }
        item { MutedText(stringResource(R.string.tools_hint, state.maxTools)) }
        items(state.allApps.filter { it.key != favorite }, key = { "tool-${it.key.value}" }) { app ->
            val checked = app.key in selected
            AppCheckRow(
                app = app.copy(isFavorite = checked),
                enabled = checked || canAdd,
                onToggle = { onToggleTool(favorite, app.key) },
            )
        }
    }
}

/** Multi-select over whole packages (distracting apps, apps collected in the hub). */
@Composable
private fun PackagePicker(
    title: String,
    hint: String,
    packages: List<PackageRowUi>,
    isChecked: (PackageRowUi) -> Boolean,
    isEnabled: (PackageRowUi) -> Boolean,
    onToggle: (String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsList(modifier) {
        item { Header(title = title, onDone = onDone) }
        item { MutedText(hint) }
        items(packages, key = { "package-${it.packageName}" }) { row ->
            CheckRow(
                label = row.label,
                checked = isChecked(row),
                enabled = isEnabled(row),
                onToggle = { onToggle(row.packageName) },
            )
        }
    }
}

@Composable
private fun SwipeTargetPicker(
    direction: SwipeDirection,
    apps: List<AppRowUi>,
    onPick: (AppKey?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = stringResource(
        if (direction == SwipeDirection.Left) R.string.settings_swipe_left else R.string.settings_swipe_right,
    )
    SettingsList(modifier) {
        item { Header(title = title, onDone = null) }
        item { ValueRow(title = stringResource(R.string.settings_swipe_none), value = null, onClick = { onPick(null) }) }
        item { ValueRow(title = stringResource(R.string.hub_title), value = null, onClick = { onPick(HubTarget.KEY) }) }
        items(apps, key = { "pick-${it.key.value}" }) { app ->
            ValueRow(title = app.displayLabel(), value = null, onClick = { onPick(app.key) })
        }
    }
}

@Composable
private fun SettingsList(modifier: Modifier = Modifier, content: LazyListScope.() -> Unit) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        content = content,
    )
}

private fun LazyListScope.sectionTitle(text: @Composable () -> String) {
    item {
        Text(
            text = text(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = Dimens.EdgeMargin, end = Dimens.EdgeMargin, top = 28.dp, bottom = 4.dp),
        )
    }
}

@Composable
private fun Header(title: String, onDone: (() -> Unit)?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Dimens.EdgeMargin, end = 12.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        if (onDone != null) {
            TextButton(onClick = onDone) { Text(stringResource(R.string.settings_done)) }
        }
    }
}

@Composable
private fun MutedText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp),
    )
}

@Composable
private fun ValueRow(title: String, value: String?, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .padding(horizontal = Dimens.EdgeMargin)
            .fillMaxWidth()
            .heightIn(min = Dimens.RowHeight)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (value != null) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FavoriteEditRow(
    app: AppRowUi,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMove: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier
            .padding(start = Dimens.EdgeMargin, end = 12.dp)
            .fillMaxWidth()
            .heightIn(min = Dimens.RowHeight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = app.displayLabel(),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        RowIcon(R.drawable.ic_arrow_up, stringResource(R.string.action_move_up), enabled = canMoveUp) { onMove(-1) }
        RowIcon(R.drawable.ic_arrow_down, stringResource(R.string.action_move_down), enabled = canMoveDown) { onMove(1) }
        RowIcon(R.drawable.ic_close, stringResource(R.string.action_remove), enabled = true, onClick = onRemove)
    }
}

@Composable
private fun RowIcon(@DrawableRes icon: Int, description: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(painter = painterResource(icon), contentDescription = description)
    }
}

@Composable
private fun AppCheckRow(app: AppRowUi, enabled: Boolean, onToggle: () -> Unit) {
    CheckRow(label = app.displayLabel(), checked = app.isFavorite, enabled = enabled, onToggle = onToggle)
}

@Composable
private fun CheckRow(label: String, checked: Boolean, enabled: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .padding(start = Dimens.EdgeMargin, end = 12.dp)
            .fillMaxWidth()
            .heightIn(min = Dimens.RowHeight)
            .clickable(enabled = enabled, onClick = onToggle),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = if (enabled) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Checkbox(
            checked = checked,
            onCheckedChange = null, // the whole row is the touch target
            enabled = enabled,
            colors = CheckboxDefaults.colors(
                checkedColor = MaterialTheme.colorScheme.onBackground,
                uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                checkmarkColor = MaterialTheme.colorScheme.background,
            ),
        )
    }
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .padding(start = Dimens.EdgeMargin, end = Dimens.EdgeMargin)
            .fillMaxWidth()
            .heightIn(min = Dimens.RowHeight)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = null, // the whole row is the touch target
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.background,
                checkedTrackColor = MaterialTheme.colorScheme.onBackground,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.background,
                uncheckedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
    }
}

@Composable
private fun AppRowUi.displayLabel(): String =
    if (isWorkProfile) stringResource(R.string.app_label_work, label) else label

@Preview(widthDp = 360, heightDp = 780)
@Composable
private fun SettingsScreenPreview() {
    val apps = listOf("Kalender", "Kamera", "Karten", "Notizen", "Tasks", "Telefon").map {
        AppRowUi(AppKey.of("preview.$it", "Main", 0), it, isFavorite = it in setOf("Kamera", "Telefon"))
    }
    CalmTheme {
        SettingsScreen(
            state = SettingsUiState(
                favorites = apps.filter { it.isFavorite },
                allApps = apps,
                swipeLeftLabel = "Kalender",
                swipeRightLabel = "Tasks",
                maxFavorites = 7,
                isLoaded = true,
            ),
            isDefaultHome = false,
            isAccessibilityServiceEnabled = false,
            hasUsageAccess = false,
            hasNotificationAccess = false,
            onToggleFavorite = {},
            onMoveFavorite = { _, _ -> },
            onSetSwipeTarget = { _, _ -> },
            onSetDefaultHome = {},
            onOpenAccessibilitySettings = {},
            onToggleDistracting = {},
            onSetShowScreenTime = {},
            onOpenUsageAccessSettings = {},
            onToggleCollected = {},
            onOpenNotificationAccessSettings = {},
            onExport = {},
            onImport = {},
            onClose = {},
        )
    }
}
