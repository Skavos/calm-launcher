package io.github.skavos.calmlauncher.testing

import io.github.skavos.calmlauncher.core.gesture.SwipeDirection
import io.github.skavos.calmlauncher.data.apps.AppEntry
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.apps.AppsRepository
import io.github.skavos.calmlauncher.data.calendar.CalendarEvent
import io.github.skavos.calmlauncher.data.calendar.CalendarRepository
import io.github.skavos.calmlauncher.data.gate.AppOpener
import io.github.skavos.calmlauncher.data.gate.OpenedFrom
import io.github.skavos.calmlauncher.data.moments.Moment
import io.github.skavos.calmlauncher.data.settings.LauncherSettings
import io.github.skavos.calmlauncher.data.settings.SettingsCodec
import io.github.skavos.calmlauncher.data.settings.SettingsRepository
import io.github.skavos.calmlauncher.data.settings.SleepPlan
import io.github.skavos.calmlauncher.data.system.SystemActions
import io.github.skavos.calmlauncher.data.usage.UsageRepository
import io.github.skavos.calmlauncher.data.usage.UsageSnapshot
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

fun app(label: String, isWorkProfile: Boolean = false): AppEntry =
    AppEntry(AppKey.of("test.${label.lowercase()}", "Main", if (isWorkProfile) 10 else 0), label, isWorkProfile)

/** A web app pinned from Firefox, whose shortcut id is the start address. */
fun webApp(label: String, path: String): AppEntry =
    AppEntry(AppKey.ofShortcut("org.mozilla.firefox", "https://example.org/$path/", 0), label)

class FakeAppsRepository(initial: List<AppEntry> = emptyList()) : AppsRepository {
    override val apps = MutableStateFlow(initial)
    val launched = mutableListOf<AppKey>()

    override fun launch(key: AppKey): Boolean = launched.add(key)

    val detailsShown = mutableListOf<AppKey>()

    override fun showDetails(key: AppKey): Boolean = detailsShown.add(key)

    override fun removeShortcut(key: AppKey): Boolean {
        if (!key.isShortcut) return false
        apps.value = apps.value.filterNot { it.key == key }
        return true
    }
}

class FakeSettingsRepository(initial: LauncherSettings = LauncherSettings()) : SettingsRepository {
    override val settings = MutableStateFlow(initial)

    override suspend fun setFavorites(favorites: List<AppKey>) {
        settings.update { it.copy(favorites = favorites) }
    }

    override suspend fun setSwipeTarget(direction: SwipeDirection, app: AppKey?) {
        settings.update {
            when (direction) {
                SwipeDirection.Left -> it.copy(swipeLeft = app)
                SwipeDirection.Right -> it.copy(swipeRight = app)
                else -> error("not configurable")
            }
        }
    }

    override suspend fun setTools(favorite: AppKey, tools: List<AppKey>) {
        settings.update { it.copy(tools = it.tools + (favorite to tools)) }
    }

    override suspend fun setDistracting(packageName: String, distracting: Boolean) {
        settings.update {
            it.copy(
                distractingPackages = if (distracting) it.distractingPackages + packageName else it.distractingPackages - packageName,
            )
        }
    }

    override suspend fun setShowScreenTime(show: Boolean) {
        settings.update { it.copy(showScreenTime = show) }
    }

    override suspend fun setAlwaysDark(dark: Boolean) {
        settings.update { it.copy(alwaysDark = dark) }
    }

    override suspend fun setShowStatusBar(show: Boolean) {
        settings.update { it.copy(showStatusBar = show) }
    }

    override suspend fun replaceAll(settings: LauncherSettings) {
        this.settings.value = settings
    }

    override suspend fun setNightRestEnabled(enabled: Boolean) {
        settings.update { it.copy(nightRestEnabled = enabled) }
    }

    override suspend fun setBedtime(minute: Int) {
        settings.update { it.copy(bedtimeMinute = minute) }
    }

    override suspend fun setWakeTime(minute: Int) {
        settings.update { it.copy(wakeMinute = minute) }
    }

