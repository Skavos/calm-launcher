package io.github.skavos.calmlauncher.feature.settings

import io.github.skavos.calmlauncher.core.gesture.SwipeDirection
import io.github.skavos.calmlauncher.data.apps.AppEntry
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.focus.CurboxFocus
import io.github.skavos.calmlauncher.data.focus.CurboxGroup
import io.github.skavos.calmlauncher.data.focus.CurboxProblem
import io.github.skavos.calmlauncher.data.focus.CurboxStatus
import io.github.skavos.calmlauncher.data.focus.FocusRepository
import io.github.skavos.calmlauncher.data.moments.Moment
import io.github.skavos.calmlauncher.data.settings.Favorites
import io.github.skavos.calmlauncher.data.settings.LauncherSettings
import io.github.skavos.calmlauncher.testing.FakeAppsRepository
import io.github.skavos.calmlauncher.testing.FakeSettingsRepository
import io.github.skavos.calmlauncher.testing.MainDispatcherRule
import io.github.skavos.calmlauncher.testing.app
import io.github.skavos.calmlauncher.testing.webApp
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val calendar = app("Kalender")
    private val camera = app("Kamera")
    private val tasks = app("Tasks")
    private val apps = FakeAppsRepository(listOf(calendar, camera, tasks))

    @Test
    fun `toggling adds in tap order and removes again`() = runTest {
        val settings = FakeSettingsRepository()
        val vm = SettingsViewModel(apps, settings)

        vm.toggleFavorite(tasks.key)
        vm.toggleFavorite(calendar.key)
        assertEquals(listOf(tasks.key, calendar.key), settings.settings.value.favorites)

        vm.toggleFavorite(tasks.key)
        assertEquals(listOf(calendar.key), settings.settings.value.favorites)
    }

    @Test
    fun `moving changes only the moved favourite's position`() = runTest {
        val settings = FakeSettingsRepository(LauncherSettings(favorites = listOf(calendar.key, camera.key, tasks.key)))
        val vm = SettingsViewModel(apps, settings)

        vm.moveFavorite(tasks.key, -1)

        assertEquals(listOf(calendar.key, tasks.key, camera.key), settings.settings.value.favorites)
    }

    @Test
    fun `editing drops favourites of uninstalled apps`() = runTest {
        val gone = AppKey("gone/X#0")
        val settings = FakeSettingsRepository(LauncherSettings(favorites = listOf(gone, calendar.key)))
        val vm = SettingsViewModel(apps, settings)

        vm.toggleFavorite(camera.key)

        assertEquals(listOf(calendar.key, camera.key), settings.settings.value.favorites)
    }

    @Test
    fun `state marks favourites, labels swipe targets and caps additions`() = runTest {
        val many = (1..Favorites.MAX).map { app("App $it") }
        val allApps = FakeAppsRepository(many + tasks)
        val settings = FakeSettingsRepository(
            LauncherSettings(favorites = many.map { it.key }, swipeRight = tasks.key),
        )
        val vm = SettingsViewModel(allApps, settings)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        val state = vm.uiState.value
        assertEquals(Favorites.MAX, state.favorites.size)
        assertFalse(state.canAddFavorite)
        assertTrue(state.allApps.first { it.key == many.first().key }.isFavorite)
        assertEquals("Tasks", state.swipeRightLabel)
        assertEquals(tasks.key, state.swipeRight)
        assertEquals(null, state.swipeLeft)
        assertEquals(null, state.swipeLeftLabel)
    }

    @Test
    fun `lines for a web app that is not there are not offered, the day's end always is`() = runTest {
        val list = FakeAppsRepository(listOf(calendar))
        val vm = SettingsViewModel(list, FakeSettingsRepository())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        assertEquals(listOf(Moment.CloseDay), vm.uiState.value.moments.map { it.moment })

        list.apps.value += webApp("Siebenschläfer", "siebenschlaefer")
        assertEquals(Moment.entries.toList(), vm.uiState.value.moments.map { it.moment })
        assertEquals(listOf(Moment.CloseDay), vm.uiState.value.moments.filter { it.isShown }.map { it.moment })

        vm.setMomentShown(Moment.LightsOut, true)
        assertEquals(listOf(Moment.CloseDay, Moment.LightsOut), vm.uiState.value.moments.filter { it.isShown }.map { it.moment })
    }

    @Test
    fun `swipe targets can be set and cleared`() = runTest {
        val settings = FakeSettingsRepository()
        val vm = SettingsViewModel(apps, settings)

        vm.setSwipeTarget(SwipeDirection.Left, calendar.key)
        assertEquals(calendar.key, settings.settings.value.swipeLeft)

        vm.setSwipeTarget(SwipeDirection.Left, null)
        assertEquals(null, settings.settings.value.swipeLeft)
    }

    @Test
    fun `tools toggle per favourite, never include the favourite itself and respect the cap`() = runTest {
        val tools = (1..Favorites.MAX_TOOLS + 1).map { app("Tool $it") }
        val settings = FakeSettingsRepository()
        val vm = SettingsViewModel(FakeAppsRepository(listOf(calendar) + tools), settings)

        vm.toggleTool(calendar.key, calendar.key)
        tools.forEach { vm.toggleTool(calendar.key, it.key) }
        assertEquals(tools.take(Favorites.MAX_TOOLS).map { it.key }, settings.settings.value.tools[calendar.key])

        vm.toggleTool(calendar.key, tools.first().key)
        assertEquals(Favorites.MAX_TOOLS - 1, settings.settings.value.tools.getValue(calendar.key).size)
    }

    @Test
    fun `marking an app as distracting hides it from favourites and the app list`() = runTest {
        val settings = FakeSettingsRepository(LauncherSettings(favorites = listOf(camera.key, tasks.key)))
        val vm = SettingsViewModel(apps, settings)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        vm.toggleDistracting(camera.key.packageName)

        val state = vm.uiState.value
        assertEquals(setOf(camera.key.packageName), settings.settings.value.distractingPackages)
        assertEquals(listOf("Tasks"), state.favorites.map { it.label })
        assertEquals(listOf("Kalender", "Tasks"), state.allApps.map { it.label })
        assertEquals(1, state.distractingCount)
        assertTrue(state.packages.single { it.label == "Kamera" }.isChecked)

        vm.toggleDistracting(camera.key.packageName)
        assertEquals(emptySet<String>(), settings.settings.value.distractingPackages)
        // The stored favourite comes back unchanged.
        assertEquals(listOf("Kamera", "Tasks"), vm.uiState.value.favorites.map { it.label })
    }

    @Test
    fun `screen time can be switched off`() = runTest {
        val settings = FakeSettingsRepository()
        val vm = SettingsViewModel(apps, settings)

        vm.setShowScreenTime(false)

        assertFalse(settings.settings.value.showScreenTime)
    }

    @Test
    fun `collected apps are toggled, distracting apps are always collected`() = runTest {
        val settings = FakeSettingsRepository(LauncherSettings(distractingPackages = setOf(camera.key.packageName)))
        val vm = SettingsViewModel(apps, settings)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        vm.toggleCollected(tasks.key.packageName)
        vm.toggleCollected(camera.key.packageName) // no effect: distracting

        assertEquals(setOf(tasks.key.packageName), settings.settings.value.collectedPackages)
        val rows = vm.uiState.value.packages.associateBy { it.label }
        assertTrue(rows.getValue("Kamera").isCollected)
        assertTrue(rows.getValue("Tasks").isCollected)
        assertFalse(rows.getValue("Kalender").isCollected)
        assertEquals(1, vm.uiState.value.collectedCount)
    }

    @Test
    fun `export and import restore all settings`() = runTest {
        val original = LauncherSettings(favorites = listOf(tasks.key), distractingPackages = setOf("com.video"))
        val json = SettingsViewModel(apps, FakeSettingsRepository(original)).exportJson()

        val target = FakeSettingsRepository()
        assertTrue(SettingsViewModel(apps, target).importJson(json))
        assertEquals(original, target.settings.value)
    }

    @Test
    fun `importing an invalid file changes nothing`() = runTest {
        val settings = FakeSettingsRepository(LauncherSettings(favorites = listOf(tasks.key)))
        val vm = SettingsViewModel(apps, settings)

        assertFalse(vm.importJson("{}"))
        assertEquals(listOf(tasks.key), settings.settings.value.favorites)
    }

    @Test
    fun `web apps are no package rows and categories become suggestions`() = runTest {
        val firefox = app("Firefox")
        val klarheit = AppEntry(AppKey.ofShortcut(firefox.key.packageName, "klarheit", 0), "Klarheit")
        val game = app("Spiel").copy(isOftenDistracting = true)
        val vm = SettingsViewModel(FakeAppsRepository(listOf(firefox, klarheit, game)), FakeSettingsRepository())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        val packages = vm.uiState.value.packages
        assertEquals(listOf("Firefox", "Spiel"), packages.map { it.label })
        assertEquals(listOf("Spiel"), packages.filter { it.isSuggested }.map { it.label })
        // The web app itself is still a normal entry for favourites and swipes.
        assertTrue(vm.uiState.value.allApps.any { it.key == klarheit.key })
    }

    @Test
    fun `a distracting browser keeps its web apps, and distracting apps show as hidden`() = runTest {
        val firefox = app("Firefox")
        val kilo = AppEntry(AppKey.ofShortcut(firefox.key.packageName, "kilo", 0), "Kilo")
        val settings = FakeSettingsRepository(
            LauncherSettings(favorites = listOf(kilo.key), distractingPackages = setOf(firefox.key.packageName)),
        )
        val vm = SettingsViewModel(FakeAppsRepository(listOf(firefox, kilo)), settings)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        val state = vm.uiState.value
        assertEquals(listOf("Kilo"), state.favorites.map { it.label })
        assertEquals(listOf("Kilo"), state.allApps.map { it.label })
        val browserRow = state.hideableApps.single { it.label == "Firefox" }
        assertTrue(browserRow.isHidden && browserRow.isDistracting)
        assertFalse(state.hideableApps.single { it.label == "Kilo" }.isDistracting)
    }

    @Test
    fun `hiding toggles per app and is counted`() = runTest {
        val settings = FakeSettingsRepository()
        val vm = SettingsViewModel(apps, settings)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        vm.toggleHidden(camera.key)
        assertEquals(setOf(camera.key), settings.settings.value.hiddenApps)
        assertEquals(1, vm.uiState.value.hiddenCount)
        assertTrue(vm.uiState.value.allApps.single { it.key == camera.key }.isHidden)

        vm.toggleHidden(camera.key)
        assertTrue(settings.settings.value.hiddenApps.isEmpty())
    }

    @Test
    fun `nachtruhe times and allowed apps are stored and shown`() = runTest {
        val settings = FakeSettingsRepository()
        val vm = SettingsViewModel(apps, settings)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        vm.setNightRestEnabled(true)
        vm.setBedtime(22 * 60 + 30)
        vm.setWakeTime(6 * 60 + 45)
        vm.toggleAlwaysAllowed(calendar.key.packageName)

        val state = vm.uiState.value
        assertTrue(state.nightRestEnabled)
        assertEquals("22:30", state.bedtimeLabel)
        assertEquals("06:45", state.wakeLabel)
        assertTrue(state.packages.single { it.label == "Kalender" }.isAlwaysAllowed)

        vm.toggleAlwaysAllowed(calendar.key.packageName)
        assertTrue(settings.settings.value.alwaysAllowedPackages.isEmpty())
    }

    @Test
    fun `focus page shows length, curbox groups and a running session`() = runTest {
        val settings = FakeSettingsRepository(LauncherSettings(focusMinutes = 25))
        var now = LocalDateTime.of(2026, 12, 21, 14, 0)
        val curbox = object : CurboxFocus {
            override suspend fun status() = CurboxStatus.Ready(listOf(CurboxGroup("g", "Lernen", canEndEarly = true)))
            override suspend fun start(groupId: String, endsAtMillis: Long) = CurboxProblem.NotStarted
            override suspend fun stop() = true
            override suspend fun activeUntil(): Long? = null
        }
        val focus = FocusRepository(
            settings = settings,
            curbox = curbox,
            scope = backgroundScope,
            now = { now.toInstant(ZoneOffset.UTC).toEpochMilli() },
        )
        val vm = SettingsViewModel(
            apps = apps,
            settings = settings,
            focus = focus,
            launchFocus = { focus.start(now.hour * 60 + now.minute) },
            endFocus = focus::stop,
            clock = { now },
            zone = ZoneOffset.UTC,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        vm.refreshCurbox()
        vm.selectCurboxGroup(CurboxGroup("g", "Lernen", canEndEarly = true))
        runCurrent()
        var ui = vm.uiState.value.focus
        assertEquals(25, ui.minutes)
        assertEquals(CurboxState.Ready, ui.curbox)
        assertEquals(listOf("Lernen"), ui.curboxGroups.map { it.name })
        assertEquals("Lernen", ui.curboxGroupName)
        assertEquals(null, ui.runningUntil)

        vm.startFocus()
        runCurrent()
        ui = vm.uiState.value.focus
        assertEquals("14:25", ui.runningUntil)
        assertEquals(CurboxProblem.NotStarted, ui.curboxProblem)
        assertEquals(false, ui.withCurbox)

        vm.stopFocus()
        runCurrent()
        assertEquals(null, vm.uiState.value.focus.runningUntil)
    }

    @Test
    fun `favourites marked distracting since do not block the six places`() = runTest {
        val hidden = (1..3).map { app("Ablenkend $it") }
        val visible = (1..3).map { app("Ruhig $it") }
        val repo = FakeAppsRepository(hidden + visible + camera)
        val settings = FakeSettingsRepository(
            LauncherSettings(
                favorites = (hidden + visible).map { it.key },
                distractingPackages = hidden.map { it.key.packageName }.toSet(),
            ),
        )
        val vm = SettingsViewModel(repo, settings)

        vm.toggleFavorite(camera.key)

        assertEquals((visible + camera).map { it.key }, settings.settings.value.favorites)
    }


    @Test
    fun `a tile already in the panel is no longer offered`() = runTest {
        val settings = FakeSettingsRepository(LauncherSettings(addedTiles = setOf(LauncherSettings.TILE_FOCUS)))
        val vm = SettingsViewModel(apps, settings)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        runCurrent()

        assertTrue(vm.uiState.value.focus.tileAdded)
        assertFalse(vm.uiState.value.hubTileAdded)

        settings.setTileAdded(LauncherSettings.TILE_HUB, added = true)
        settings.setTileAdded(LauncherSettings.TILE_FOCUS, added = false)
        runCurrent()

        assertFalse(vm.uiState.value.focus.tileAdded)
        assertTrue(vm.uiState.value.hubTileAdded)
    }

}
