package io.github.skavos.calmlauncher.feature.settings

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.skavos.calmlauncher.R
import io.github.skavos.calmlauncher.core.gesture.SwipeDirection
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.focus.CurboxGroup
import io.github.skavos.calmlauncher.data.moments.Moment
import io.github.skavos.calmlauncher.data.notifications.HubTarget
import io.github.skavos.calmlauncher.data.settings.LauncherSettings
import io.github.skavos.calmlauncher.feature.page.ActionRow
import io.github.skavos.calmlauncher.feature.page.CheckRow
import io.github.skavos.calmlauncher.feature.page.ChoiceRow
import io.github.skavos.calmlauncher.feature.page.Note
import io.github.skavos.calmlauncher.feature.page.PageFrame
import io.github.skavos.calmlauncher.feature.page.PageRow
import io.github.skavos.calmlauncher.feature.page.PageTurn
import io.github.skavos.calmlauncher.feature.page.RowButton
import io.github.skavos.calmlauncher.feature.page.RowIcon
import io.github.skavos.calmlauncher.feature.page.SectionTitle
import io.github.skavos.calmlauncher.feature.page.SwitchRow
import io.github.skavos.calmlauncher.feature.page.section
import io.github.skavos.calmlauncher.feature.stage.Page

/** What the system currently allows; only missing items are shown under "Noch einrichten". */
@Immutable
data class SetupStatus(
    val isDefaultHome: Boolean = true,
    val isAccessibilityServiceEnabled: Boolean = true,
    val hasUsageAccess: Boolean = true,
    val hasNotificationAccess: Boolean = true,
    val hasCalendarAccess: Boolean = true,
)