    override suspend fun setSleepPlan(plan: SleepPlan) {
        settings.update {
            it.copy(
                bedtimeMinute = plan.usual.bedtimeMinute,
                wakeMinute = plan.usual.wakeMinute,
                freeDays = plan.freeDays,
                freeDaysEnabled = true,
                freeBedtimeMinute = plan.free.bedtimeMinute,
                freeWakeMinute = plan.free.wakeMinute,
            )
        }
    }

    override suspend fun setFreeDaysEnabled(enabled: Boolean) {
        settings.update { it.copy(freeDaysEnabled = enabled) }
    }

    override suspend fun setMomentShown(moment: Moment, shown: Boolean) {
        settings.update { it.copy(mutedMoments = if (shown) it.mutedMoments - moment else it.mutedMoments + moment) }
    }

    override suspend fun settleMoment(moment: Moment, day: LocalDate) {
        settings.update { it.copy(settledMoments = it.settledMoments + (moment to day)) }
    }

    override suspend fun setShowNextEvent(show: Boolean) {
        settings.update { it.copy(showNextEvent = show) }
    }

    override suspend fun setKeepJournal(keep: Boolean) {
        settings.update { it.copy(keepJournal = keep) }
    }

    override suspend fun setFocusMinutes(minutes: Int) {
        settings.update { it.copy(focusMinutes = minutes) }
    }

    override suspend fun setCurboxGroup(id: String?, name: String?) {
        settings.update { it.copy(curboxGroupId = id, curboxGroupName = if (id == null) null else name) }
    }

    override suspend fun setFocusUntil(epochMillis: Long) {
        settings.update { it.copy(focusUntil = epochMillis) }
    }

    override suspend fun setTileAdded(tile: String, added: Boolean) {
        settings.update { it.copy(addedTiles = if (added) it.addedTiles + tile else it.addedTiles - tile) }
    }

    override suspend fun setAlwaysAllowed(packageName: String, allowed: Boolean) {
        settings.update {
            it.copy(alwaysAllowedPackages = if (allowed) it.alwaysAllowedPackages + packageName else it.alwaysAllowedPackages - packageName)
        }
    }

    override suspend fun setCustomLabel(app: AppKey, label: String?) {
        val clean = label?.let(SettingsCodec::cleanLabel)
        settings.update { it.copy(customLabels = if (clean == null) it.customLabels - app else it.customLabels + (app to clean)) }
    }

    override suspend fun setHidden(app: AppKey, hidden: Boolean) {
        settings.update { it.copy(hiddenApps = if (hidden) it.hiddenApps + app else it.hiddenApps - app) }
    }

    override suspend fun setCollected(packageName: String, collected: Boolean) {
        settings.update {
            it.copy(
                collectedPackages = if (collected) it.collectedPackages + packageName else it.collectedPackages - packageName,
            )
        }
    }
}

class FakeUsageRepository(
    var snapshot: UsageSnapshot? = null,
    var permission: Boolean = true,
) : UsageRepository {
    override fun hasPermission(): Boolean = permission

    override suspend fun today(): UsageSnapshot? = if (permission) snapshot else null
}

class FakeCalendarRepository(var events: List<CalendarEvent>? = emptyList()) : CalendarRepository {
    override fun hasPermission(): Boolean = events != null

    override suspend fun today(): List<CalendarEvent>? = events
}

/** Records opened keys; distracting packages are "gated" instead of launched. */
class FakeAppOpener(private val distracting: Set<String> = emptySet()) : AppOpener {
    val opened = mutableListOf<AppKey>()
    val gated = mutableListOf<AppKey>()
    val sources = mutableListOf<OpenedFrom>()

    override fun open(key: AppKey, from: OpenedFrom): Boolean {
        sources += from
        if (key.packageName in distracting) gated += key else opened += key
        return true
    }
}

class FakeSystemActions : SystemActions {
    var expandCount = 0
        private set

    override fun expandNotifications(): Boolean {
        expandCount++
        return true
    }

    var canLock = true
    var lockCount = 0
        private set

    override fun lockScreen(): Boolean {
        if (canLock) lockCount++
        return canLock
    }
}
