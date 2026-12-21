package io.github.skavos.calmlauncher.feature.home

import io.github.skavos.calmlauncher.core.designsystem.Palette
import io.github.skavos.calmlauncher.core.gesture.SwipeDirection
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.settings.LauncherSettings
import io.github.skavos.calmlauncher.testing.FakeAppsRepository
import io.github.skavos.calmlauncher.testing.FakeSettingsRepository
import io.github.skavos.calmlauncher.testing.FakeSystemActions
import io.github.skavos.calmlauncher.testing.MainDispatcherRule
import io.github.skavos.calmlauncher.testing.app
import java.time.LocalDateTime
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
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

    private fun viewModel(settings: LauncherSettings, at: LocalDateTime = LocalDateTime.of(2026, 12, 21, 7, 42)) =
        HomeViewModel(
            apps = apps,
            settings = FakeSettingsRepository(settings),
            systemActions = system,
            ticks = flowOf(at),
            is24Hour = { true },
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
    fun `background follows the time of day`() = runTest {
        val vm = viewModel(LauncherSettings(), at = LocalDateTime.of(2026, 12, 21, 23, 0))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        assertEquals(Palette.BACKGROUND_NIGHT, vm.uiState.value.backgroundArgb)
    }

    @Test
    fun `side swipes launch the configured apps`() = runTest {
        val vm = viewModel(LauncherSettings(swipeLeft = calendar.key, swipeRight = tasks.key))

        vm.onSwipe(SwipeDirection.Right)
        vm.onSwipe(SwipeDirection.Left)

        assertEquals(listOf(tasks.key, calendar.key), apps.launched)
    }

    @Test
    fun `unconfigured side swipe does nothing`() = runTest {
        val vm = viewModel(LauncherSettings())

        vm.onSwipe(SwipeDirection.Right)

        assertEquals(emptyList<AppKey>(), apps.launched)
    }

    @Test
    fun `swipe down pulls the notification shade, swipe up does nothing yet`() = runTest {
        val vm = viewModel(LauncherSettings())

        vm.onSwipe(SwipeDirection.Down)
        vm.onSwipe(SwipeDirection.Up)

        assertEquals(1, system.expandCount)
        assertEquals(emptyList<AppKey>(), apps.launched)
    }

    @Test
    fun `tapping a favourite launches it`() = runTest {
        val vm = viewModel(LauncherSettings(favorites = listOf(maps.key)))

        vm.onFavoriteClick(maps.key)

        assertEquals(listOf(maps.key), apps.launched)
    }
}
