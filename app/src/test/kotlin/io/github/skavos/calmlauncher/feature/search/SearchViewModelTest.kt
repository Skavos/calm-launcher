package io.github.skavos.calmlauncher.feature.search

import io.github.skavos.calmlauncher.data.apps.AppEntry
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.settings.Favorites
import io.github.skavos.calmlauncher.data.settings.LauncherSettings
import io.github.skavos.calmlauncher.testing.FakeAppOpener
import io.github.skavos.calmlauncher.testing.FakeAppsRepository
import io.github.skavos.calmlauncher.testing.FakeSettingsRepository
import io.github.skavos.calmlauncher.testing.MainDispatcherRule
import io.github.skavos.calmlauncher.testing.app
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SearchViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val maps = app("Maps")
    private val video = app("Video")
    private val apps = FakeAppsRepository(listOf(maps, video))

    @Test
    fun `long-press adds and removes favourites at the end`() = runTest {
        val settings = FakeSettingsRepository(LauncherSettings(favorites = listOf(video.key)))
        val vm = SearchViewModel(apps, settings, FakeAppOpener())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        vm.toggleFavorite(maps.key)
        assertEquals(listOf(video.key, maps.key), settings.settings.value.favorites)
        assertTrue(vm.uiState.value.allApps.single { it.label == "Maps" }.isFavorite)

        vm.toggleFavorite(maps.key)
        assertEquals(listOf(video.key), settings.settings.value.favorites)
    }

    @Test
    fun `marking as distracting hides the app from the list`() = runTest {
        val settings = FakeSettingsRepository()
        val vm = SearchViewModel(apps, settings, FakeAppOpener())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        vm.markDistracting(video.key)

        assertEquals(setOf(video.key.packageName), settings.settings.value.distractingPackages)
        assertEquals(listOf("Maps"), vm.uiState.value.allApps.map { it.label })

        vm.unmarkDistracting(video.key)

        assertEquals(emptySet<String>(), settings.settings.value.distractingPackages)
        assertEquals(2, vm.uiState.value.allApps.size)
    }

    @Test
    fun `go opens the best match for exactly the typed text`() = runTest {
        val opener = FakeAppOpener()
        val vm = SearchViewModel(apps, FakeSettingsRepository(), opener)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        vm.onQueryChange("v")
        vm.onQueryChange("vi")

        assertEquals("vi", vm.query.value)
        assertEquals("vi", vm.currentState().query)
        assertTrue(vm.launchBestMatch())
        assertEquals(listOf(video.key), opener.opened)
    }

    @Test
    fun `full favourites are reported to the menu`() = runTest {
        val many = (1..Favorites.MAX).map { app("App $it") }
        val vm = SearchViewModel(
            FakeAppsRepository(many),
            FakeSettingsRepository(LauncherSettings(favorites = many.map { it.key })),
            FakeAppOpener(),
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        assertFalse(vm.uiState.value.canAddFavorite)
    }

    @Test
    fun `app info goes to the system page`() = runTest {
        val vm = SearchViewModel(apps, FakeSettingsRepository(), FakeAppOpener())

        assertTrue(vm.showDetails(maps.key))
        assertEquals(listOf(maps.key), apps.detailsShown)
    }

    @Test
    fun `hiding from the list menu and removing a web app`() = runTest {
        val web = AppEntry(AppKey.ofShortcut("org.mozilla.firefox", "kilo", 0), "Kilo")
        val repo = FakeAppsRepository(listOf(web, maps, video)) // already sorted, like the real list
        val settings = FakeSettingsRepository()
        val vm = SearchViewModel(repo, settings, FakeAppOpener())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        vm.toggleHidden(maps.key)
        assertEquals(listOf("Kilo", "Video"), vm.uiState.value.allApps.map { it.label })
        assertTrue(vm.uiState.value.allApps.single { it.label == "Kilo" }.isShortcut)

        assertTrue(vm.removeShortcut(web.key))
        assertFalse(vm.removeShortcut(video.key))
        assertEquals(listOf("Video"), vm.uiState.value.allApps.map { it.label })
    }

    @Test
    fun `a hidden distracting favourite does not take a place`() = runTest {
        val others = (1 until Favorites.MAX).map { app("App $it") }
        val repo = FakeAppsRepository(others + maps + video)
        val settings = FakeSettingsRepository(
            LauncherSettings(
                favorites = (others + video).map { it.key },
                distractingPackages = setOf(video.key.packageName),
            ),
        )
        val vm = SearchViewModel(repo, settings, FakeAppOpener())

        vm.toggleFavorite(maps.key)

        assertEquals((others + maps).map { it.key }, settings.settings.value.favorites)
    }


    @Test
    fun `rename stores a name of one's own and resetting brings the original back`() = runTest {
        val settings = FakeSettingsRepository(LauncherSettings())
        val vm = SearchViewModel(apps, settings, FakeAppOpener())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        vm.rename(maps.key, "  Karten ")
        assertEquals(mapOf(maps.key to "Karten"), settings.settings.value.customLabels)
        assertTrue(vm.uiState.value.allApps.single { it.key == maps.key }.isRenamed)

        vm.rename(maps.key, null)
        assertEquals(emptyMap<AppKey, String>(), settings.settings.value.customLabels)
        assertFalse(vm.uiState.value.allApps.single { it.key == maps.key }.isRenamed)
    }
}

