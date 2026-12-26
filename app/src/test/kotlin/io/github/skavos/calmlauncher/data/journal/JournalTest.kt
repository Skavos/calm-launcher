package io.github.skavos.calmlauncher.data.journal

import io.github.skavos.calmlauncher.data.gate.OpenedFrom
import io.github.skavos.calmlauncher.data.moments.Moment
import java.io.File
import java.time.LocalDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class JournalTest {

    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var file: File
    private var isOn = true
    private var now = LocalDateTime.of(2026, 12, 21, 7, 42, 5)

    @Before
    fun setUp() {
        file = File(folder.root, "nutzung.csv")
    }

    private fun journal() = Journal(file, CoroutineScope(Dispatchers.Unconfined), { isOn }, { now }, Dispatchers.Unconfined)

    private fun read() = runBlocking { journal().read() }.trimEnd().lines()

    @Test
    fun `one line per event, readable in a spreadsheet`() {
        val journal = journal()
        journal.opened("Kamera", OpenedFrom.Favorite, paused = false)
        journal.opened("Video", OpenedFrom.Search, paused = true)
        journal.pauseEnded("Video", PauseOutcome.Back)
        journal.lineSeen(Moment.CloseDay)
        journal.used("Suche")

        assertEquals(
            listOf(
                "Zeit;Was;Woher;App",
                "2026-12-21 07:42:05;geöffnet;Favorit;Kamera",
                "2026-12-21 07:42:05;Atempause;Suche;Video",
                "2026-12-21 07:42:05;Atempause;zurück;Video",
                "2026-12-21 07:42:05;gesehen;Zeile;CloseDay",
                "2026-12-21 07:42:05;benutzt;Suche;Calm",
            ),
            read(),
        )
    }

    @Test
    fun `a name cannot break the columns`() {
        journal().opened("A;B\nC", OpenedFrom.Related, paused = false)
        assertEquals("2026-12-21 07:42:05;geöffnet;Passende App;A,B C", read().last())
    }

    @Test
    fun `switched off nothing is written, not even a file`() {
        isOn = false
        journal().used("Suche")
        assertFalse(file.exists())
        assertEquals(listOf(Journal.HEADER), read())
    }

    @Test
    fun `after eight weeks a line is gone, also with the journal switched off`() {
        journal().used("Suche")
        now = now.plusDays(Journal.KEEP_DAYS)
        journal().used("Leiste")
        assertEquals(3, read().size)

        now = now.plusDays(1)
        isOn = false
        runBlocking { journal().tidy() }
        val lines = file.readLines()
        assertEquals(2, lines.size)
        assertTrue(lines.last().endsWith("Leiste;Calm"))
        assertEquals(listOf("nutzung.csv"), folder.root.list()!!.toList())
    }
}
