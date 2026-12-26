package io.github.skavos.calmlauncher.data.journal

import io.github.skavos.calmlauncher.data.gate.OpenedFrom
import io.github.skavos.calmlauncher.data.moments.Moment
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** What the person did when the breathing pause came up. */
enum class PauseOutcome { Back, OpenedAnyway }

/**
 * "Nutzung merken": which app was opened when and from where, which lines were seen and tapped.
 * It exists to find out later what in Calm is worth its place. A plain file in Calm's own
 * folder: never sent anywhere (Calm has no internet), never counted or shown on the phone,
 * deleted after [KEEP_DAYS] days, saved elsewhere only by hand. Typed text and the content of
 * notifications or appointments never get in here.
 */
class Journal(
    private val file: File,
    private val scope: CoroutineScope,
    private val isOn: suspend () -> Boolean,
    private val now: () -> LocalDateTime = LocalDateTime::now,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    private val lock = Mutex()
    private var prunedOn: LocalDate? = null

    fun opened(app: String, from: OpenedFrom, paused: Boolean) =
        note(if (paused) "Atempause" else "geöffnet", from.word(), app)

    fun pauseEnded(app: String, outcome: PauseOutcome) = note(
        what = "Atempause",
        detail = when (outcome) {
            PauseOutcome.Back -> "zurück"
            PauseOutcome.OpenedAnyway -> "trotzdem geöffnet"
        },
        app = app,
    )

    /** The line became visible on the home screen. */
    fun lineSeen(moment: Moment) = note("gesehen", "Zeile", moment.name)

    /** A part of Calm itself: "Suche", "Leiste", "Sperren", "Gesammelt", "Einstellungen", "Fokus". */
    fun used(part: String) = note("benutzt", part, "Calm")

    private fun note(what: String, detail: String, app: String) {
        val at = now()
        scope.launch(io) {
            if (!isOn()) return@launch
            lock.withLock {
                tryIo {
                    prune(at.toLocalDate())
                    if (!file.exists()) file.writeText(HEADER + "\n")
                    file.appendText(listOf(TIME.format(at), what, detail, app).joinToString(";") { it.clean() } + "\n")
                }
            }
        }
    }

    /** The whole file for saving; the header alone if nothing has been written yet. */
    suspend fun read(): String = withContext(io) {
        lock.withLock {
            tryIo { prune(now().toLocalDate()) }
            if (file.exists()) file.readText() else HEADER + "\n"
        }
    }

    /** Also called when Calm starts, so that old lines go even while the journal is switched off. */
    suspend fun tidy() = withContext(io) { lock.withLock { tryIo { prune(now().toLocalDate()) } } }

    /** At most once a day; a line starts with its date, so plain text comparison is enough. */
    private fun prune(today: LocalDate) {
        if (prunedOn == today) return
        prunedOn = today
        if (!file.exists()) return
        val oldest = today.minusDays(KEEP_DAYS).toString()
        val lines = file.readLines()
        val kept = lines.filter { it == HEADER || it >= oldest }
        if (kept.size == lines.size) return
        // Written next to it and then swapped: a crash in between must not cost the whole file.
        val fresh = File(file.path + ".neu")
        fresh.writeText(kept.joinToString("\n", postfix = "\n"))
        if (!fresh.renameTo(file)) fresh.delete()
    }

    /** A full disk must never keep an app from opening. */
    private inline fun tryIo(block: () -> Unit) {
        try {
            block()
        } catch (e: IOException) {
            // The journal is worth less than anything it watches: leave the gap.
        }
    }

    private fun String.clean() = replace(';', ',').replace('\n', ' ').replace('\r', ' ').trim()

    private fun OpenedFrom.word() = when (this) {
        OpenedFrom.Favorite -> "Favorit"
        OpenedFrom.Related -> "Passende App"
        OpenedFrom.Search -> "Suche"
        OpenedFrom.Swipe -> "Wischen"
        OpenedFrom.Line -> "Zeile"
        OpenedFrom.Collected -> "Gesammelt"
        OpenedFrom.Outside -> "von außen"
    }

    companion object {
        const val KEEP_DAYS = 56L
        const val HEADER = "Zeit;Was;Woher;App"
        private val TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    }
}