private enum class SettingsPage(val depth: Int = 1) {
    Main(0), Favorites, Gestures, Distracting, Collect, More, Hidden, Night, NightAllowed(2), Times(2), Upcoming, Focus
}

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
    onSetAlwaysDark: (Boolean) -> Unit,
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
    onRetryCurbox: () -> Unit,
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
    /** The home screen and the "Fokus" tile lead straight to one page. */
    startOn: Page = Page.Settings,
) {
    var page by rememberSaveable {
        mutableStateOf(
            when (startOn) {
                Page.Focus -> SettingsPage.Focus
                Page.Favorites -> SettingsPage.Favorites
                else -> SettingsPage.Main
            },
        )
    }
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

    PageTurn(page = picking ?: page, depth = if (picking != null) 2 else page.depth) {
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
            return@PageTurn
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

            SettingsPage.Gestures -> PageFrame(stringResource(R.string.settings_gestures), onLeave = toMain, modifier, isSubPage = true) {
                item {
                    ActionRow(
                        title = stringResource(R.string.settings_swipe_right),
                        value = swipeLabel(state.swipeRightIsHub, state.swipeRightLabel),
                        onClick = { picking = SwipeDirection.Right },
                        leadsOn = true,
                    )
                }
                item {
                    ActionRow(
                        title = stringResource(R.string.settings_swipe_left),
                        value = swipeLabel(state.swipeLeftIsHub, state.swipeLeftLabel),
                        onClick = { picking = SwipeDirection.Left },
                        leadsOn = true,
                    )
                }
                item { Note(stringResource(R.string.settings_gestures_fixed)) }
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
                            ActionRow(
                                title = stringResource(R.string.settings_tile_add),
                                value = stringResource(R.string.settings_collect_tile_value),
                                onClick = { onAddTile(LauncherSettings.TILE_HUB) },
                            )
                        }
                    }
                },
            )

            SettingsPage.More -> PageFrame(stringResource(R.string.settings_more), onLeave = toMain, modifier, isSubPage = true) {
                item {
                    SwitchRow(
                        title = stringResource(R.string.settings_always_dark),
                        value = stringResource(R.string.settings_always_dark_hint),
                        checked = state.alwaysDark,
                        onCheckedChange = onSetAlwaysDark,
                    )
                }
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
                    ActionRow(
                        title = stringResource(R.string.settings_lock_screen),
                        value = stringResource(R.string.settings_lock_screen_hint),
                        onClick = { confirmLockScreen = true },
                    )
                }
                section { stringResource(R.string.settings_permissions) }
                item { PermissionRow(R.string.settings_perm_home, setup.isDefaultHome, onSetDefaultHome) }
                item {
                    PermissionRow(R.string.settings_perm_accessibility, setup.isAccessibilityServiceEnabled, onOpenAccessibilitySettings)
                }
                item { PermissionRow(R.string.settings_perm_usage, setup.hasUsageAccess, onOpenUsageAccessSettings) }
                item {
                    PermissionRow(R.string.settings_perm_notifications, setup.hasNotificationAccess, onOpenNotificationAccessSettings)
                }
                item { PermissionRow(R.string.settings_perm_calendar, setup.hasCalendarAccess, onAllowCalendar) }
                section { stringResource(R.string.settings_journal_title) }
                item {
                    SwitchRow(
                        title = stringResource(R.string.settings_journal),
                        value = stringResource(R.string.settings_journal_hint),
                        checked = state.keepJournal,
                        onCheckedChange = onSetKeepJournal,
                    )
                }
                item {
                    ActionRow(
                        title = stringResource(R.string.settings_journal_save),
                        value = stringResource(R.string.settings_journal_save_hint),
                        onClick = onSaveJournal,
                    )
                }
                section { stringResource(R.string.settings_backup_title) }
                item {
                    ActionRow(
                        title = stringResource(R.string.settings_export),
                        value = stringResource(R.string.settings_export_hint),
                        onClick = onExport,
                    )
                }
                item {
                    ActionRow(
                        title = stringResource(R.string.settings_import),
                        value = stringResource(R.string.settings_import_hint),
                        onClick = onImport,
                    )
                }
            }

            SettingsPage.Night -> PageFrame(stringResource(R.string.settings_night), onLeave = toMain, modifier, isSubPage = true) {
                item {
                    SwitchRow(
                        title = stringResource(R.string.settings_night_switch),
                        checked = state.nightRestEnabled,
                        onCheckedChange = onSetNightRest,
                    )
                }
                item { TimesRow(state, openTimes) }
                item {
                    ActionRow(
                        title = stringResource(R.string.settings_night_allowed),
                        value = state.packages.filter { it.isAlwaysAllowed }.joinToString(", ") { it.label }
                            .ifEmpty { stringResource(R.string.settings_night_allowed_none) },
                        onClick = { page = SettingsPage.NightAllowed },
                        leadsOn = true,
                    )
                }
                item { Note(stringResource(R.string.settings_night_hint)) }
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

            SettingsPage.Times -> PageFrame(stringResource(R.string.settings_times), onLeave = { page = timesFrom }, modifier, isSubPage = true) {
                item {
                    ActionRow(
                        title = stringResource(R.string.settings_bedtime),
                        value = state.bedtimeLabel,
                        onClick = { pickingTime = TimeField.Bedtime },
                    )
                }
                item {
                    ActionRow(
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
                item { Note(stringResource(R.string.settings_times_hint)) }
            }

            SettingsPage.Upcoming -> PageFrame(stringResource(R.string.settings_upcoming), onLeave = toMain, modifier, isSubPage = true) {
                item {
                    SwitchRow(
                        title = stringResource(R.string.settings_next_event),
                        value = stringResource(R.string.settings_next_event_place),
                        checked = state.showNextEvent,
                        onCheckedChange = onSetShowNextEvent,
                    )
                }
                if (state.showNextEvent && !setup.hasCalendarAccess) {
                    item { SetupRow(R.string.settings_setup_calendar, R.string.settings_setup_calendar_hint, onAllowCalendar) }
                }
                section { stringResource(R.string.settings_moments_title) }
                items(state.moments, key = { "moment-${it.moment.name}" }) { row ->
                    SwitchRow(
                        title = stringResource(row.moment.title()),
                        value = row.hint(setup.hasCalendarAccess),
                        checked = row.isShown,
                        onCheckedChange = { onSetMomentShown(row.moment, it) },
                    )
                }
                item { Note(stringResource(if (state.moments.size > 1) R.string.settings_moments_hint else R.string.settings_moment_hint)) }
                item { TimesRow(state, openTimes) }
            }

            SettingsPage.Focus -> FocusPage(
                focus = state.focus,
                onStart = onStartFocus,
                onStop = onStopFocus,
                onSetMinutes = onSetFocusMinutes,
                onSelectGroup = onSelectCurboxGroup,
                onConnectCurbox = onConnectCurbox,
                onRetryCurbox = onRetryCurbox,
                onAddTile = { onAddTile(LauncherSettings.TILE_FOCUS) },
                onBack = toMain,
                modifier = modifier,
            )

            SettingsPage.Hidden -> PageFrame(stringResource(R.string.settings_hidden), onLeave = toMain, modifier, isSubPage = true) {
                item { Note(stringResource(R.string.settings_hidden_hint)) }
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
    ActionRow(
        title = stringResource(R.string.settings_times),
        value = stringResource(R.string.settings_times_summary, state.bedtimeLabel, state.wakeLabel),
        onClick = onClick,
        leadsOn = true,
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
    PageFrame(stringResource(R.string.settings_title), onLeave = onClose, modifier, listState = listState) {

        if (needsHome || needsLock || needsUsage || needsNotifications || needsCalendar) {
            item { SectionTitle(stringResource(R.string.settings_setup_title), color = MaterialTheme.colorScheme.primary) }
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
            ActionRow(
                title = stringResource(R.string.settings_favorites),
                value = state.favorites.joinToString(", ") { it.label }.ifEmpty { none },
                onClick = { onOpen(SettingsPage.Favorites) },
                leadsOn = true,
            )
        }
        item {
            ActionRow(
                title = stringResource(R.string.settings_upcoming),
                value = stringResource(R.string.settings_upcoming_summary),
                onClick = { onOpen(SettingsPage.Upcoming) },
                leadsOn = true,
            )
        }
        item {
            ActionRow(
                title = stringResource(R.string.settings_gestures),
                value = stringResource(
                    R.string.settings_gestures_summary,
                    swipeLabel(state.swipeRightIsHub, state.swipeRightLabel, R.string.settings_swipe_none_inline, R.string.tile_hub),
                    swipeLabel(state.swipeLeftIsHub, state.swipeLeftLabel, R.string.settings_swipe_none_inline, R.string.tile_hub),
                ),
                onClick = { onOpen(SettingsPage.Gestures) },
                leadsOn = true,
            )
        }
        item {
            ActionRow(
                title = stringResource(R.string.settings_distracting),
                value = state.packages.filter { it.isChecked }.joinToString(", ") { it.label }.ifEmpty { none },
                onClick = { onOpen(SettingsPage.Distracting) },
                leadsOn = true,
            )
        }
        item {
            ActionRow(
                title = stringResource(R.string.settings_hidden),
                value = if (state.hiddenCount == 0) {
                    stringResource(R.string.settings_hidden_summary_none)
                } else {
                    pluralStringResource(R.plurals.settings_hidden_summary, state.hiddenCount, state.hiddenCount)
                },
                onClick = { onOpen(SettingsPage.Hidden) },
                leadsOn = true,
            )
        }
        item {
            ActionRow(
                title = stringResource(R.string.settings_collect),
                value = if (state.collectedCount == 0) {
                    stringResource(R.string.settings_collect_summary_none)
                } else {
                    pluralStringResource(R.plurals.settings_collect_summary, state.collectedCount, state.collectedCount)
                },
                onClick = { onOpen(SettingsPage.Collect) },
                leadsOn = true,
            )
        }
        item {
            ActionRow(
                title = stringResource(R.string.settings_focus),
                value = when {
                    state.focus.runningUntil != null -> stringResource(R.string.settings_focus_running, state.focus.runningUntil)
                    state.focus.curboxGroupId != null ->
                        stringResource(R.string.settings_focus_summary_curbox, state.focus.minutes)
                    else -> stringResource(R.string.settings_focus_summary, state.focus.minutes)
                },
                onClick = { onOpen(SettingsPage.Focus) },
                leadsOn = true,
            )
        }
        item {
            ActionRow(
                title = stringResource(R.string.settings_night),
                value = if (state.nightRestEnabled) {
                    stringResource(R.string.settings_times_summary, state.bedtimeLabel, state.wakeLabel)
                } else {
                    stringResource(R.string.settings_night_summary_off)
                },
                onClick = { onOpen(SettingsPage.Night) },
                leadsOn = true,
            )
        }
        item {
            ActionRow(
                title = stringResource(R.string.settings_more),
                value = stringResource(R.string.settings_more_summary),
                onClick = { onOpen(SettingsPage.More) },
                leadsOn = true,
            )
        }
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
    PageFrame(stringResource(R.string.settings_favorites), onLeave = onBack, modifier, isSubPage = true) {
        item { Note(stringResource(R.string.settings_favorites_hint)) }
        section { stringResource(R.string.settings_favorites_count, state.favorites.size, state.maxFavorites) }
        itemsIndexed(state.favorites, key = { _, app -> "favorite-${app.key.value}" }) { index, app ->
            FavoriteEditRow(
                app = app,
                canMoveUp = index > 0,
                canMoveDown = index < state.favorites.lastIndex,
                onMove = { offset -> onMoveFavorite(app.key, offset) },
                onRemove = { onToggleFavorite(app.key) },
            )
        }
        section { stringResource(R.string.settings_add) }
        if (!state.canAddFavorite) {
            item { Note(stringResource(R.string.settings_favorites_full)) }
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
    PageFrame(stringResource(R.string.related_title, favoriteLabel), onLeave = onClose, modifier) {
        item { Note(stringResource(R.string.related_hint, favoriteLabel, state.maxTools)) }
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
    PageFrame(title, onLeave = onBack, modifier, isSubPage = true) {
        item { ChoiceRow(stringResource(R.string.settings_swipe_none), selected == null) { onPick(null) } }
        item { ChoiceRow(stringResource(R.string.hub_title), selected == HubTarget.KEY) { onPick(HubTarget.KEY) } }
        items(apps, key = { "pick-${it.key.value}" }) { app ->
            ChoiceRow(app.displayLabel(), selected == app.key) { onPick(app.key) }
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
    PageFrame(title, onLeave = onBack, modifier, isSubPage = true) {
        item { Note(hint) }
        top?.invoke(this)
        if (suggested.isNotEmpty()) {
            section { stringResource(R.string.settings_distracting_suggested) }
            packageRows(suggested, isChecked, isEnabled, onToggle)
            section { stringResource(R.string.settings_all_apps) }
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
private fun swipeLabel(
    isHub: Boolean,
    label: String?,
    @StringRes none: Int = R.string.settings_swipe_none,
    @StringRes hub: Int = R.string.hub_title,
): String = when {
    isHub -> stringResource(hub)
    label != null -> label
    else -> stringResource(none)
}

@Composable
private fun SetupRow(@StringRes title: Int, @StringRes hint: Int, onClick: () -> Unit) {
    ActionRow(title = stringResource(title), value = stringResource(hint), onClick = onClick, leadsOn = true, valueLines = 12)
}

@Composable
private fun PermissionRow(@StringRes title: Int, granted: Boolean, onClick: () -> Unit) {
    ActionRow(
        title = stringResource(title),
        value = stringResource(if (granted) R.string.settings_perm_on else R.string.settings_perm_off),
        onClick = onClick,
        leadsOn = true,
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
    PageRow(title = app.displayLabel()) {
        Row(Modifier.offset(x = 12.dp)) {
            RowButton(R.drawable.ic_arrow_up, stringResource(R.string.action_move_up), { onMove(-1) }, isEnabled = canMoveUp)
            RowButton(R.drawable.ic_arrow_down, stringResource(R.string.action_move_down), { onMove(1) }, isEnabled = canMoveDown)
            RowButton(R.drawable.ic_close, stringResource(R.string.action_remove), onRemove)
        }
    }
}

@Composable
private fun AddRow(label: String, onAdd: () -> Unit) {
    PageRow(title = label, modifier = Modifier.clickable(onClickLabel = stringResource(R.string.action_add), role = Role.Button, onClick = onAdd)) {
        RowIcon(R.drawable.ic_add)
    }
}

@Composable
private fun AppRowUi.displayLabel(): String =
    if (isWorkProfile) stringResource(R.string.app_label_work, label) else label
