package io.github.skavos.calmlauncher

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.NotificationManager
import android.app.StatusBarManager
import android.app.WallpaperManager
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.skavos.calmlauncher.core.designsystem.HideStatusBar
import io.github.skavos.calmlauncher.core.designsystem.LocalScenery
import io.github.skavos.calmlauncher.core.designsystem.Palette
import io.github.skavos.calmlauncher.core.designsystem.SystemBarSymbols
import io.github.skavos.calmlauncher.core.designsystem.UndoSnackbarHost
import io.github.skavos.calmlauncher.core.designsystem.offerUndo
import io.github.skavos.calmlauncher.data.notifications.CalmNotificationListener
import io.github.skavos.calmlauncher.data.notifications.HubTarget
import io.github.skavos.calmlauncher.data.settings.LauncherSettings
import io.github.skavos.calmlauncher.data.system.CalmAccessibilityService
import io.github.skavos.calmlauncher.feature.focus.FocusTileService
import io.github.skavos.calmlauncher.feature.home.HomeActions
import io.github.skavos.calmlauncher.feature.home.HomeNavigation
import io.github.skavos.calmlauncher.feature.home.HomeViewModel
import io.github.skavos.calmlauncher.feature.hub.HubScreen
import io.github.skavos.calmlauncher.feature.hub.HubTileService
import io.github.skavos.calmlauncher.feature.hub.HubViewModel
import io.github.skavos.calmlauncher.feature.search.RenameDialog
import io.github.skavos.calmlauncher.feature.search.SearchActions
import io.github.skavos.calmlauncher.feature.search.SearchItemUi
import io.github.skavos.calmlauncher.feature.search.SearchViewModel
import io.github.skavos.calmlauncher.feature.settings.SettingsScreen
import io.github.skavos.calmlauncher.feature.settings.SettingsViewModel
import io.github.skavos.calmlauncher.feature.settings.SetupStatus
import io.github.skavos.calmlauncher.feature.settings.ToolEditorScreen
import io.github.skavos.calmlauncher.feature.stage.CalmScreen
import io.github.skavos.calmlauncher.feature.stage.Page
import io.github.skavos.calmlauncher.feature.stage.Place
import io.github.skavos.calmlauncher.feature.stage.Stage
import io.github.skavos.calmlauncher.feature.stage.StageActions
import io.github.skavos.calmlauncher.feature.stage.StageViewModel
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Single activity. Registered for CATEGORY_HOME; see AndroidManifest.xml. */
class MainActivity : ComponentActivity() {

    private var systemStatus by mutableStateOf(SystemStatus())

    private val container: AppContainer get() = (application as CalmApplication).container

    private val stageViewModel: StageViewModel by viewModels { container.viewModelFactory }

    /** Changes with every update, unlike the version number while trying things out. */
    private val installedAt: Long by lazy { packageManager.getPackageInfo(packageName, 0).lastUpdateTime }

