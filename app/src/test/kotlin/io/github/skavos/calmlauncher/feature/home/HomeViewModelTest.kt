package io.github.skavos.calmlauncher.feature.home

import io.github.skavos.calmlauncher.core.gesture.SwipeDirection
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.calendar.CalendarEvent
import io.github.skavos.calmlauncher.data.focus.FocusSession
import io.github.skavos.calmlauncher.data.gate.OpenedFrom
import io.github.skavos.calmlauncher.data.moments.Moment
import io.github.skavos.calmlauncher.data.moments.MomentLine
import io.github.skavos.calmlauncher.data.notifications.HubTarget
import io.github.skavos.calmlauncher.data.rest.RestLine
import io.github.skavos.calmlauncher.data.rest.RestPhase
import io.github.skavos.calmlauncher.data.settings.LauncherSettings
import io.github.skavos.calmlauncher.data.usage.UsageSnapshot
import io.github.skavos.calmlauncher.testing.FakeAppOpener
import io.github.skavos.calmlauncher.testing.FakeAppsRepository
import io.github.skavos.calmlauncher.testing.FakeCalendarRepository
import io.github.skavos.calmlauncher.testing.FakeSettingsRepository
import io.github.skavos.calmlauncher.testing.FakeSystemActions
import io.github.skavos.calmlauncher.testing.FakeUsageRepository
import io.github.skavos.calmlauncher.testing.MainDispatcherRule
import io.github.skavos.calmlauncher.testing.app
import io.github.skavos.calmlauncher.testing.webApp
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val calendar = app("Kalender")
    private val tasks = app("Tasks")
    private val maps = app("Karten")

    private val apps = FakeAppsRepository(listOf(calendar, maps, tasks))
    private val system = FakeSystemActions()
    private val opener = FakeAppOpener(distracting = setOf(tasks.key.packageName))
    private val usage = FakeUsageRepository()
    private val appointments = FakeCalendarRepository()

    private val focus = MutableStateFlow(FocusSession())

    private fun viewModel(
        settings: LauncherSettings,
        at: LocalDateTime = LocalDateTime.of(2026, 12, 21, 7, 42),
        is24Hour: Boolean = true,
    ) =
        HomeViewModel(
            focus = focus,
            zone = ZoneOffset.UTC,
            apps = apps,
            settings = FakeSettingsRepository(settings),
            opener = opener,
            systemActions = system,
            usage = usage,
            calendar = appointments,
            ticks = flowOf(at),
            is24Hour = { is24Hour },
        )

    @Test
    fun `state shows clock, date and favourites in stored order`() = runTest {
        val vm = viewModel(LauncherSettings(favorites = listOf(tasks.key, AppKey("gone/X#0"), calendar.key)))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        val state = vm.uiState.value
        assertTrue(state.isLoaded)
        assertEquals("07:42", state.time)
        assertEquals("Montag, 21. Dezember", state.date)
        assertEquals(listOf("Tasks", "Kalender"), state.favorites.map { it.label })
    }

    @Test
    fun `the next appointment stands under the date, if wanted and allowed`() = runTest {
        val at = LocalDateTime.of(2026, 12, 21, 12, 0)
        appointments.events = listOf(CalendarEvent("Zahnarzt", at.plusHours(2), at.plusHours(3)))
        fun eventWith(settings: LauncherSettings, is24Hour: Boolean = true): EventUi? {
            val vm = viewModel(settings, at, is24Hour)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
            return vm.uiState.value.nextEvent
        }

        assertEquals(EventUi("14:00", "Zahnarzt"), eventWith(LauncherSettings()))
        // "2:00 Zahnarzt" would leave open whether it is at night.
        assertEquals("14:00", eventWith(LauncherSettings(), is24Hour = false)?.time)
        assertNull(eventWith(LauncherSettings(showNextEvent = false)))
        appointments.events = null
        assertNull(eventWith(LauncherSettings()))
    }

    @Test
    fun `coming back to Calm reads the calendar again`() = runTest {
        val at = LocalDateTime.of(2026, 12, 21, 12, 0)
        val returns = MutableStateFlow(0)
        appointments.events = null
        val vm = HomeViewModel(
            focus = focus,
            zone = ZoneOffset.UTC,
            apps = apps,
            settings = FakeSettingsRepository(),
            opener = opener,
            systemActions = system,
            usage = usage,
            calendar = appointments,
            ticks = flowOf(at),
            is24Hour = { true },
            returns = returns,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        assertNull(vm.uiState.value.nextEvent)

        appointments.events = listOf(CalendarEvent("Zahnarzt", at.plusHours(2), at.plusHours(3)))
        returns.value++
        assertEquals("Zahnarzt", vm.uiState.value.nextEvent?.title)
    }

    @Test
    fun `the evening line opens Klarheit, the light says its time once`() = runTest {
        val klarheit = webApp("Klarheit", "klarheit")
        val diary = webApp("Siebenschläfer", "siebenschlaefer")
        apps.apps.value += listOf(klarheit, diary)
        val settings = LauncherSettings(nightRestEnabled = true, bedtimeMinute = 23 * 60, wakeMinute = 7 * 60, mutedMoments = emptySet())

        val evening = viewModel(settings, LocalDateTime.of(2026, 12, 21, 19, 0))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { evening.uiState.collect {} }
        assertEquals(MomentLine(Moment.CloseDay, klarheit.key), evening.uiState.value.moment)
        evening.onMomentClick(klarheit.key)
        assertEquals(listOf(klarheit.key), opener.opened)
        assertEquals(listOf(OpenedFrom.Line), opener.sources)

        val late = viewModel(settings, LocalDateTime.of(2026, 12, 21, 22, 35))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { late.uiState.collect {} }
        assertEquals(MomentLine(Moment.LightsOut, diary.key, "23:00"), late.uiState.value.moment)
        assertNull(late.uiState.value.restLine)
    }

    @Test
    fun `side swipes launch the configured apps`() = runTest {
        val vm = viewModel(LauncherSettings(swipeLeft = calendar.key, swipeRight = tasks.key))

        vm.onSwipe(SwipeDirection.Right)
        vm.onSwipe(SwipeDirection.Left)

        assertEquals(listOf(calendar.key), opener.opened)
        assertEquals(listOf(tasks.key), opener.gated)
    }

    @Test
    fun `unconfigured side swipe does nothing`() = runTest {
        val vm = viewModel(LauncherSettings())

        vm.onSwipe(SwipeDirection.Right)

        assertEquals(emptyList<AppKey>(), opener.opened + opener.gated)
    }

    @Test
    fun `swipe down pulls the notification shade, swipe up asks for search`() = runTest {
        val vm = viewModel(LauncherSettings())

        assertNull(vm.onSwipe(SwipeDirection.Down))
        assertEquals(HomeNavigation.Search, vm.onSwipe(SwipeDirection.Up))

        assertEquals(1, system.expandCount)
        assertEquals(emptyList<AppKey>(), opener.opened + opener.gated)
    }

    @Test
    fun `a side swipe can lead to the notification hub`() = runTest {
        val vm = viewModel(LauncherSettings(swipeLeft = HubTarget.KEY))

        assertEquals(HomeNavigation.Hub, vm.onSwipe(SwipeDirection.Left))
        assertEquals(emptyList<AppKey>(), opener.opened + opener.gated)
    }

    @Test
    fun `double tap locks only through the accessibility service`() = runTest {
        val vm = viewModel(LauncherSettings())

        assertTrue(vm.onDoubleTap())
        assertEquals(1, system.lockCount)

        system.canLock = false
        assertFalse(vm.onDoubleTap())
    }

    @Test
    fun `tapping a favourite launches it`() = runTest {
        val vm = viewModel(LauncherSettings(favorites = listOf(maps.key)))

        vm.onAppClick(maps.key)

        assertEquals(listOf(maps.key), opener.opened)
    }

    @Test
    fun `distracting apps are hidden from favourites and tools`() = runTest {
        val vm = viewModel(
            LauncherSettings(
                favorites = listOf(tasks.key, maps.key),
                tools = mapOf(maps.key to listOf(tasks.key, calendar.key)),
                distractingPackages = setOf(tasks.key.packageName),
            ),
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        val favorites = vm.uiState.value.favorites
        assertEquals(listOf("Karten"), favorites.map { it.label })
        assertEquals(listOf("Kalender"), favorites.single().tools.map { it.label })
    }

    @Test
    fun `screen time shows today's total when enabled and permitted`() = runTest {
        usage.snapshot = UsageSnapshot(LocalDate.of(2026, 12, 21), mapOf("a" to 45 * 60_000L, "b" to 27 * 60_000L))
        val vm = viewModel(LauncherSettings())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        assertEquals("1 Std. 12 Min.", vm.uiState.value.screenTime)
    }

    @Test
    fun `screen time is hidden when switched off or without usage access`() = runTest {
        usage.snapshot = UsageSnapshot(LocalDate.of(2026, 12, 21), mapOf("a" to 60_000L))
        val off = viewModel(LauncherSettings(showScreenTime = false))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { off.uiState.collect {} }
        assertNull(off.uiState.value.screenTime)

        usage.permission = false
        val denied = viewModel(LauncherSettings())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { denied.uiState.collect {} }
        assertNull(denied.uiState.value.screenTime)
    }

    @Test
    fun `nachtruhe shows one quiet line before and during the night`() = runTest {
        val night = LauncherSettings(nightRestEnabled = true, bedtimeMinute = 23 * 60, wakeMinute = 7 * 60)
        val windDown = viewModel(night, at = LocalDateTime.of(2026, 12, 21, 22, 35))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { windDown.uiState.collect {} }
        assertEquals(RestLine(RestPhase.WindDown, minutes = 25), windDown.uiState.value.restLine)

        val day = viewModel(night, at = LocalDateTime.of(2026, 12, 21, 12, 0))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { day.uiState.collect {} }
        assertNull(day.uiState.value.restLine)
    }

    @Test
    fun `a running focus session replaces the nachtruhe line`() = runTest {
        val at = LocalDateTime.of(2026, 12, 21, 22, 35)
        focus.value = FocusSession(until = at.plusMinutes(25).toInstant(ZoneOffset.UTC).toEpochMilli())
        val night = LauncherSettings(nightRestEnabled = true)
        val vm = viewModel(night, at = at)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        assertEquals("23:00", vm.uiState.value.focusUntil)

        focus.value = FocusSession(until = at.minusMinutes(1).toInstant(ZoneOffset.UTC).toEpochMilli())
        assertNull(vm.uiState.value.focusUntil)
        assertEquals(RestPhase.WindDown, vm.uiState.value.restLine?.phase)
    }

    @Test
    fun `removing a favourite from its menu keeps the others in order`() = runTest {
        val settings = FakeSettingsRepository(LauncherSettings(favorites = listOf(calendar.key, maps.key, tasks.key)))
        val vm = HomeViewModel(
            focus = focus,
            zone = ZoneOffset.UTC,
            apps = apps,
            settings = settings,
            opener = opener,
            systemActions = system,
            usage = usage,
            calendar = appointments,
            ticks = flowOf(LocalDateTime.of(2026, 12, 21, 7, 42)),
            is24Hour = { true },
        )

        vm.onRemoveFavorite(maps.key)

        assertEquals(listOf(calendar.key, tasks.key), settings.settings.value.favorites)
    }


    @Test
    fun `focus is offered in the evening, at night and right after waking, never by day`() = runTest {
        val rest = LauncherSettings(nightRestEnabled = true, bedtimeMinute = 23 * 60, wakeMinute = 7 * 60)
        fun offerAt(hour: Int, minute: Int): FocusOffer? {
            val vm = viewModel(rest, at = LocalDateTime.of(2026, 12, 21, hour, minute))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
            return vm.uiState.value.focusOffer
        }

        assertEquals(FocusOffer(until = "07:30"), offerAt(22, 45))
        assertEquals(FocusOffer(until = "07:30"), offerAt(1, 0))
        assertEquals(FocusOffer(until = "07:30"), offerAt(7, 10))
        assertNull(offerAt(12, 0))
    }

    @Test
    fun `no offer while focus runs or without Nachtruhe`() = runTest {
        focus.value = FocusSession(until = LocalDateTime.of(2026, 12, 22, 7, 30).toInstant(ZoneOffset.UTC).toEpochMilli())
        val running = viewModel(
            LauncherSettings(nightRestEnabled = true, bedtimeMinute = 23 * 60, wakeMinute = 7 * 60),
            at = LocalDateTime.of(2026, 12, 21, 23, 15),
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { running.uiState.collect {} }
        assertNull(running.uiState.value.focusOffer)

        focus.value = FocusSession(until = 0L)
        val off = viewModel(LauncherSettings(), at = LocalDateTime.of(2026, 12, 21, 23, 15))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { off.uiState.collect {} }
        assertNull(off.uiState.value.focusOffer)
        assertFalse(off.uiState.value.showStatusBar)
    }

}
