package io.github.skavos.calmlauncher

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.NotificationManager
import android.app.StatusBarManager
import android.app.WallpaperManager
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.skavos.calmlauncher.core.designsystem.CalmTheme
import io.github.skavos.calmlauncher.core.designsystem.HideStatusBar
import io.github.skavos.calmlauncher.core.designsystem.Palette
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.notifications.CalmNotificationListener
import io.github.skavos.calmlauncher.data.notifications.HubTarget
import io.github.skavos.calmlauncher.data.settings.LauncherSettings
import io.github.skavos.calmlauncher.data.system.CalmAccessibilityService
import io.github.skavos.calmlauncher.feature.focus.FocusTileService
import io.github.skavos.calmlauncher.feature.home.HomeNavigation
import io.github.skavos.calmlauncher.feature.home.HomeScreen
import io.github.skavos.calmlauncher.feature.home.HomeViewModel
import io.github.skavos.calmlauncher.feature.hub.HubScreen
import io.github.skavos.calmlauncher.feature.hub.HubTileService
import io.github.skavos.calmlauncher.feature.hub.HubViewModel
import io.github.skavos.calmlauncher.feature.search.SearchScreen
import io.github.skavos.calmlauncher.feature.search.SearchViewModel
import io.github.skavos.calmlauncher.feature.settings.SettingsScreen
import io.github.skavos.calmlauncher.feature.settings.SettingsViewModel
import io.github.skavos.calmlauncher.feature.settings.SetupStatus
import io.github.skavos.calmlauncher.feature.settings.ToolEditorScreen
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Single activity. Registered for CATEGORY_HOME; see AndroidManifest.xml. */
class MainActivity : ComponentActivity() {

    private var systemStatus by mutableStateOf(SystemStatus())

    /** Incremented on every HOME intent so the UI can return to the home screen. */
    private var homeIntents by mutableIntStateOf(0)

