package io.github.skavos.calmlauncher

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.skavos.calmlauncher.core.designsystem.CalmTheme
import io.github.skavos.calmlauncher.core.gesture.SwipeDirection
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.system.CalmAccessibilityService
import io.github.skavos.calmlauncher.feature.home.HomeScreen
import io.github.skavos.calmlauncher.feature.home.HomeViewModel
import io.github.skavos.calmlauncher.feature.search.SearchScreen
import io.github.skavos.calmlauncher.feature.search.SearchViewModel
import io.github.skavos.calmlauncher.feature.settings.SettingsScreen
import io.github.skavos.calmlauncher.feature.settings.SettingsViewModel
import io.github.skavos.calmlauncher.feature.settings.ToolEditorScreen

/** Single activity. Registered for CATEGORY_HOME; see AndroidManifest.xml. */
class MainActivity : ComponentActivity() {

    private var systemStatus by mutableStateOf(SystemStatus())

    /** Incremented on every HOME intent so the UI can return to the home screen. */
    private var homeIntents by mutableIntStateOf(0)

    private val defaultHomeRequest =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            refreshSystemStatus()
            // The role dialog is suppressed after repeated refusals; offer the system page instead.
            if (!systemStatus.isDefaultHome) openSystemSettings(Intent(Settings.ACTION_HOME_SETTINGS))
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Calm is always dark: light system-bar icons regardless of the system theme.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val container = (application as CalmApplication).container
        setContent {
            CalmTheme {
                CalmApp(
                    container = container,
                    systemStatus = systemStatus,
                    homeIntents = homeIntents,
                    onSetDefaultHome = ::requestDefaultHome,
                    onOpenAccessibilitySettings = ::openAccessibilitySettings,
                    onOpenUsageAccessSettings = ::openUsageAccessSettings,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshSystemStatus()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_MAIN) homeIntents++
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

    private fun openAccessibilitySettings() {
        openSystemSettings(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    /** Deep-links to Calm's own entry where One UI supports it, else the list of all apps. */
    private fun openUsageAccessSettings() {
        val direct = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, Uri.fromParts("package", packageName, null))
        if (!openSystemSettings(direct)) openSystemSettings(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
    }

    private fun openSystemSettings(intent: Intent): Boolean = try {
        startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}

@Immutable
data class SystemStatus(
    val isDefaultHome: Boolean = true,
    val isAccessibilityServiceEnabled: Boolean = false,
    val hasUsageAccess: Boolean = false,
)

private enum class Screen { Home, Search, Settings, Tools }

@Composable
private fun CalmApp(
    container: AppContainer,
    systemStatus: SystemStatus,
    homeIntents: Int,
    onSetDefaultHome: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
) {
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }
    var toolsFor by rememberSaveable { mutableStateOf<String?>(null) }

    val homeViewModel: HomeViewModel = viewModel(factory = container.viewModelFactory)
    val searchViewModel: SearchViewModel = viewModel(factory = container.viewModelFactory)

    fun goHome() {
        searchViewModel.clear()
        screen = Screen.Home
    }

    // Pressing Home always returns to the home screen.
    LaunchedEffect(homeIntents) { goHome() }

    when (screen) {
        Screen.Home -> {
            val state by homeViewModel.uiState.collectAsStateWithLifecycle()
            // Back on the home screen has nowhere to go: consume it.
            BackHandler {}
            HomeScreen(
                state = state,
                showDefaultHomeHint = !systemStatus.isDefaultHome,
                onAppClick = homeViewModel::onAppClick,
                onEditTools = { key ->
                    toolsFor = key.value
                    screen = Screen.Tools
                },
                onSearch = { screen = Screen.Search },
                onSwipe = { direction ->
                    if (direction == SwipeDirection.Up) screen = Screen.Search else homeViewModel.onSwipe(direction)
                },
                onLongPress = { screen = Screen.Settings },
                onSetDefaultHome = onSetDefaultHome,
            )
        }

        Screen.Search -> {
            val state by searchViewModel.uiState.collectAsStateWithLifecycle()
            SearchScreen(
                state = state,
                onQueryChange = searchViewModel::onQueryChange,
                onLaunch = { key -> if (searchViewModel.launch(key)) goHome() },
                onLaunchBestMatch = { if (searchViewModel.launchBestMatch()) goHome() },
                onClose = ::goHome,
            )
        }

        Screen.Settings -> {
            val viewModel: SettingsViewModel = viewModel(factory = container.viewModelFactory)
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            SettingsScreen(
                state = state,
                isDefaultHome = systemStatus.isDefaultHome,
                isAccessibilityServiceEnabled = systemStatus.isAccessibilityServiceEnabled,
                hasUsageAccess = systemStatus.hasUsageAccess,
                onToggleFavorite = viewModel::toggleFavorite,
                onMoveFavorite = viewModel::moveFavorite,
                onSetSwipeTarget = viewModel::setSwipeTarget,
                onSetDefaultHome = onSetDefaultHome,
                onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                onToggleDistracting = viewModel::toggleDistracting,
                onSetShowScreenTime = viewModel::setShowScreenTime,
                onOpenUsageAccessSettings = onOpenUsageAccessSettings,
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
