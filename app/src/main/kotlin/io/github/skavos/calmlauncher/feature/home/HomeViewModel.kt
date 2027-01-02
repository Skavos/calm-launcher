package io.github.skavos.calmlauncher.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.skavos.calmlauncher.core.format.DurationFormat
import io.github.skavos.calmlauncher.core.gesture.SwipeDirection
import io.github.skavos.calmlauncher.core.time.ClockFormatter
import io.github.skavos.calmlauncher.data.apps.AppEntry
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.apps.AppsRepository
import io.github.skavos.calmlauncher.data.calendar.CalendarDay
import io.github.skavos.calmlauncher.data.calendar.CalendarEvent
import io.github.skavos.calmlauncher.data.calendar.CalendarRepository
import io.github.skavos.calmlauncher.data.focus.CurboxProblem
import io.github.skavos.calmlauncher.data.focus.FocusSession
import io.github.skavos.calmlauncher.data.gate.AppOpener
import io.github.skavos.calmlauncher.data.gate.OpenedFrom
import io.github.skavos.calmlauncher.data.journal.Journal
import io.github.skavos.calmlauncher.data.moments.Moment
import io.github.skavos.calmlauncher.data.moments.Moments
import io.github.skavos.calmlauncher.data.notifications.HubTarget
import io.github.skavos.calmlauncher.data.rest.NightRest
import io.github.skavos.calmlauncher.data.rest.RestPhase
import io.github.skavos.calmlauncher.data.settings.Favorites
import io.github.skavos.calmlauncher.data.settings.LauncherSettings
import io.github.skavos.calmlauncher.data.settings.SettingsRepository
import io.github.skavos.calmlauncher.data.system.SystemActions
import io.github.skavos.calmlauncher.data.usage.UsageRepository
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HomeNavigation { Search, Hub }

