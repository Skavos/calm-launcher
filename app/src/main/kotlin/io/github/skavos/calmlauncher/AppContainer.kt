package io.github.skavos.calmlauncher

import android.content.Context
import android.content.pm.PackageManager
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
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.apps.AppsRepository
import io.github.skavos.calmlauncher.data.apps.LauncherAppsRepository
import io.github.skavos.calmlauncher.data.apps.RenamedAppsRepository
import io.github.skavos.calmlauncher.data.calendar.AndroidCalendarRepository
import io.github.skavos.calmlauncher.data.calendar.CalendarRepository
import io.github.skavos.calmlauncher.data.focus.AndroidCurbox
import io.github.skavos.calmlauncher.data.focus.FocusRepository
import io.github.skavos.calmlauncher.data.gate.AppOpener
import io.github.skavos.calmlauncher.data.gate.EntryPass
import io.github.skavos.calmlauncher.data.gate.GateGrace
import io.github.skavos.calmlauncher.data.gate.GatePolicy
import io.github.skavos.calmlauncher.data.gate.GateReason
import io.github.skavos.calmlauncher.data.gate.GatingAppOpener
import io.github.skavos.calmlauncher.data.gate.OpenedFrom
import io.github.skavos.calmlauncher.data.journal.Journal
import io.github.skavos.calmlauncher.data.journal.PauseOutcome
import io.github.skavos.calmlauncher.data.moments.MomentKeeper
import io.github.skavos.calmlauncher.data.notifications.NotificationHub
import io.github.skavos.calmlauncher.data.settings.DataStoreSettingsRepository
import io.github.skavos.calmlauncher.data.settings.LauncherSettings
import io.github.skavos.calmlauncher.data.settings.SettingsRepository
import io.github.skavos.calmlauncher.data.system.AndroidSystemActions
import io.github.skavos.calmlauncher.data.system.SystemActions
import io.github.skavos.calmlauncher.data.usage.AndroidUsageRepository
import io.github.skavos.calmlauncher.data.usage.UsageRepository
import io.github.skavos.calmlauncher.feature.focus.FocusTileService
import io.github.skavos.calmlauncher.feature.gate.GateActivity
import io.github.skavos.calmlauncher.feature.gate.Pause
import io.github.skavos.calmlauncher.feature.home.HomeViewModel
import io.github.skavos.calmlauncher.feature.hub.HubViewModel
import io.github.skavos.calmlauncher.feature.search.SearchViewModel
import io.github.skavos.calmlauncher.feature.settings.SettingsViewModel
import io.github.skavos.calmlauncher.feature.stage.StageHost
import io.github.skavos.calmlauncher.feature.stage.StageViewModel
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** Manual dependency injection: one instance per process, owned by [CalmApplication]. */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val launcherAppsRepository = LauncherAppsRepository(appContext, appScope)
    val settingsRepository: SettingsRepository = DataStoreSettingsRepository(appContext.settingsDataStore)

    /** Apps with the names the user gave them; everything in Calm reads apps through this. */
    val appsRepository: AppsRepository =
        RenamedAppsRepository(launcherAppsRepository, settingsRepository.settings.map { it.customLabels })
    val systemActions: SystemActions = AndroidSystemActions(appContext)

    /** A web app was just pinned to Calm: show it without waiting for the system callback. */
    fun onShortcutPinned() = launcherAppsRepository.reload()
    val usageRepository: UsageRepository = AndroidUsageRepository(appContext)
    val calendarRepository: CalendarRepository = AndroidCalendarRepository(appContext)

    /** What is opened when and from where, kept on the phone only (see [Journal]). */
    val journal = Journal(
        file = File(appContext.filesDir, "nutzung.csv"),
        scope = appScope,
        isOn = { settingsRepository.settings.first().keepJournal },
    )

    private val momentKeeper = MomentKeeper(settingsRepository, appsRepository, calendarRepository)

    private val returns = MutableStateFlow(0)

    /** Calm is in front again: focus, calendar or a permission may have changed meanwhile. */
    fun onReturn() {
        returns.update { it + 1 }
        // Without the accessibility service this is all Calm learns about an app being left.
        gateGrace.leftAll()
        refreshFocus()
    }

    /** In memory only: after a reboot or process death every distracting app is gated again. */
    val gateGrace = GateGrace(now = SystemClock::elapsedRealtime)

    /** One-time pass for a web app opened from Calm (see [EntryPass]). */
    val entryPass = EntryPass(now = SystemClock::elapsedRealtime)

    /** Read synchronously by the accessibility service on every window change. */
    val currentSettings: StateFlow<LauncherSettings> =
        settingsRepository.settings.stateIn(appScope, SharingStarted.Eagerly, LauncherSettings())

    /** Curbox's on-device API, if Curbox is installed (see [AndroidCurbox]). */
    val curbox = AndroidCurbox(appContext)

    /** Focus sessions: Calm's own, or run by Curbox when a Curbox group is chosen. */
    val focus = FocusRepository(
        settings = settingsRepository,
        curbox = curbox,
        scope = appScope,
        now = System::currentTimeMillis,
        onStarted = {
            gateGrace.clear()
            FocusTileService.requestUpdate(appContext)
        },
        tonight = { it.forNight(LocalDateTime.now()) },
    )

    /** Starts focus from the tile or the settings; returns the end in epoch millis. */
    suspend fun startFocus(): Long {
        journal.used("Fokus")
        val end = focus.start(minuteOfDayNow())
        FocusTileService.requestUpdate(appContext)
        return end
    }

    /** From the tile: runs on even if the shade closes before Curbox has answered. */
    fun startFocusInBackground() {
        appScope.launch { startFocus() }
    }

    /** Tile services report being added or removed; settings then offer the tile or not. */
    fun markTile(tile: String, added: Boolean) {
        if ((tile in currentSettings.value.addedTiles) == added) return
        appScope.launch { settingsRepository.setTileAdded(tile, added) }
    }

    /** Ends focus early; false if Curbox keeps the session. */
    suspend fun stopFocus(): Boolean = focus.stop().also { FocusTileService.requestUpdate(appContext) }

    private var lastFocusRefresh = 0L

    /**
     * Reads Curbox's session when Calm starts or comes to the front (at most every 30 s;
     * the tile reads it itself whenever the shade opens). No background polling.
     */
    private fun refreshFocus() {
        val now = SystemClock.elapsedRealtime()
        if (lastFocusRefresh != 0L && now - lastFocusRefresh < FOCUS_REFRESH_MILLIS) return
        lastFocusRefresh = now
        appScope.launch { focus.refresh() }
    }

    /** Why [packageName] needs the pause right now (distracting, Nachtruhe, morning, focus), or null. */
    fun gateReason(packageName: String): GateReason? = GatePolicy.reasonFor(
        packageName = packageName,
        settings = currentSettings.value.forNight(LocalDateTime.now()),
        minuteOfDay = minuteOfDayNow(),
        isEssential = ::isEssential,
        focusActive = focus.isActive(),
    )

    /** Reason and named time for the pause in front of [packageName]. */
    fun gateCopy(packageName: String): Pair<GateReason, String?> {
        val reason = gateReason(packageName) ?: GateReason.Distracting
        val focusEnd = Instant.ofEpochMilli(focus.session.value.until).atZone(ZoneId.systemDefault()).toLocalTime()
        return reason to GatePolicy.untilFor(reason, currentSettings.value.forNight(LocalDateTime.now()), focusEnd.hour * 60 + focusEnd.minute)
    }

    /** One breathing pause in front of [packageName]; with the person's own name for the app, if [key] has one. */
    fun newPause(packageName: String, key: AppKey? = null): Pause {
        val (reason, until) = gateCopy(packageName)
        val label = key?.let { currentSettings.value.customLabels[it] } ?: labelOf(packageName)
        return Pause(packageName, label, gateGrace, reason, until)
    }

    private fun labelOf(packageName: String): String = try {
        appContext.packageManager.run { getApplicationLabel(getApplicationInfo(packageName, 0)).toString() }
    } catch (e: PackageManager.NameNotFoundException) {
        packageName
    }

    /**
     * Set while Calm's own screen is in front: the pause then rises out of what is already there.
     * Otherwise it comes as an activity of its own, in front of the other app.
     */
    var pauseInPlace: ((AppKey) -> Unit)? = null

    private var handedOver: Pair<Pause, Long>? = null

    /** "Zurück zum Alltag" in front of another app: the home screen takes over with the same picture. */
    fun handOver(pause: Pause) {
        handedOver = pause to SystemClock.elapsedRealtime()
    }

    /** Only right away: if another launcher answered instead, the picture is stale. */
    fun takeHandedOver(): Pause? = handedOver
        ?.takeIf { (_, at) -> SystemClock.elapsedRealtime() - at < HAND_OVER_MILLIS }
        ?.first
        .also { handedOver = null }

    /** Launches from Calm itself: distracting apps always, everything but allowed apps at night. */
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

    /** RAM only: the silent notification hub (AGENTS.md). */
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
            pauseInPlace?.invoke(key)
                ?: appContext.startActivity(GateActivity.intent(appContext, key.packageName, key, fromForeground = false))
        },
        entryPass = entryPass,
        onOpened = ::onOpened,
    )

    private fun onOpened(key: AppKey, from: OpenedFrom, paused: Boolean) {
        appScope.launch {
            val label = appsRepository.apps.first().firstOrNull { it.key == key }?.label ?: key.packageName
            journal.opened(label, from, paused)
            if (!paused) momentKeeper.onOpened(key, byLine = from == OpenedFrom.Line)
        }
    }

    private val stageHost = object : StageHost {
        override fun newPause(key: AppKey) = newPause(key.packageName, key)
        override fun launch(key: AppKey) = appsRepository.launch(key)
        override fun onPauseEnded(pause: Pause, outcome: PauseOutcome) = journal.pauseEnded(pause.label, outcome)
        override fun onNotOpened(pause: Pause) = gateGrace.left(pause.packageName)
        override fun lockScreen() {
            systemActions.lockScreen()
        }
    }

    val viewModelFactory: ViewModelProvider.Factory = viewModelFactory {
        initializer { StageViewModel(stageHost) }
        initializer {
            HomeViewModel(
                focus = focus.session,
                apps = appsRepository,
                settings = settingsRepository,
                opener = appOpener,
                systemActions = systemActions,
                usage = usageRepository,
                calendar = calendarRepository,
                ticks = minuteTicks(returns) { LocalDateTime.now() },
                is24Hour = { DateFormat.is24HourFormat(appContext) },
                startFocus = ::startFocusInBackground,
                returns = returns,
                journal = journal,
            )
        }
        initializer {
            SettingsViewModel(
                apps = appsRepository,
                settings = settingsRepository,
                focus = focus,
                launchFocus = ::startFocus,
                endFocus = ::stopFocus,
            )
        }
        initializer {
            HubViewModel(
                hub = notificationHub,
                apps = appsRepository,
                opener = appOpener,
                isDistracting = ::isDistracting,
                ticks = minuteTicks(returns) { LocalDateTime.now() },
            )
        }
        initializer {
            SearchViewModel(apps = appsRepository, settings = settingsRepository, opener = appOpener)
        }
    }

    init {
        refreshFocus()
        appScope.launch { journal.tidy() }
    }

    private fun minuteOfDayNow(): Int = LocalTime.now().let { it.hour * 60 + it.minute }

    private companion object {
        const val SETTINGS_PACKAGE = "com.android.settings"
        const val FOCUS_REFRESH_MILLIS = 30_000L
        const val HAND_OVER_MILLIS = 2_000L
    }
}
