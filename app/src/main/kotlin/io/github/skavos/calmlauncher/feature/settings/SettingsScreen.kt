package io.github.skavos.calmlauncher.feature.settings

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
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
import io.github.skavos.calmlauncher.core.designsystem.PrimaryButton
import io.github.skavos.calmlauncher.core.gesture.SwipeDirection
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.focus.CurboxGroup
import io.github.skavos.calmlauncher.data.moments.Moment
import io.github.skavos.calmlauncher.data.notifications.HubTarget
import io.github.skavos.calmlauncher.data.settings.LauncherSettings

/** What the system currently allows; only missing items are shown under "Noch einrichten". */
@Immutable
data class SetupStatus(
    val isDefaultHome: Boolean = true,
    val isAccessibilityServiceEnabled: Boolean = true,
    val hasUsageAccess: Boolean = true,
    val hasNotificationAccess: Boolean = true,
    val hasCalendarAccess: Boolean = true,
)

private enum class SettingsPage { Main, Favorites, Gestures, Distracting, Collect, More, Hidden, Night, NightAllowed, Times, Upcoming, Focus }

private enum class TimeField { Bedtime, Wake }

/**
 * Settings, kept small on purpose: nine entries on the main page, details one level deeper.
 * Missing permissions appear on top as plain-language tasks and disappear once done.
 */
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    setup: SetupStatus,
    onToggleFavorite: (AppKey) -> Unit,
    onMoveFavorite: (AppKey, Int) -> Unit,
    onSetSwipeTarget: (SwipeDirection, AppKey?) -> Unit,
    onToggleDistracting: (String) -> Unit,
    onToggleCollected: (String) -> Unit,
    onToggleHidden: (AppKey) -> Unit,
    onSetShowScreenTime: (Boolean) -> Unit,
    onSetShowStatusBar: (Boolean) -> Unit,
    onApplyLockScreen: () -> Unit,
    onSetNightRest: (Boolean) -> Unit,
    onSetBedtime: (Int) -> Unit,
    onSetWakeTime: (Int) -> Unit,
    onSetFreeDays: (Boolean) -> Unit,
    onSetMomentShown: (Moment, Boolean) -> Unit,
    onSetShowNextEvent: (Boolean) -> Unit,
    onSetKeepJournal: (Boolean) -> Unit,
    onSaveJournal: () -> Unit,
    onAllowCalendar: () -> Unit,
    onToggleAlwaysAllowed: (String) -> Unit,
    onOpenFocus: () -> Unit,
    onStartFocus: () -> Unit,
    onStopFocus: () -> Unit,
    onSetFocusMinutes: (Int) -> Unit,
    onSelectCurboxGroup: (CurboxGroup?) -> Unit,
    onConnectCurbox: () -> Unit,
    onAddTile: (String) -> Unit,
    onSetDefaultHome: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    /** Opened from the "Fokus" tile while a session runs. */
    startOnFocus: Boolean = false,
) {
    var page by rememberSaveable { mutableStateOf(if (startOnFocus) SettingsPage.Focus else SettingsPage.Main) }
    // Curbox may have been installed, allowed or changed since the last visit.
    LaunchedEffect(page == SettingsPage.Focus) { if (page == SettingsPage.Focus) onOpenFocus() }
    var picking by rememberSaveable { mutableStateOf<SwipeDirection?>(null) }
    var pickingTime by rememberSaveable { mutableStateOf<TimeField?>(null) }
    var confirmLockScreen by rememberSaveable { mutableStateOf(false) }
    val toMain = { page = SettingsPage.Main }
    // The sleep times belong to two pages; back leads to the one they were opened from.
    var timesFrom by rememberSaveable { mutableStateOf(SettingsPage.Night) }
    val openTimes = {
        timesFrom = page
        page = SettingsPage.Times
    }
    // Kept here so that coming back from a page lands where one left the list.
    val mainListState = rememberLazyListState()

    BackHandler {
        when {
            picking != null -> picking = null
            page == SettingsPage.NightAllowed -> page = SettingsPage.Night
            page == SettingsPage.Times -> page = timesFrom
            page != SettingsPage.Main -> page = SettingsPage.Main
            else -> onClose()
        }
    }

    val direction = picking
    if (direction != null) {
        SwipeTargetPicker(
            direction = direction,
            selected = if (direction == SwipeDirection.Left) state.swipeLeft else state.swipeRight,
            apps = state.allApps,
            onPick = { key ->
                onSetSwipeTarget(direction, key)
                picking = null
            },
            onBack = { picking = null },
            modifier = modifier,
        )
        return
    }

    when (page) {
        SettingsPage.Main -> MainPage(
            state = state,
            setup = setup,
            onOpen = { page = it },
            onSetDefaultHome = onSetDefaultHome,
            onOpenAccessibilitySettings = onOpenAccessibilitySettings,
            onOpenUsageAccessSettings = onOpenUsageAccessSettings,
            onOpenNotificationAccessSettings = onOpenNotificationAccessSettings,
            onAllowCalendar = onAllowCalendar,
            onOpenAppInfo = onOpenAppInfo,
            onClose = onClose,
            listState = mainListState,
            modifier = modifier,
        )

        SettingsPage.Favorites -> FavoritesPage(
            state = state,
            onToggleFavorite = onToggleFavorite,
            onMoveFavorite = onMoveFavorite,
            onBack = toMain,
            modifier = modifier,
        )

        SettingsPage.Gestures -> SettingsList(modifier) {
            item { Header(stringResource(R.string.settings_gestures), onBack = toMain) }
            item {
                ValueRow(
                    title = stringResource(R.string.settings_swipe_right),
                    value = swipeLabel(state.swipeRightIsHub, state.swipeRightLabel),
                    onClick = { picking = SwipeDirection.Right },
                    showChevron = true,
                )
            }
            item {
                ValueRow(
                    title = stringResource(R.string.settings_swipe_left),
                    value = swipeLabel(state.swipeLeftIsHub, state.swipeLeftLabel),
                    onClick = { picking = SwipeDirection.Left },
                    showChevron = true,
                )
            }
            item { MutedText(stringResource(R.string.settings_gestures_fixed)) }
        }

        SettingsPage.Distracting -> PackagePicker(
            title = stringResource(R.string.settings_distracting),
            hint = stringResource(R.string.settings_distracting_hint),
            packages = state.packages,
            isChecked = { it.isChecked },
            isEnabled = { true },
            onToggle = onToggleDistracting,
            showSuggestions = true,
            onBack = toMain,
            modifier = modifier,
        )

        SettingsPage.Collect -> PackagePicker(
            title = stringResource(R.string.settings_collect),
            hint = stringResource(R.string.settings_collect_hint),
            packages = state.packages,
            isChecked = { it.isCollected },
            // Distracting apps are always collected.
            isEnabled = { !it.isChecked },
            onToggle = onToggleCollected,
            onBack = toMain,
            modifier = modifier,
            top = if (state.hubTileAdded) {
                null
            } else {
                {
                    item {
                        ValueRow(
                            title = stringResource(R.string.settings_tile_add),
                            value = stringResource(R.string.settings_collect_tile_value),
                            onClick = { onAddTile(LauncherSettings.TILE_HUB) },
                        )
                    }
                }
            },
        )

        SettingsPage.More -> SettingsList(modifier) {
            item { Header(stringResource(R.string.settings_more), onBack = toMain) }
            item {
                SwitchRow(
                    title = stringResource(R.string.settings_screen_time),
                    checked = state.showScreenTime,
                    onCheckedChange = onSetShowScreenTime,
                )
            }
            item {
                SwitchRow(
                    title = stringResource(R.string.settings_status_bar),
                    checked = state.showStatusBar,
                    onCheckedChange = onSetShowStatusBar,
                )
            }
            item {
                ValueRow(
                    title = stringResource(R.string.settings_lock_screen),
                    value = stringResource(R.string.settings_lock_screen_hint),
                    onClick = { confirmLockScreen = true },
                )
            }
            sectionTitle { stringResource(R.string.settings_permissions) }
            item { PermissionRow(R.string.settings_perm_home, setup.isDefaultHome, onSetDefaultHome) }
            item {
                PermissionRow(R.string.settings_perm_accessibility, setup.isAccessibilityServiceEnabled, onOpenAccessibilitySettings)
            }
            item { PermissionRow(R.string.settings_perm_usage, setup.hasUsageAccess, onOpenUsageAccessSettings) }
            item {
                PermissionRow(R.string.settings_perm_notifications, setup.hasNotificationAccess, onOpenNotificationAccessSettings)
            }
            item { PermissionRow(R.string.settings_perm_calendar, setup.hasCalendarAccess, onAllowCalendar) }
            sectionTitle { stringResource(R.string.settings_journal_title) }
            item {
                SwitchRow(
                    title = stringResource(R.string.settings_journal),
                    value = stringResource(R.string.settings_journal_hint),
                    checked = state.keepJournal,
                    onCheckedChange = onSetKeepJournal,
                )
            }
            item {
                ValueRow(
                    title = stringResource(R.string.settings_journal_save),
                    value = stringResource(R.string.settings_journal_save_hint),
                    onClick = onSaveJournal,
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
        }

        SettingsPage.Night -> SettingsList(modifier) {
            item { Header(stringResource(R.string.settings_night), onBack = toMain) }
            item {
                SwitchRow(
                    title = stringResource(R.string.settings_night_switch),
                    checked = state.nightRestEnabled,
                    onCheckedChange = onSetNightRest,
                )
            }
            item { TimesRow(state, openTimes) }
            item {
                ValueRow(
                    title = stringResource(R.string.settings_night_allowed),
                    value = state.packages.filter { it.isAlwaysAllowed }.joinToString(", ") { it.label }
                        .ifEmpty { stringResource(R.string.settings_night_allowed_none) },
                    onClick = { page = SettingsPage.NightAllowed },
                    showChevron = true,
                )
            }
            item { MutedText(stringResource(R.string.settings_night_hint)) }
        }

        SettingsPage.NightAllowed -> PackagePicker(
            title = stringResource(R.string.settings_night_allowed),
            hint = stringResource(R.string.settings_night_allowed_hint),
            packages = state.packages,
            isChecked = { it.isAlwaysAllowed },
            isEnabled = { true },
            onToggle = onToggleAlwaysAllowed,
            onBack = { page = SettingsPage.Night },
            modifier = modifier,
        )

        SettingsPage.Times -> SettingsList(modifier) {
            item { Header(stringResource(R.string.settings_times), onBack = { page = timesFrom }) }
            item {
                ValueRow(
                    title = stringResource(R.string.settings_bedtime),
                    value = state.bedtimeLabel,
                    onClick = { pickingTime = TimeField.Bedtime },
                )
            }
            item {
                ValueRow(
                    title = stringResource(R.string.settings_wake),
                    value = state.wakeLabel,
                    onClick = { pickingTime = TimeField.Wake },
                )
            }
            state.freeDays?.let { free ->
                item {
                    SwitchRow(
                        title = stringResource(R.string.settings_free_days, free.days),
                        value = stringResource(R.string.settings_times_summary, free.bedtimeLabel, free.wakeLabel),
                        checked = free.isEnabled,
                        onCheckedChange = onSetFreeDays,
                    )
                }
            }
            item { MutedText(stringResource(R.string.settings_times_hint)) }
        }

        SettingsPage.Upcoming -> SettingsList(modifier) {
            item { Header(stringResource(R.string.settings_upcoming), onBack = toMain) }
            item {
                SwitchRow(
                    title = stringResource(R.string.settings_next_event),
                    checked = state.showNextEvent,
                    onCheckedChange = onSetShowNextEvent,
                )
            }
            if (state.showNextEvent && !setup.hasCalendarAccess) {
                item { SetupRow(R.string.settings_setup_calendar, R.string.settings_setup_calendar_hint, onAllowCalendar) }
            }
            sectionTitle { stringResource(R.string.settings_moments_title) }
            items(state.moments, key = { "moment-${it.moment.name}" }) { row ->
                SwitchRow(
                    title = stringResource(row.moment.title()),
                    value = row.hint(setup.hasCalendarAccess),
                    checked = row.isShown,
                    onCheckedChange = { onSetMomentShown(row.moment, it) },
                )
            }
            item { MutedText(stringResource(R.string.settings_moments_hint)) }
            item { TimesRow(state, openTimes) }
        }

        SettingsPage.Focus -> FocusPage(
            focus = state.focus,
            onStart = onStartFocus,
            onStop = onStopFocus,
            onSetMinutes = onSetFocusMinutes,
            onSelectGroup = onSelectCurboxGroup,
            onConnectCurbox = onConnectCurbox,
            onAddTile = { onAddTile(LauncherSettings.TILE_FOCUS) },
            onBack = toMain,
            modifier = modifier,
        )

        SettingsPage.Hidden -> SettingsList(modifier) {
            item { Header(stringResource(R.string.settings_hidden), onBack = toMain) }
            item { MutedText(stringResource(R.string.settings_hidden_hint)) }
            items(state.hideableApps, key = { "hidden-${it.key.value}" }) { row ->
                CheckRow(
                    label = row.displayLabel(),
                    checked = row.isHidden,
                    // Distracting apps are hidden anyway; untick them under "Ablenkende Apps".
                    enabled = !row.isDistracting,
                    onToggle = { onToggleHidden(row.key) },
                )
            }
        }
    }

    val field = pickingTime
    if (field != null) {
        TimeDialog(
            title = stringResource(if (field == TimeField.Bedtime) R.string.settings_bedtime else R.string.settings_wake),
            initialMinute = if (field == TimeField.Bedtime) state.bedtimeMinute else state.wakeMinute,
            onConfirm = { minute ->
                if (field == TimeField.Bedtime) onSetBedtime(minute) else onSetWakeTime(minute)
                pickingTime = null
            },
            onDismiss = { pickingTime = null },
        )
    }

    if (confirmLockScreen) {
        AlertDialog(
            onDismissRequest = { confirmLockScreen = false },
            title = { Text(stringResource(R.string.settings_lock_screen_title)) },
            text = { Text(stringResource(R.string.settings_lock_screen_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmLockScreen = false
                    onApplyLockScreen()
                }) { Text(stringResource(R.string.settings_lock_screen_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmLockScreen = false }) { Text(stringResource(R.string.settings_cancel)) }
            },
        )
    }
}

@Composable
private fun TimesRow(state: SettingsUiState, onClick: () -> Unit) {
    ValueRow(
        title = stringResource(R.string.settings_times),
        value = stringResource(R.string.settings_times_summary, state.bedtimeLabel, state.wakeLabel),
        onClick = onClick,
        showChevron = true,
    )
}

@StringRes
private fun Moment.title(): Int = when (this) {
    Moment.LastNight -> R.string.moment_last_night
    Moment.CloseDay -> R.string.moment_close_day
    Moment.LightsOut -> R.string.settings_bedtime
}

/** When the line comes, or why it does not. */
@Composable
private fun MomentRowUi.hint(knowsCalendar: Boolean): String = when {
    !hasApp -> stringResource(R.string.settings_moment_no_app, moment.app.label)
    moment == Moment.CloseDay && knowsCalendar -> stringResource(R.string.settings_moment_close_day, from)
    moment == Moment.CloseDay -> stringResource(R.string.settings_moment_from, fromWithoutCalendar)
    else -> stringResource(R.string.settings_moment_from, from)
}

/** 24-hour dial in a dialog; returns the minute of the day. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(title: String, initialMinute: Int, onConfirm: (Int) -> Unit, onDismiss: () -> Unit) {
    val pickerState = rememberTimePickerState(
        initialHour = initialMinute / 60,
        initialMinute = initialMinute % 60,
        is24Hour = true,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { TimePicker(state = pickerState) },
        confirmButton = {
            TextButton(onClick = { onConfirm(pickerState.hour * 60 + pickerState.minute) }) {
                Text(stringResource(R.string.settings_done))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_cancel)) }
        },
    )
}

@Composable
private fun MainPage(
    state: SettingsUiState,
    setup: SetupStatus,
    onOpen: (SettingsPage) -> Unit,
    onSetDefaultHome: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onAllowCalendar: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onClose: () -> Unit,
    listState: LazyListState,
    modifier: Modifier = Modifier,
) {
    val none = stringResource(R.string.settings_none)
    val needsHome = !setup.isDefaultHome
    val needsLock = !setup.isAccessibilityServiceEnabled
    val needsUsage = !setup.hasUsageAccess && state.showScreenTime
    val needsNotifications = !setup.hasNotificationAccess
    val needsCalendar = !setup.hasCalendarAccess && state.showNextEvent
    SettingsList(modifier, listState) {
        item { Header(stringResource(R.string.settings_title), onDone = onClose) }

        if (needsHome || needsLock || needsUsage || needsNotifications || needsCalendar) {
            sectionTitle { stringResource(R.string.settings_setup_title) }
            if (needsHome) {
                item { SetupRow(R.string.settings_setup_home, R.string.settings_setup_home_hint, onSetDefaultHome) }
            }
            if (needsLock) {
                item { SetupRow(R.string.settings_setup_lock, R.string.settings_setup_lock_hint, onOpenAccessibilitySettings) }
            }
            if (needsUsage) {
                item { SetupRow(R.string.settings_setup_usage, R.string.settings_setup_usage_hint, onOpenUsageAccessSettings) }
            }
            if (needsCalendar) {
                item { SetupRow(R.string.settings_setup_calendar, R.string.settings_setup_calendar_hint, onAllowCalendar) }
            }
            if (needsNotifications) {
                item {
                    SetupRow(
                        R.string.settings_setup_notifications,
                        R.string.settings_setup_notifications_hint,
                        onOpenNotificationAccessSettings,
                    )
                }
            }
            if (needsLock || needsNotifications) {
                // Android blocks these two for apps from outside the Play Store until allowed
                // in Calm's App-Info; without this hint the switch just looks broken.
                item { SetupRow(R.string.settings_setup_restricted, R.string.settings_setup_restricted_hint, onOpenAppInfo) }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }

        item {
            ValueRow(
                title = stringResource(R.string.settings_favorites),
                value = state.favorites.joinToString(", ") { it.label }.ifEmpty { none },
                onClick = { onOpen(SettingsPage.Favorites) },
                showChevron = true,
            )
        }
        item {
            ValueRow(
                title = stringResource(R.string.settings_upcoming),
                value = stringResource(R.string.settings_upcoming_summary),
                onClick = { onOpen(SettingsPage.Upcoming) },
                showChevron = true,
            )
        }
        item {
            ValueRow(
                title = stringResource(R.string.settings_gestures),
                value = stringResource(
                    R.string.settings_gestures_summary,
                    swipeLabel(state.swipeRightIsHub, state.swipeRightLabel, R.string.settings_swipe_none_inline),
                    swipeLabel(state.swipeLeftIsHub, state.swipeLeftLabel, R.string.settings_swipe_none_inline),
                ),
                onClick = { onOpen(SettingsPage.Gestures) },
                showChevron = true,
            )
        }
        item {
            ValueRow(
                title = stringResource(R.string.settings_distracting),
                value = state.packages.filter { it.isChecked }.joinToString(", ") { it.label }.ifEmpty { none },
                onClick = { onOpen(SettingsPage.Distracting) },
                showChevron = true,
            )
        }
        item {
            ValueRow(
                title = stringResource(R.string.settings_hidden),
                value = if (state.hiddenCount == 0) {
                    stringResource(R.string.settings_hidden_summary_none)
                } else {
                    pluralStringResource(R.plurals.settings_hidden_summary, state.hiddenCount, state.hiddenCount)
                },
                onClick = { onOpen(SettingsPage.Hidden) },
                showChevron = true,
            )
        }
        item {
            ValueRow(
                title = stringResource(R.string.settings_collect),
                value = if (state.collectedCount == 0) {
                    stringResource(R.string.settings_collect_summary_none)
                } else {
                    pluralStringResource(R.plurals.settings_collect_summary, state.collectedCount, state.collectedCount)
                },
                onClick = { onOpen(SettingsPage.Collect) },
                showChevron = true,
            )
        }
        item {
            ValueRow(
                title = stringResource(R.string.settings_focus),
                value = when {
                    state.focus.runningUntil != null -> stringResource(R.string.settings_focus_running, state.focus.runningUntil)
                    state.focus.curboxGroupId != null ->
                        stringResource(R.string.settings_focus_summary_curbox, state.focus.minutes)
                    else -> stringResource(R.string.settings_focus_summary, state.focus.minutes)
                },
                onClick = { onOpen(SettingsPage.Focus) },
                showChevron = true,
            )
        }
        item {
            ValueRow(
                title = stringResource(R.string.settings_night),
                value = if (state.nightRestEnabled) {
                    stringResource(R.string.settings_times_summary, state.bedtimeLabel, state.wakeLabel)
                } else {
                    stringResource(R.string.settings_night_summary_off)
                },
                onClick = { onOpen(SettingsPage.Night) },
                showChevron = true,
            )
        }
        item {
            ValueRow(
                title = stringResource(R.string.settings_more),
                value = stringResource(R.string.settings_more_summary),
                onClick = { onOpen(SettingsPage.More) },
                showChevron = true,
            )
        }
    }
}

@Composable
private fun FocusPage(
    focus: FocusUi,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onSetMinutes: (Int) -> Unit,
    onSelectGroup: (CurboxGroup?) -> Unit,
    onConnectCurbox: () -> Unit,
    onAddTile: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Short and only what applies now: the overnight case shows itself in the start row, and
    // length and Curbox group, which only count for the next session, wait until this one is over.
    SettingsList(modifier) {
        item { Header(stringResource(R.string.settings_focus), onBack = onBack) }
        item { MutedText(stringResource(R.string.settings_focus_intro)) }
        if (focus.runningUntil != null) {
            item {
                ValueRow(
                    title = stringResource(R.string.settings_focus_running, focus.runningUntil),
                    value = stringResource(R.string.settings_focus_stop),
                    onClick = onStop,
                )
            }
            if (focus.stopRefused) item { MutedText(stringResource(R.string.settings_focus_stop_refused)) }
        } else {
            // The page's one main action looks like it (same pill as "Zurück zum Alltag").
            item {
                Column(
                    modifier = Modifier.padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    PrimaryButton(text = stringResource(R.string.settings_focus_start), onClick = onStart)
                    Text(
                        text = focus.overnightUntil?.let { stringResource(R.string.settings_focus_start_overnight, it) }
                            ?: stringResource(R.string.settings_focus_summary, focus.minutes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
        if (focus.runningUntil == null) {
            sectionTitle { stringResource(R.string.settings_focus_length) }
            items(focus.minuteChoices, key = { "focus-$it" }) { minutes ->
                RadioRow(
                    label = stringResource(R.string.settings_focus_summary, minutes),
                    selected = minutes == focus.minutes,
                    onSelect = { onSetMinutes(minutes) },
                )
            }
        }
        if (!focus.tileAdded) {
            item {
                ValueRow(
                    title = stringResource(R.string.settings_tile_add),
                    value = stringResource(R.string.settings_focus_tile_value),
                    onClick = onAddTile,
                )
            }
        }
        if (focus.runningUntil == null) curboxSection(focus, onSelectGroup, onConnectCurbox)
    }
}

private fun LazyListScope.curboxSection(
    focus: FocusUi,
    onSelectGroup: (CurboxGroup?) -> Unit,
    onConnectCurbox: () -> Unit,
) {
    sectionTitle { stringResource(R.string.settings_focus_curbox) }
    when (focus.curbox) {
        CurboxState.Unknown -> Unit
        CurboxState.NotInstalled -> item { MutedText(stringResource(R.string.settings_focus_curbox_missing)) }
        CurboxState.NotAllowed -> item {
            ValueRow(
                title = stringResource(R.string.settings_focus_curbox_connect),
                value = stringResource(R.string.settings_focus_curbox_connect_hint),
                onClick = onConnectCurbox,
            )
        }
        CurboxState.Ready -> {
            item {
                RadioRow(
                    label = stringResource(R.string.settings_focus_curbox_none),
                    selected = focus.curboxGroupId == null,
                    onSelect = { onSelectGroup(null) },
                )
            }
            items(focus.curboxGroups, key = { "curbox-${it.id}" }) { group ->
                RadioRow(
                    label = group.name,
                    selected = group.id == focus.curboxGroupId,
                    onSelect = { onSelectGroup(group) },
                )
            }
            if (focus.curboxGroups.isEmpty()) item { MutedText(stringResource(R.string.settings_focus_curbox_no_groups)) }
        }
    }
}

@Composable
private fun RadioRow(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.RowHeight)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(start = Dimens.EdgeMargin, end = Dimens.ControlEndMargin),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        RadioButton(
            selected = selected,
            onClick = null, // the whole row is the touch target
            colors = RadioButtonDefaults.colors(
                selectedColor = MaterialTheme.colorScheme.onBackground,
                unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
    }
}

@Composable
private fun FavoritesPage(
    state: SettingsUiState,
    onToggleFavorite: (AppKey) -> Unit,
    onMoveFavorite: (AppKey, Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsList(modifier) {
        item { Header(stringResource(R.string.settings_favorites), onBack = onBack) }
        item { MutedText(stringResource(R.string.settings_favorites_hint)) }
        sectionTitle { stringResource(R.string.settings_favorites_count, state.favorites.size, state.maxFavorites) }
        itemsIndexed(state.favorites, key = { _, app -> "favorite-${app.key.value}" }) { index, app ->
            FavoriteEditRow(
                app = app,
                canMoveUp = index > 0,
                canMoveDown = index < state.favorites.lastIndex,
                onMove = { offset -> onMoveFavorite(app.key, offset) },
                onRemove = { onToggleFavorite(app.key) },
            )
        }
        sectionTitle { stringResource(R.string.settings_add) }
        if (!state.canAddFavorite) {
            item { MutedText(stringResource(R.string.settings_favorites_full)) }
        } else {
            items(state.allApps.filter { !it.isFavorite }, key = { "add-${it.key.value}" }) { app ->
                AddRow(label = app.displayLabel(), onAdd = { onToggleFavorite(app.key) })
            }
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
    val favoriteLabel = state.allApps.firstOrNull { it.key == favorite }?.displayLabel().orEmpty()
    val selected = state.tools[favorite].orEmpty()
    val canAdd = selected.size < state.maxTools
    SettingsList(modifier) {
        item { Header(title = stringResource(R.string.related_title, favoriteLabel), onDone = onClose) }
        item { MutedText(stringResource(R.string.related_hint, favoriteLabel, state.maxTools)) }
        items(state.allApps.filter { it.key != favorite }, key = { "tool-${it.key.value}" }) { app ->
            val checked = app.key in selected
            CheckRow(
                label = app.displayLabel(),
                checked = checked,
                enabled = checked || canAdd,
                onToggle = { onToggleTool(favorite, app.key) },
            )
        }
    }
}

/** One of many: the same radio rows as the focus duration, with the current choice marked. */
@Composable
private fun SwipeTargetPicker(
    direction: SwipeDirection,
    selected: AppKey?,
    apps: List<AppRowUi>,
    onPick: (AppKey?) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = stringResource(
        if (direction == SwipeDirection.Left) R.string.settings_swipe_left else R.string.settings_swipe_right,
    )
    SettingsList(modifier) {
        item { Header(title = title, onBack = onBack) }
        item { RadioRow(stringResource(R.string.settings_swipe_none), selected == null) { onPick(null) } }
        item { RadioRow(stringResource(R.string.hub_title), selected == HubTarget.KEY) { onPick(HubTarget.KEY) } }
        items(apps, key = { "pick-${it.key.value}" }) { app ->
            RadioRow(app.displayLabel(), selected == app.key) { onPick(app.key) }
        }
    }
}

/** Multi-select over whole packages (distracting apps, apps whose notifications are collected). */
@Composable
private fun PackagePicker(
    title: String,
    hint: String,
    packages: List<PackageRowUi>,
    isChecked: (PackageRowUi) -> Boolean,
    isEnabled: (PackageRowUi) -> Boolean,
    onToggle: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    showSuggestions: Boolean = false,
    /** Rows between the hint and the app list. */
    top: (LazyListScope.() -> Unit)? = null,
) {
    // Suggestions come from the apps' own categories; nothing is ticked automatically.
    val suggested = if (showSuggestions) packages.filter { it.isSuggested } else emptyList()
    val rest = if (suggested.isEmpty()) packages else packages.filterNot { it.isSuggested }
    SettingsList(modifier) {
        item { Header(title = title, onBack = onBack) }
        item { MutedText(hint) }
        top?.invoke(this)
        if (suggested.isNotEmpty()) {
            sectionTitle { stringResource(R.string.settings_distracting_suggested) }
            packageRows(suggested, isChecked, isEnabled, onToggle)
            sectionTitle { stringResource(R.string.settings_all_apps) }
        }
        packageRows(rest, isChecked, isEnabled, onToggle)
    }
}

private fun LazyListScope.packageRows(
    rows: List<PackageRowUi>,
    isChecked: (PackageRowUi) -> Boolean,
    isEnabled: (PackageRowUi) -> Boolean,
    onToggle: (String) -> Unit,
) {
    items(rows, key = { "package-${it.packageName}" }) { row ->
        CheckRow(
            label = row.label,
            checked = isChecked(row),
            enabled = isEnabled(row),
            onToggle = { onToggle(row.packageName) },
        )
    }
}

@Composable
private fun swipeLabel(isHub: Boolean, label: String?, @StringRes none: Int = R.string.settings_swipe_none): String = when {
    isHub -> stringResource(R.string.hub_title)
    label != null -> label
    else -> stringResource(none)
}

@Composable
private fun SettingsList(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    content: LazyListScope.() -> Unit,
) {
    LazyColumn(
        state = state,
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
            modifier = Modifier.padding(start = Dimens.EdgeMargin, end = Dimens.EdgeMargin, top = 24.dp, bottom = 4.dp),
        )
    }
}

/** Main page: title + "Fertig". Subpages: back arrow + title (the platform's usual pattern). */
@Composable
private fun Header(title: String, onDone: (() -> Unit)? = null, onBack: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (onBack != null) 8.dp else Dimens.EdgeMargin, end = 12.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.settings_back))
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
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
private fun ValueRow(title: String, value: String?, onClick: () -> Unit, showChevron: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.RowHeight)
            .clickable(onClick = onClick)
            .padding(start = Dimens.EdgeMargin, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (value != null) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (showChevron) {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SetupRow(@StringRes title: Int, @StringRes hint: Int, onClick: () -> Unit) {
    ValueRow(title = stringResource(title), value = stringResource(hint), onClick = onClick, showChevron = true)
}

@Composable
private fun PermissionRow(@StringRes title: Int, granted: Boolean, onClick: () -> Unit) {
    ValueRow(
        title = stringResource(title),
        value = stringResource(if (granted) R.string.settings_perm_on else R.string.settings_perm_off),
        onClick = onClick,
        showChevron = true,
    )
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
private fun AddRow(label: String, onAdd: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.RowHeight)
            .clickable(onClick = onAdd)
            .padding(start = Dimens.EdgeMargin, end = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            painter = painterResource(R.drawable.ic_add),
            contentDescription = stringResource(R.string.action_add),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RowIcon(@DrawableRes icon: Int, description: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(painter = painterResource(icon), contentDescription = description)
    }
}

@Composable
private fun CheckRow(label: String, checked: Boolean, enabled: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.RowHeight)
            .toggleable(value = checked, enabled = enabled, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(start = Dimens.EdgeMargin, end = Dimens.ControlEndMargin),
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
private fun SwitchRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, value: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.RowHeight)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = Dimens.EdgeMargin, vertical = if (value == null) 0.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (value != null) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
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

@Preview(widthDp = 384, heightDp = 832)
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
                swipeLeftLabel = "Tasks",
                swipeRightLabel = "Kalender",
                maxFavorites = 6,
                isLoaded = true,
            ),
            setup = SetupStatus(isAccessibilityServiceEnabled = false),
            onToggleFavorite = {},
            onMoveFavorite = { _, _ -> },
            onSetSwipeTarget = { _, _ -> },
            onToggleDistracting = {},
            onToggleCollected = {},
            onToggleHidden = {},
            onSetNightRest = {},
            onSetBedtime = {},
            onSetWakeTime = {},
            onSetFreeDays = {},
            onSetMomentShown = { _, _ -> },
            onSetShowNextEvent = {},
            onSetKeepJournal = {},
            onSaveJournal = {},
            onAllowCalendar = {},
            onToggleAlwaysAllowed = {},
            onOpenFocus = {},
            onStartFocus = {},
            onStopFocus = {},
            onSetFocusMinutes = {},
            onSelectCurboxGroup = {},
            onConnectCurbox = {},
            onAddTile = {},
            onSetShowScreenTime = {},
            onSetShowStatusBar = {},
            onApplyLockScreen = {},
            onSetDefaultHome = {},
            onOpenAccessibilitySettings = {},
            onOpenUsageAccessSettings = {},
            onOpenNotificationAccessSettings = {},
            onOpenAppInfo = {},
            onExport = {},
            onImport = {},
            onClose = {},
        )
    }
}