    /** A Quick Settings tile asked for the hub or the focus settings. */
    private var openRequest by mutableStateOf<OpenRequest?>(null)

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
    private val settingsViewModel: SettingsViewModel by lazy {
        ViewModelProvider(this, (application as CalmApplication).container.viewModelFactory)[SettingsViewModel::class.java]
    }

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
        // Calm is always dark: light system-bar icons regardless of the system theme.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val container = (application as CalmApplication).container
        if (savedInstanceState == null) handleOpen(intent)
        setContent {
            CalmTheme {
                CalmApp(
                    container = container,
                    systemStatus = systemStatus,
                    homeIntents = homeIntents,
                    openRequest = openRequest,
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

    override fun onResume() {
        super.onResume()
        refreshSystemStatus()
        // A focus session may have been started or ended in Curbox meanwhile, an appointment added.
        (application as CalmApplication).container.onReturn()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_MAIN) homeIntents++
        handleOpen(intent)
    }

    private fun handleOpen(intent: Intent) {
        if (intent.action != ACTION_OPEN) return
        val destination = intent.getStringExtra(EXTRA_DESTINATION)?.let { name ->
            Destination.entries.firstOrNull { it.name == name }
        } ?: return
        openRequest = OpenRequest(destination, (openRequest?.serial ?: 0) + 1)
    }

    private fun connectCurbox() {
        val request = (application as CalmApplication).container.curbox.permissionIntent() ?: return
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
        val container = (application as CalmApplication).container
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

    /** Calm's night colour as lock-screen and home wallpaper; asked for in the settings. */
    private fun applyCalmWallpaper() {
        lifecycleScope.launch {
            val done = withContext(Dispatchers.IO) {
                runCatching {
                    val bitmap = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(Palette.BACKGROUND_NIGHT.toInt())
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
            hasUsageAccess = (application as CalmApplication).container.usageRepository.hasPermission(),
            hasCalendarAccess = (application as CalmApplication).container.calendarRepository.hasPermission(),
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
            val ok = write(uri) { (application as CalmApplication).container.journal.read() }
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

/** [serial] makes a repeated tap on the same tile a new request. */
@Immutable
data class OpenRequest(val destination: MainActivity.Destination, val serial: Int)

@Immutable
data class SystemStatus(
    val isDefaultHome: Boolean = true,
    val isAccessibilityServiceEnabled: Boolean = false,
    val hasUsageAccess: Boolean = false,
    val hasNotificationAccess: Boolean = false,
    val hasCalendarAccess: Boolean = false,
)

private enum class Screen { Home, Search, Hub, Settings, Tools }

@Composable
private fun CalmApp(
    container: AppContainer,
    systemStatus: SystemStatus,
    homeIntents: Int,
    openRequest: OpenRequest?,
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
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }
    var toolsFor by rememberSaveable { mutableStateOf<String?>(null) }
    var settingsOnFocus by rememberSaveable { mutableStateOf(false) }

    val homeViewModel: HomeViewModel = viewModel(factory = container.viewModelFactory)
    val searchViewModel: SearchViewModel = viewModel(factory = container.viewModelFactory)

    fun goHome() {
        searchViewModel.clear()
        settingsOnFocus = false
        screen = Screen.Home
    }

    // Pressing Home always returns to the home screen.
    LaunchedEffect(homeIntents) { goHome() }

    // After the Home effect, so a tile tap that also started Calm wins.
    LaunchedEffect(openRequest) {
        when (openRequest?.destination) {
            MainActivity.Destination.Hub -> screen = Screen.Hub
            MainActivity.Destination.Focus -> {
                settingsOnFocus = true
                screen = Screen.Settings
            }
            null -> Unit
        }
    }

    LaunchedEffect(screen) {
        when (screen) {
            Screen.Search -> container.journal.used("Suche")
            Screen.Hub -> container.journal.used("Gesammelt")
            Screen.Settings -> container.journal.used("Einstellungen")
            Screen.Home, Screen.Tools -> Unit
        }
    }

    when (screen) {
        Screen.Home -> {
            val state by homeViewModel.uiState.collectAsStateWithLifecycle()
            // Back on the home screen has nowhere to go: consume it.
            BackHandler {}
            // Its notification icons are pulls; the time is on the home screen anyway.
            HideStatusBar(hidden = !state.showStatusBar)
            HomeScreen(
                state = state,
                showDefaultHomeHint = !systemStatus.isDefaultHome,
                onAppClick = homeViewModel::onAppClick,
                onEditTools = { key ->
                    toolsFor = key.value
                    screen = Screen.Tools
                },
                onShowDetails = homeViewModel::onShowDetails,
                onRemoveFavorite = homeViewModel::onRemoveFavorite,
                onStartOfferedFocus = homeViewModel::onStartOfferedFocus,
                onMomentClick = homeViewModel::onMomentClick,
                onMomentSeen = homeViewModel::onMomentSeen,
                onSearch = { screen = Screen.Search },
                onSwipe = { direction ->
                    when (homeViewModel.onSwipe(direction)) {
                        HomeNavigation.Search -> screen = Screen.Search
                        HomeNavigation.Hub -> screen = Screen.Hub
                        null -> Unit
                    }
                },
                onLongPress = {
                    settingsOnFocus = false
                    screen = Screen.Settings
                },
                onDoubleTap = { if (!homeViewModel.onDoubleTap()) onLockUnavailable() },
                onSetDefaultHome = onSetDefaultHome,
            )
        }

        Screen.Search -> {
            val state by searchViewModel.uiState.collectAsStateWithLifecycle()
            val query by searchViewModel.query.collectAsStateWithLifecycle()
            SearchScreen(
                state = state,
                query = query,
                onQueryChange = searchViewModel::onQueryChange,
                onLaunch = { key ->
                    if (key == HubTarget.KEY) {
                        searchViewModel.clear()
                        screen = Screen.Hub
                    } else if (searchViewModel.launch(key)) {
                        goHome()
                    }
                },
                onLaunchBestMatch = {
                    if (searchViewModel.launchBestMatch()) {
                        goHome()
                    } else if (searchViewModel.currentState().showHubEntry) {
                        searchViewModel.clear()
                        screen = Screen.Hub
                    }
                },
                onToggleFavorite = searchViewModel::toggleFavorite,
                onMarkDistracting = searchViewModel::markDistracting,
                onUndoMarkDistracting = searchViewModel::unmarkDistracting,
                onShowDetails = searchViewModel::showDetails,
                onToggleHidden = searchViewModel::toggleHidden,
                onRemoveShortcut = searchViewModel::removeShortcut,
                onRename = searchViewModel::rename,
                onClose = ::goHome,
            )
        }

        Screen.Hub -> {
            val viewModel: HubViewModel = viewModel(factory = container.viewModelFactory)
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val scope = rememberCoroutineScope()
            HubScreen(
                state = state,
                hasAccess = systemStatus.hasNotificationAccess,
                onOpen = { item -> scope.launch { if (viewModel.open(item.key, item.packageName)) goHome() } },
                onDismiss = viewModel::dismiss,
                onClearApp = viewModel::clearApp,
                onClearAll = viewModel::clearAll,
                onUndo = { viewModel.undoClear() },
                onGrantAccess = onOpenNotificationAccessSettings,
                onClose = ::goHome,
            )
        }

        Screen.Settings -> {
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
                startOnFocus = settingsOnFocus,
                onOpenFocus = viewModel::refreshCurbox,
                onStartFocus = viewModel::startFocus,
                onStopFocus = viewModel::stopFocus,
                onSetFocusMinutes = viewModel::setFocusMinutes,
                onSelectCurboxGroup = viewModel::selectCurboxGroup,
                onConnectCurbox = onConnectCurbox,
                onAddTile = onAddTile,
                onOpenNotificationAccessSettings = onOpenNotificationAccessSettings,
                onOpenAppInfo = onOpenAppInfo,
                onExport = onExport,
                onImport = onImport,
                onClose = ::goHome,
            )
        }

        Screen.Tools -> {
            val viewModel: SettingsViewModel = viewModel(factory = container.viewModelFactory)
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val favorite = toolsFor?.let(::AppKey)
            if (favorite == null) {
                LaunchedEffect(Unit) { goHome() }
            } else {
                ToolEditorScreen(
                    state = state,
                    favorite = favorite,
                    onToggleTool = viewModel::toggleTool,
                    onClose = ::goHome,
                )
            }
        }
    }
}