class HomeViewModel(
    /** The running focus session (see FocusRepository). */
    focus: Flow<FocusSession>,
    private val apps: AppsRepository,
    private val settings: SettingsRepository,
    private val opener: AppOpener,
    private val systemActions: SystemActions,
    usage: UsageRepository,
    calendar: CalendarRepository,
    ticks: Flow<LocalDateTime>,
    private val is24Hour: () -> Boolean,
    /** Starts a focus session; at night it lasts until after wake-up (see FocusPlan). */
    private val startFocus: () -> Unit = {},
    /** Emits when Calm comes back to the front: an appointment or a permission may be new. */
    returns: Flow<Any> = flowOf(Unit),
    private val journal: Journal? = null,
    private val formatter: ClockFormatter = ClockFormatter(),
    private val zone: ZoneId = ZoneId.systemDefault(),
    private val clock: () -> LocalDateTime = LocalDateTime::now,
) : ViewModel() {

    private val currentSettings: StateFlow<LauncherSettings> =
        settings.settings.stateIn(viewModelScope, SharingStarted.Eagerly, LauncherSettings())

    /**
     * Refreshed on every minute tick while the home screen is visible. stateIn keeps the last
     * value across short absences, so the line never flickers and never falls back to "0 Min.".
     */
    private val screenTime: StateFlow<String?> =
        combine(ticks, settings.settings.map { it.showScreenTime }.distinctUntilChanged()) { _, show -> show }
            .map { show -> if (show) usage.today()?.let { DurationFormat.format(it.totalMillis) } else null }
            .distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000), null)

    /** Today's appointments, refreshed like [screenTime]; null while Calm may not read the calendar. */
    private val events: StateFlow<List<CalendarEvent>?> =
        combine(ticks, returns) { _, _ -> }
            .map { calendar.today() }
            .distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000), null)

    /** What comes from the system's own databases, bundled because combine takes five flows. */
    private val fromSystem = combine(screenTime, events, ::Pair)

    val uiState: StateFlow<HomeUiState> =
        combine(apps.apps, settings.settings, ticks, fromSystem, focus) { appList, stored, now, (usageText, today), session ->
            val launcherSettings = stored.forNight(now)
            val moment = Moments.lineAt(now, stored, today, appList)
            val visible = appList.filterNot { launcherSettings.isDistracting(it.key) }
            val focusEndTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(session.until), zone)
            val minuteOfDay = now.hour * 60 + now.minute
            val phase = if (launcherSettings.nightRestEnabled) {
                NightRest.phaseAt(minuteOfDay, launcherSettings.bedtimeMinute, launcherSettings.wakeMinute)
            } else {
                RestPhase.None
            }
            val focusRunning = focusEndTime.isAfter(now)
            HomeUiState(
                time = formatter.time(now.toLocalTime(), is24Hour()),
                date = formatter.date(now.toLocalDate()),
                favorites = Favorites.resolve(launcherSettings.favorites, visible).map { favorite ->
                    favorite.toUi(tools = Favorites.resolve(launcherSettings.tools[favorite.key].orEmpty(), visible))
                },
                nextEvent = today?.takeIf { stored.showNextEvent }?.let { CalendarDay.next(it, now) }?.let {
                    EventUi(formatter.time(it.start.toLocalTime(), is24Hour = true), it.title)
                },
                screenTime = usageText,
                focusUntil = if (focusRunning) NightRest.format(focusEndTime.hour * 60 + focusEndTime.minute) else null,
                focusLacksCurbox = focusRunning && session.curboxProblem.let { it != null && it != CurboxProblem.NoAnswer },
                focusLeft = if (focusRunning) {
                    (Duration.between(now, focusEndTime).toMillis() / 60_000f / launcherSettings.focusMinutes).coerceIn(0f, 1f)
                } else {
                    null
                },
                restLine = NightRest.lineAt(
                    minuteOfDay = minuteOfDay,
                    enabled = launcherSettings.nightRestEnabled,
                    bedtime = launcherSettings.bedtimeMinute,
                    wake = launcherSettings.wakeMinute,
                ).takeUnless { it?.phase == RestPhase.WindDown && moment?.moment == Moment.LightsOut }, // says it already
                focusOffer = when {
                    focusRunning -> null
                    phase == RestPhase.None -> null
                    // Evening and night, and right after waking, when the hand reaches for the phone out of habit.
                    else -> FocusOffer(until = NightRest.format(launcherSettings.wakeMinute + NightRest.MORNING_MINUTES))
                },
                moment = moment,
                showStatusBar = launcherSettings.showStatusBar,
                isLoaded = true,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000), HomeUiState.Initial)

    /** Opens a favourite or one of its tools. */
    fun onAppClick(key: AppKey) {
        val isFavorite = uiState.value.favorites.any { it.key == key }
        opener.open(key, if (isFavorite) OpenedFrom.Favorite else OpenedFrom.Related)
    }

    /** Taps on the line; opening its app is also what settles it (see AppContainer). */
    fun onMomentClick(key: AppKey) {
        opener.open(key, OpenedFrom.Line)
    }

    private var lastSeen: Pair<Moment, LocalDate>? = null

    /** The line is on screen; noted once per night, not on every look at the home screen. */
    fun onMomentSeen(moment: Moment) {
        val seen = moment to Moments.dayOf(clock())
        if (seen == lastSeen) return
        lastSeen = seen
        journal?.lineSeen(moment)
    }

    fun onShowDetails(key: AppKey): Boolean = apps.showDetails(key)

    /** Long-press menu on a favourite: remove it where you see it. */
    fun onRemoveFavorite(key: AppKey) {
        viewModelScope.launch {
            val current = settings.settings.first()
            val visible = apps.apps.first().filterNot { current.isDistracting(it.key) }
            val keys = Favorites.resolve(current.favorites, visible).map { it.key }
            if (key in keys) settings.setFavorites(keys - key)
        }
    }

    /** The evening or morning offer: runs until half an hour after wake-up (see FocusPlan). */
    fun onStartOfferedFocus() = startFocus()

    /** Double tap on free space. Returns false if locking needs the accessibility service. */
    fun onDoubleTap(): Boolean = systemActions.lockScreen().also { locked -> if (locked) journal?.used("Sperren") }

    /** Performs the swipe; returns where the UI should navigate, if anywhere. */
    fun onSwipe(direction: SwipeDirection): HomeNavigation? {
        when (direction) {
            SwipeDirection.Down -> {
                journal?.used("Leiste")
                systemActions.expandNotifications()
            }
            SwipeDirection.Up -> return HomeNavigation.Search
            SwipeDirection.Left, SwipeDirection.Right -> {
                val target = currentSettings.value.swipeTarget(direction) ?: return null
                if (target == HubTarget.KEY) return HomeNavigation.Hub
                opener.open(target, OpenedFrom.Swipe)
            }
        }
        return null
    }

    private fun AppEntry.toUi(tools: List<AppEntry>) = FavoriteUi(
        key = key,
        label = label,
        isWorkProfile = isWorkProfile,
        tools = tools.map { ToolUi(it.key, it.label) },
    )
}
