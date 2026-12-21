package io.github.skavos.calmlauncher.data.apps

import io.github.skavos.calmlauncher.testing.FakeAppsRepository
import io.github.skavos.calmlauncher.testing.app
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RenamedAppsRepositoryTest {

    private val kilo = app("kilo")
    private val mail = app("Mail")
    private val notes = app("Notizen")

    @Test
    fun `custom names replace the app's own and the list stays alphabetical`() = runTest {
        val labels = MutableStateFlow(mapOf(kilo.key to "Kilo", mail.key to "Post"))
        val repo = RenamedAppsRepository(FakeAppsRepository(listOf(kilo, mail, notes)), labels)

        assertEquals(listOf("Kilo", "Notizen", "Post"), repo.apps.first().map { it.label })

        labels.value = emptyMap()
        assertEquals(listOf("kilo", "Mail", "Notizen"), repo.apps.first().map { it.label })
    }

    @Test
    fun `names for apps that are gone are ignored`() {
        val renamed = RenamedAppsRepository.rename(listOf(mail), mapOf(kilo.key to "Kilo"))
        assertEquals(listOf(mail), renamed)
    }
}