    /** Curbox's approval screen; afterwards the focus page reads the new status. */
    private val curboxPermissionRequest =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            settingsViewModel.refreshCurbox()
        }

    private val defaultHomeRequest =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            refreshSystemStatus()
            // The role dialog is suppressed after repeated refusals; offer the system page instead.
            if (!systemStatus.isDefaultHome) openSystemSettings(Intent(Settings.ACTION_HOME_SETTINGS))
        }

    /** Same instance the settings screen uses (activity-scoped ViewModelStore, default key). */
    private val settingsViewModel: SettingsViewModel by viewModels { container.viewModelFactory }

    private val exportRequest =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) exportSettings(uri)
        }

    private val journalRequest =
        registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
            if (uri != null) saveJournal(uri)
        }

    private val calendarRequest =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            refreshSystemStatus()
            // After two refusals Android no longer asks; the switch is then in Calm's App-Info.
            if (!granted && !shouldShowRequestPermissionRationale(Manifest.permission.READ_CALENDAR)) openAppInfo()
        }

    private val importRequest =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) importSettings(uri)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Which symbols the bars get depends on the sky (see SystemBarSymbols).
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        // What another version has saved names classes that this one may not have: start afresh then.
        super.onCreate(savedInstanceState?.takeIf { it.getLong(STATE_OF) == installedAt })
        if (savedInstanceState == null && !handleOpen(intent)) container.takeHandedOver()?.let(stageViewModel::arriveFrom)
        setContent {
            // Nothing for the moment it takes to read them: a wrong guess would flash light at night.
            val settings by remember { container.settingsRepository.settings }.collectAsStateWithLifecycle(initialValue = null)
            CalmScreen(settings ?: return@setContent) {
                CalmApp(
                    container = container,
                    stageViewModel = stageViewModel,
                    systemStatus = systemStatus,
                    onConnectCurbox = ::connectCurbox,
                    onAddTile = ::requestAddTile,
                    onApplyLockScreen = ::applyCalmWallpaper,
                    onSetDefaultHome = ::requestDefaultHome,
                    onOpenAccessibilitySettings = ::openAccessibilitySettings,
                    onOpenUsageAccessSettings = ::openUsageAccessSettings,
                    onOpenNotificationAccessSettings = ::openNotificationAccessSettings,
                    onAllowCalendar = ::allowCalendar,
                    onOpenAppInfo = ::openAppInfo,
                    onSaveJournal = { journalRequest.launch(getString(R.string.settings_journal_file_name, LocalDate.now().toString())) },
                    onExport = { exportRequest.launch(getString(R.string.settings_export_file_name, LocalDate.now().toString())) },
                    onImport = { importRequest.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                    onLockUnavailable = { toast(R.string.home_lock_needs_service) },
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(STATE_OF, installedAt)
    }

    override fun onStart() {
        super.onStart()
        container.pauseInPlace = stageViewModel::pauseBefore
    }

    override fun onResume() {
        super.onResume()
        refreshSystemStatus()
        // A focus session may have been started or ended in Curbox meanwhile, an appointment added.
        container.onReturn()
    }

    override fun onStop() {
        container.pauseInPlace = null
        if (!isChangingConfigurations) {
            stageViewModel.onOutOfSight(isScreenOff = !getSystemService(PowerManager::class.java).isInteractive)
        }
        super.onStop()
    }

    /** Pressing Home always returns to the home screen. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (handleOpen(intent) || intent.action != Intent.ACTION_MAIN) return
        val pause = container.takeHandedOver()
        if (pause != null) {
            stageViewModel.arriveFrom(pause)
        } else {
            stageViewModel.onHomePressed(isInSight = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
        }
    }

    /** A Quick Settings tile asked for the hub or the focus settings. */
    private fun handleOpen(intent: Intent): Boolean {
        if (intent.action != ACTION_OPEN) return false
        when (intent.getStringExtra(EXTRA_DESTINATION)) {
            Destination.Hub.name -> stageViewModel.open(Page.Hub)
            Destination.Focus.name -> stageViewModel.open(Page.Focus)
            else -> return false
        }
        return true
    }

    private fun connectCurbox() {
        val request = container.curbox.permissionIntent() ?: return
        try {
            curboxPermissionRequest.launch(request)
        } catch (e: ActivityNotFoundException) {
            settingsViewModel.refreshCurbox()
        }
    }

    /**
     * Offers a tile through the system's own "add tile" dialog: one tap instead of a trip
     * through the Quick Settings editor.
     */
    private fun requestAddTile(tile: String) {
        val (service, label, icon) = when (tile) {
            LauncherSettings.TILE_FOCUS -> Triple(FocusTileService::class.java, R.string.tile_focus, R.drawable.ic_tile_focus)
            else -> Triple(HubTileService::class.java, R.string.tile_hub, R.drawable.ic_tile_hub)
        }
        getSystemService(StatusBarManager::class.java).requestAddTileService(
            ComponentName(this, service),
            getString(label),
            Icon.createWithResource(this, icon),
            mainExecutor,
        ) { result ->
            when (result) {
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED,
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED,
                -> container.markTile(tile, added = true)
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED -> Unit
                // The system can't show its dialog here: say where the tile is added by hand.
                else -> Toast.makeText(this, R.string.tile_add_by_hand, Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Calm's darkest colour as lock-screen and home wallpaper; asked for in the settings. */
    private fun applyCalmWallpaper() {
        lifecycleScope.launch {
            val done = withContext(Dispatchers.IO) {
                runCatching {
                    val bitmap = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(Palette.Night.sky.toInt())
                    WallpaperManager.getInstance(this@MainActivity)
                        .setBitmap(bitmap, null, true, WallpaperManager.FLAG_LOCK or WallpaperManager.FLAG_SYSTEM)
                }.isSuccess
            }
            val message = if (done) R.string.lock_screen_done else R.string.lock_screen_failed
            Toast.makeText(this@MainActivity, message, Toast.LENGTH_SHORT).show()
        }
    }

    /** Where a Quick Settings tile leads. */
    enum class Destination { Hub, Focus }

    companion object {
        private const val ACTION_OPEN = "io.github.skavos.calmlauncher.action.OPEN"
        private const val EXTRA_DESTINATION = "destination"
        private const val STATE_OF = "stateOf"

        fun intent(context: Context, destination: Destination): Intent =
            Intent(context, MainActivity::class.java)
                .setAction(ACTION_OPEN)
                .putExtra(EXTRA_DESTINATION, destination.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    private fun refreshSystemStatus() {
        val roleManager = getSystemService(RoleManager::class.java)
        val accessibilityManager = getSystemService(AccessibilityManager::class.java)
        val ownService = ComponentName(this, CalmAccessibilityService::class.java)
        systemStatus = SystemStatus(
            isDefaultHome = roleManager.isRoleHeld(RoleManager.ROLE_HOME),
            isAccessibilityServiceEnabled = CalmAccessibilityService.isRunning ||
                accessibilityManager
                    .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                    .any { it.resolveInfo.serviceInfo.let { s -> ComponentName(s.packageName, s.name) } == ownService },
            hasUsageAccess = container.usageRepository.hasPermission(),
            hasCalendarAccess = container.calendarRepository.hasPermission(),
            hasNotificationAccess = getSystemService(NotificationManager::class.java)
                .isNotificationListenerAccessGranted(ComponentName(this, CalmNotificationListener::class.java)),
        )
    }

    private fun requestDefaultHome() {
        val roleManager = getSystemService(RoleManager::class.java)
        if (roleManager.isRoleAvailable(RoleManager.ROLE_HOME) && !roleManager.isRoleHeld(RoleManager.ROLE_HOME)) {
            defaultHomeRequest.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME))
        } else {
            openSystemSettings(Intent(Settings.ACTION_HOME_SETTINGS))
        }
    }

    /** Calm's own App-Info: where Android hides "Eingeschränkte Einstellungen zulassen". */
    private fun openAppInfo() {
        openSystemSettings(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
    }

    /** Asks; once allowed, the same row leads to where it can be taken back. */
    private fun allowCalendar() {
        if (systemStatus.hasCalendarAccess) openAppInfo() else calendarRequest.launch(Manifest.permission.READ_CALENDAR)
    }

    private fun openAccessibilitySettings() {
        openSystemSettings(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    /** Deep-links to Calm's own entry where One UI supports it, else the list of all apps. */
    private fun openUsageAccessSettings() {
        val direct = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, Uri.fromParts("package", packageName, null))
        if (!openSystemSettings(direct)) openSystemSettings(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
    }

    private fun openNotificationAccessSettings() {
        val component = ComponentName(this, CalmNotificationListener::class.java).flattenToString()
        val direct = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
            .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component)
        if (!openSystemSettings(direct)) openSystemSettings(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }

    private fun exportSettings(uri: Uri) {
        lifecycleScope.launch {
            val ok = write(uri) { settingsViewModel.exportJson() }
            toast(if (ok) R.string.settings_export_done else R.string.settings_export_failed)
        }
    }

    private fun saveJournal(uri: Uri) {
        lifecycleScope.launch {
            val ok = write(uri) { container.journal.read() }
            toast(if (ok) R.string.settings_journal_done else R.string.settings_journal_failed)
        }
    }

    private suspend fun write(uri: Uri, content: suspend () -> String): Boolean = try {
        val bytes = content().toByteArray()
        withContext(Dispatchers.IO) { contentResolver.openOutputStream(uri, "wt")?.use { it.write(bytes) } != null }
    } catch (e: IOException) {
        false
    } catch (e: SecurityException) {
        false
    }

    private fun importSettings(uri: Uri) {
        lifecycleScope.launch {
            val text = try {
                withContext(Dispatchers.IO) {
                    contentResolver.openInputStream(uri)?.use { stream ->
                        // A settings file is a few KB; refuse anything absurdly large.
                        String(stream.readNBytes(MAX_BACKUP_BYTES))
                    }
                }
            } catch (e: IOException) {
                null
            } catch (e: SecurityException) {
                null
            }
            val ok = text != null && settingsViewModel.importJson(text)
            toast(if (ok) R.string.settings_import_done else R.string.settings_import_failed)
        }
    }

    private fun toast(@StringRes message: Int) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun openSystemSettings(intent: Intent): Boolean = try {
        startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}

private const val MAX_BACKUP_BYTES = 1 shl 20

@Immutable
data class SystemStatus(
    val isDefaultHome: Boolean = true,
    val isAccessibilityServiceEnabled: Boolean = false,
    val hasUsageAccess: Boolean = false,
    val hasNotificationAccess: Boolean = false,
    val hasCalendarAccess: Boolean = false,
)

@Composable
private fun CalmApp(
    container: AppContainer,
    stageViewModel: StageViewModel,
    systemStatus: SystemStatus,
    onConnectCurbox: () -> Unit,
    onAddTile: (String) -> Unit,
    onApplyLockScreen: () -> Unit,
    onSetDefaultHome: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onAllowCalendar: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onSaveJournal: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onLockUnavailable: () -> Unit,
) {
    val stage = stageViewModel.stage
    val homeViewModel: HomeViewModel = viewModel(factory = container.viewModelFactory)
    val searchViewModel: SearchViewModel = viewModel(factory = container.viewModelFactory)
    val home by homeViewModel.uiState.collectAsStateWithLifecycle()
    val search by searchViewModel.uiState.collectAsStateWithLifecycle()
    val query by searchViewModel.query.collectAsStateWithLifecycle()

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboard.current
    val undo = stringResource(R.string.undo)
    val copyLabel = stringResource(R.string.search_calculation_copy)
    var renaming by remember { mutableStateOf<SearchItemUi?>(null) }

    val lockUnavailable by rememberUpdatedState(onLockUnavailable)
    val setDefaultHome by rememberUpdatedState(onSetDefaultHome)

    // The list rows skip recomposition as long as these stay the same objects.
    val homeActions = remember(homeViewModel, stageViewModel) {
        HomeActions(
            onOpen = homeViewModel::onAppClick,
            onEditTools = { stageViewModel.open(Page.Tools, toolsFor = it) },
            onShowDetails = { homeViewModel.onShowDetails(it) },
            onRemoveFavorite = homeViewModel::onRemoveFavorite,
            onStartOfferedFocus = homeViewModel::onStartOfferedFocus,
            onMomentClick = homeViewModel::onMomentClick,
            onMomentSeen = homeViewModel::onMomentSeen,
            onSetDefaultHome = { setDefaultHome() },
            onChooseFavorites = { stageViewModel.open(Page.Favorites) },
            onSettings = { stageViewModel.open(Page.Settings) },
        )
    }
    val searchActions = remember(searchViewModel, stageViewModel) {
        SearchActions(
            onOpen = { key ->
                if (key == HubTarget.KEY) {
                    stageViewModel.open(Page.Hub)
                } else if (searchViewModel.launch(key)) {
                    stageViewModel.onOpened()
                }
            },
            onCopy = { text -> scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(copyLabel, text))) } },
            onToggleFavorite = searchViewModel::toggleFavorite,
            // The app vanishes from the list at once; say where it went and offer the way back.
            onMarkDistracting = { key, message ->
                searchViewModel.markDistracting(key)
                scope.launch { snackbar.offerUndo(message, undo) { searchViewModel.unmarkDistracting(key) } }
            },
            onShowDetails = { searchViewModel.showDetails(it) },
            onToggleHidden = searchViewModel::toggleHidden,
            onRemoveShortcut = { searchViewModel.removeShortcut(it) },
            onRename = { renaming = it },
        )
    }
    val stageActions = remember(homeViewModel, searchViewModel, stageViewModel) {
        StageActions(
            onSwipe = { direction ->
                when (homeViewModel.onSwipe(direction)) {
                    HomeNavigation.Search -> stage.openSearch()
                    HomeNavigation.Hub -> stageViewModel.open(Page.Hub)
                    null -> Unit
                }
            },
            onLongPress = { stageViewModel.open(Page.Settings) },
            onDoubleTap = { if (!homeViewModel.onDoubleTap()) lockUnavailable() },
            onQueryChange = searchViewModel::onQueryChange,
            onGo = {
                if (searchViewModel.launchBestMatch()) {
                    stageViewModel.onOpened()
                } else if (searchViewModel.currentState().showHubEntry) {
                    stageViewModel.open(Page.Hub)
                }
            },
            onPauseLeft = { stageViewModel.leavePause(putAway = true) },
            onPauseBack = { stageViewModel.leavePause(putAway = false) },
            onOpenAnyway = stageViewModel::openAnyway,
        )
    }

    LaunchedEffect(stage.place, stageViewModel.page) {
        when (stage.place) {
            Place.Search -> container.journal.used("Suche")
            Place.Page -> when (stageViewModel.page) {
                Page.Hub -> container.journal.used("Gesammelt")
                Page.Settings, Page.Favorites, Page.Focus -> container.journal.used("Einstellungen")
                Page.Tools -> Unit
            }
            Place.Home, Place.Gate -> Unit
        }
    }
    // What was typed goes when nobody sees it any more, not under the eyes of the person.
    val isSearchShown = stage.isSearchShown
    LaunchedEffect(isSearchShown) { if (!isSearchShown) searchViewModel.clear() }
    LaunchedEffect(stageViewModel.pause) { stageViewModel.pause?.loadUsage(container.usageRepository) }
    LaunchedEffect(stageViewModel.isArriving) {
        if (!stageViewModel.isArriving) return@LaunchedEffect
        // First the picture that was there before, then the way home.
        repeat(2) { withFrameNanos { } }
        stageViewModel.onArrived()
    }

    // Notification icons are pulls, and the time is always there. Pages keep the system's bar.
    HideStatusBar(hidden = if (stage.place == Place.Home) !home.showStatusBar else stage.place != Place.Page)
    SystemBarSymbols(isTopLight = LocalScenery.current.isSkyLight, isBottomLight = stage.place == Place.Gate)

    renaming?.let { item ->
        RenameDialog(
            item = item,
            onSave = { label ->
                renaming = null
                searchViewModel.rename(item.key, label)
            },
            onDismiss = { renaming = null },
        )
    }

    Stage(
        stage = stage,
        home = home,
        search = search,
        query = query,
        pause = stageViewModel.pause,
        showDefaultHomeHint = !systemStatus.isDefaultHome,
        homeActions = homeActions,
        searchActions = searchActions,
        actions = stageActions,
        page = {
            when (stageViewModel.page) {
                Page.Hub -> HubPage(container, stageViewModel, systemStatus, onOpenNotificationAccessSettings)
                Page.Tools -> ToolsPage(container, stageViewModel)
                // A tile may ask for the focus page while the settings are open: begin anew there.
                Page.Settings, Page.Favorites, Page.Focus -> key(stageViewModel.page) {
                    SettingsPage(
                        container = container,
                        stageViewModel = stageViewModel,
                        systemStatus = systemStatus,
                        onConnectCurbox = onConnectCurbox,
                        onAddTile = onAddTile,
                        onApplyLockScreen = onApplyLockScreen,
                        onSetDefaultHome = onSetDefaultHome,
                        onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                        onOpenUsageAccessSettings = onOpenUsageAccessSettings,
                        onOpenNotificationAccessSettings = onOpenNotificationAccessSettings,
                        onAllowCalendar = onAllowCalendar,
                        onOpenAppInfo = onOpenAppInfo,
                        onSaveJournal = onSaveJournal,
                        onExport = onExport,
                        onImport = onImport,
                    )
                }
            }
        },
        overlay = { scene ->
            UndoSnackbarHost(
                hostState = snackbar,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp)
                    // Right above the field, wherever the keyboard has lifted it to.
                    .graphicsLayer { translationY = (scene.fieldTop - scene.metrics.height - 8).dp.toPx() },
            )
        },
    )
}

@Composable
private fun HubPage(
    container: AppContainer,
    stageViewModel: StageViewModel,
    systemStatus: SystemStatus,
    onGrantAccess: () -> Unit,
) {
    val viewModel: HubViewModel = viewModel(factory = container.viewModelFactory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    HubScreen(
        state = state,
        hasAccess = systemStatus.hasNotificationAccess,
        onOpen = { item -> scope.launch { if (viewModel.open(item.key, item.packageName)) stageViewModel.onOpened() } },
        onDismiss = viewModel::dismiss,
        onClearApp = viewModel::clearApp,
        onClearAll = viewModel::clearAll,
        onUndo = { viewModel.undoClear() },
        onGrantAccess = onGrantAccess,
        onClose = { stageViewModel.stage.goHome() },
    )
}

@Composable
private fun ToolsPage(container: AppContainer, stageViewModel: StageViewModel) {
    val viewModel: SettingsViewModel = viewModel(factory = container.viewModelFactory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ToolEditorScreen(
        state = state,
        favorite = stageViewModel.toolsFor ?: return,
        onToggleTool = viewModel::toggleTool,
        onClose = { stageViewModel.stage.goHome() },
    )
}

@Composable
private fun SettingsPage(
    container: AppContainer,
    stageViewModel: StageViewModel,
    systemStatus: SystemStatus,
    onConnectCurbox: () -> Unit,
    onAddTile: (String) -> Unit,
    onApplyLockScreen: () -> Unit,
    onSetDefaultHome: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onAllowCalendar: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onSaveJournal: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
) {
    val viewModel: SettingsViewModel = viewModel(factory = container.viewModelFactory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsScreen(
        state = state,
        setup = SetupStatus(
            isDefaultHome = systemStatus.isDefaultHome,
            isAccessibilityServiceEnabled = systemStatus.isAccessibilityServiceEnabled,
            hasUsageAccess = systemStatus.hasUsageAccess,
            hasNotificationAccess = systemStatus.hasNotificationAccess,
            hasCalendarAccess = systemStatus.hasCalendarAccess,
        ),
        onToggleFavorite = viewModel::toggleFavorite,
        onMoveFavorite = viewModel::moveFavorite,
        onSetSwipeTarget = viewModel::setSwipeTarget,
        onSetDefaultHome = onSetDefaultHome,
        onOpenAccessibilitySettings = onOpenAccessibilitySettings,
        onToggleDistracting = viewModel::toggleDistracting,
        onSetShowScreenTime = viewModel::setShowScreenTime,
        onSetShowStatusBar = viewModel::setShowStatusBar,
        onSetAlwaysDark = viewModel::setAlwaysDark,
        onApplyLockScreen = onApplyLockScreen,
        onOpenUsageAccessSettings = onOpenUsageAccessSettings,
        onToggleCollected = viewModel::toggleCollected,
        onToggleHidden = viewModel::toggleHidden,
        onSetNightRest = viewModel::setNightRestEnabled,
        onSetBedtime = viewModel::setBedtime,
        onSetWakeTime = viewModel::setWakeTime,
        onSetFreeDays = viewModel::setFreeDaysEnabled,
        onSetMomentShown = viewModel::setMomentShown,
        onSetShowNextEvent = viewModel::setShowNextEvent,
        onSetKeepJournal = viewModel::setKeepJournal,
        onSaveJournal = onSaveJournal,
        onAllowCalendar = onAllowCalendar,
        onToggleAlwaysAllowed = viewModel::toggleAlwaysAllowed,
        startOn = stageViewModel.page,
        onOpenFocus = viewModel::refreshCurbox,
        onStartFocus = viewModel::startFocus,
        onStopFocus = viewModel::stopFocus,
        onSetFocusMinutes = viewModel::setFocusMinutes,
        onSelectCurboxGroup = viewModel::selectCurboxGroup,
        onConnectCurbox = onConnectCurbox,
        onRetryCurbox = viewModel::retryCurbox,
        onAddTile = onAddTile,
        onOpenNotificationAccessSettings = onOpenNotificationAccessSettings,
        onOpenAppInfo = onOpenAppInfo,
        onExport = onExport,
        onImport = onImport,
        onClose = { stageViewModel.stage.goHome() },
    )
}
