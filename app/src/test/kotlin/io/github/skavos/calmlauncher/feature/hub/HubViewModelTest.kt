package io.github.skavos.calmlauncher.feature.hub

import io.github.skavos.calmlauncher.data.notifications.HubNotification
import io.github.skavos.calmlauncher.data.notifications.NotificationHub
import io.github.skavos.calmlauncher.testing.FakeAppOpener
import io.github.skavos.calmlauncher.testing.FakeAppsRepository
import io.github.skavos.calmlauncher.testing.MainDispatcherRule
import io.github.skavos.calmlauncher.testing.app
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HubViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val video = app("Video")
    private val mail = app("Mail")
    private val apps = FakeAppsRepository(listOf(mail, video))
    private val hub = NotificationHub()
    private val opener = FakeAppOpener(distracting = setOf(video.key.packageName))
    private val now = LocalDateTime.of(2026, 12, 21, 10, 0)
    private val zone: ZoneId = ZoneOffset.UTC

    private fun millis(at: LocalDateTime) = at.toInstant(ZoneOffset.UTC).toEpochMilli()

    private fun viewModel() = HubViewModel(
        hub = hub,
        apps = apps,
        opener = opener,
        isDistracting = { it == video.key.packageName },
        ticks = flowOf(now),
        zone = { zone },
    )

    @Test
    fun `groups by app with labels and calm timestamps`() = runTest {
        hub.add(HubNotification("v1", video.key.packageName, "Neu", "", millis(now.minusDays(1))))
        hub.add(HubNotification("m1", mail.key.packageName, "Rechnung", "", millis(now.minusMinutes(30))))
        hub.add(HubNotification("m0", mail.key.packageName, "Alt", "", millis(now.minusDays(3))))
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        val groups = vm.uiState.value.groups
        assertEquals(listOf("Mail", "Video"), groups.map { it.appLabel })
        assertEquals(listOf("09:30", "18. Dez., 10:00"), groups[0].items.map { it.time })
        assertEquals("gestern, 10:00", groups[1].items.single().time)
    }

    @Test
    fun `opening a normal app uses its own tap action`() = runTest {
        var tapped = false
        hub.add(HubNotification("m1", mail.key.packageName, "Rechnung", "", 0)) { tapped = true; true }

        assertTrue(viewModel().open("m1", mail.key.packageName))
        assertTrue(tapped)
        assertTrue(hub.notifications.value.isEmpty())
        assertTrue(opener.opened.isEmpty())
    }

    @Test
    fun `opening a distracting app always goes through the gate`() = runTest {
        var tapped = false
        hub.add(HubNotification("v1", video.key.packageName, "Neu", "", 0)) { tapped = true; true }

        assertTrue(viewModel().open("v1", video.key.packageName))
        assertFalse(tapped)
        assertEquals(listOf(video.key), opener.gated)
    }

    @Test
    fun `without a tap action the app itself opens`() = runTest {
        hub.add(HubNotification("m1", mail.key.packageName, "Rechnung", "", 0))

        assertTrue(viewModel().open("m1", mail.key.packageName))
        assertEquals(listOf(mail.key), opener.opened)
    }

    @Test
    fun `a delete can be taken back once`() = runTest {
        hub.add(HubNotification("m1", mail.key.packageName, "Rechnung", "", 0))
        hub.add(HubNotification("v1", video.key.packageName, "Neu", "", 1))
        val vm = viewModel()

        vm.clearApp(mail.key.packageName)
        assertEquals(listOf("v1"), hub.notifications.value.map { it.key })
        assertTrue(vm.undoClear())
        assertEquals(listOf("v1", "m1"), hub.notifications.value.map { it.key })
        assertFalse(vm.undoClear())
    }
}
