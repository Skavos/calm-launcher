package io.github.skavos.calmlauncher

import android.content.Context
import android.os.SystemClock
import android.telecom.TelecomManager
import android.text.format.DateFormat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.skavos.calmlauncher.core.time.minuteTicks
import io.github.skavos.calmlauncher.data.apps.AppsRepository
import io.github.skavos.calmlauncher.data.apps.LauncherAppsRepository
import io.github.skavos.calmlauncher.data.gate.AppOpener
import io.github.skavos.calmlauncher.data.gate.EntryPass
import io.github.skavos.calmlauncher.data.gate.GateGrace
import io.github.skavos.calmlauncher.data.gate.GatePolicy
import io.github.skavos.calmlauncher.data.gate.GateReason
import io.github.skavos.calmlauncher.data.gate.GatingAppOpener
import io.github.skavos.calmlauncher.data.notifications.NotificationHub
import io.github.skavos.calmlauncher.data.settings.DataStoreSettingsRepository
import io.github.skavos.calmlauncher.data.settings.LauncherSettings
import io.github.skavos.calmlauncher.data.settings.SettingsRepository
import io.github.skavos.calmlauncher.data.system.AndroidSystemActions
import io.github.skavos.calmlauncher.data.system.SystemActions
import io.github.skavos.calmlauncher.data.usage.AndroidUsageRepository
import io.github.skavos.calmlauncher.data.usage.UsageRepository
import io.github.skavos.calmlauncher.feature.gate.GateActivity
import io.github.skavos.calmlauncher.feature.home.HomeViewModel
import io.github.skavos.calmlauncher.feature.hub.HubViewModel
import io.github.skavos.calmlauncher.feature.search.SearchViewModel
import io.github.skavos.calmlauncher.feature.settings.SettingsViewModel
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** Manual dependency injection: one instance per process, owned by [CalmApplication]. */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val launcherAppsRepository = LauncherAppsRepository(appContext, appScope)
    val appsRepository: AppsRepository = launcherAppsRepository
    val settingsRepository: SettingsRepository = DataStoreSettingsRepository(appContext.settingsDataStore)
    val systemActions: SystemActions = AndroidSystemActions(appContext)

    /** A web app was just pinned to Calm: show it without waiting for the system callback. */
    fun onShortcutPinned() = launcherAppsRepository.reload()
    val usageRepository: UsageRepository = AndroidUsageRepository(appContext)

    /** In memory only: after a reboot or process death every distracting app is gated again. */
    val gateGrace = GateGrace(now = SystemClock::elapsedRealtime)

    /** One-time pass for a web app opened from Calm (see [EntryPass]). */
    val entryPass = EntryPass(now = SystemClock::elapsedRealtime)

    /** Read synchronously by the accessibility service on every window change. */
    private val currentSettings: StateFlow<LauncherSettings> =
        settingsRepository.settings.stateIn(appScope, SharingStarted.Eagerly, LauncherSettings())

    /** Why [packageName] needs the pause right now (distracting, Nachtruhe, morning), or null. */
    fun gateReason(packageName: String): GateReason? {
        val now = LocalTime.now()
        return GatePolicy.reasonFor(packageName, currentSettings.value, now.hour * 60 + now.minute, ::isEssential)
    }

    /** Launches from Calm itself: distracting apps always, everything but allowed apps at night. */
    /** Reason and named time for the pause in front of [packageName]. */
    fun gateCopy(packageName: String): Pair<GateReason, String?> {
        val reason = gateReason(packageName) ?: GateReason.Distracting
        return reason to GatePolicy.untilFor(reason, currentSettings.value)
    }

    fun needsPause(packageName: String): Boolean = gateReason(packageName) != null

    /**
     * The accessibility catch-all stays on distracting apps only, also at night: it sees every
     * window (alarm screen, incoming call, installer) and must never stand in front of those.
     */
    fun isDistracting(packageName: String): Boolean = packageName in currentSettings.value.distractingPackages

    /** Never paused, not even at night: Calm itself, phone (emergencies), system settings. */
    private fun isEssential(packageName: String): Boolean =
        packageName == appContext.packageName ||
            packageName == SETTINGS_PACKAGE ||
            packageName == appContext.getSystemService(TelecomManager::class.java)?.defaultDialerPackage

    /** RAM only: the silent notification hub (CLAUDE.md). */
    val notificationHub = NotificationHub()

    /** Apps whose notifications leave the shade; read synchronously by the listener. */
    val hubPackages: StateFlow<Set<String>> =
        settingsRepository.settings
            .map { it.hubPackages }
            .distinctUntilChanged()
            .stateIn(appScope, SharingStarted.Eagerly, emptySet())

    /** Every app launch from Calm goes through here, so distracting apps always get the pause. */
    val appOpener: AppOpener = GatingAppOpener(
        apps = appsRepository,
        isDistracting = ::needsPause,
        grace = gateGrace,
        showGate = { key ->
            appContext.startActivity(GateActivity.intent(appContext, key.packageName, key, fromForeground = false))
        },
        entryPass = entryPass,
    )

    val viewModelFactory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            HomeViewModel(
                apps = appsRepository,
                settings = settingsRepository,
                opener = appOpener,
                systemActions = systemActions,
                usage = usageRepository,
                ticks = minuteTicks { LocalDateTime.now() },
                is24Hour = { DateFormat.is24HourFormat(appContext) },
            )
        }
        initializer {
            SettingsViewModel(apps = appsRepository, settings = settingsRepository)
        }
        initializer {
            HubViewModel(
                hub = notificationHub,
                apps = appsRepository,
                opener = appOpener,
                isDistracting = ::isDistracting,
                ticks = minuteTicks { LocalDateTime.now() },
            )
        }
        initializer {
            SearchViewModel(apps = appsRepository, settings = settingsRepository, opener = appOpener)
        }
    }

    private companion object {
        const val SETTINGS_PACKAGE = "com.android.settings"
    }
}
