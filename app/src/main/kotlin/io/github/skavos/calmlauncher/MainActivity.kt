package io.github.skavos.calmlauncher

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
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
import io.github.skavos.calmlauncher.data.system.CalmAccessibilityService
import io.github.skavos.calmlauncher.feature.home.HomeScreen
import io.github.skavos.calmlauncher.feature.home.HomeViewModel
import io.github.skavos.calmlauncher.feature.settings.SettingsScreen
import io.github.skavos.calmlauncher.feature.settings.SettingsViewModel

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
        val details = Intent(Settings.ACTION_ACCESSIBILITY_DETAILS_SETTINGS)
            .putExtra(Intent.EXTRA_COMPONENT_NAME, ComponentName(this, CalmAccessibilityService::class.java).flattenToString())
        if (!openSystemSettings(details)) openSystemSettings(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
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
)

private enum class Screen { Home, Settings }

@Composable
private fun CalmApp(
    container: AppContainer,
    systemStatus: SystemStatus,
    homeIntents: Int,
    onSetDefaultHome: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
) {
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }

    // Pressing Home always returns to the home screen.
    LaunchedEffect(homeIntents) { screen = Screen.Home }

    when (screen) {
        Screen.Home -> {
            val viewModel: HomeViewModel = viewModel(factory = container.viewModelFactory)
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            // Back on the home screen has nowhere to go: consume it.
            BackHandler {}
            HomeScreen(
                state = state,
                showDefaultHomeHint = !systemStatus.isDefaultHome,
                onFavoriteClick = viewModel::onFavoriteClick,
                onSwipe = viewModel::onSwipe,
                onLongPress = { screen = Screen.Settings },
                onSetDefaultHome = onSetDefaultHome,
            )
        }

        Screen.Settings -> {
            val viewModel: SettingsViewModel = viewModel(factory = container.viewModelFactory)
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            SettingsScreen(
                state = state,
                isDefaultHome = systemStatus.isDefaultHome,
                isAccessibilityServiceEnabled = systemStatus.isAccessibilityServiceEnabled,
                onToggleFavorite = viewModel::toggleFavorite,
                onMoveFavorite = viewModel::moveFavorite,
                onSetSwipeTarget = viewModel::setSwipeTarget,
                onSetDefaultHome = onSetDefaultHome,
                onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                onClose = { screen = Screen.Home },
            )
        }
    }
}
