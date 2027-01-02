package io.github.skavos.calmlauncher.data.focus

import androidx.compose.runtime.Immutable
import io.github.skavos.calmlauncher.data.settings.LauncherSettings
import io.github.skavos.calmlauncher.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The running focus session, as far as Calm knows it. Calm's own part always holds until [until].
 * Of Curbox it only claims what Curbox itself has reported.
 */
@Immutable
data class FocusSession(
    /** End in epoch millis; in the past or 0 means no focus. */
    val until: Long = 0L,
    /** Curbox reported a running session itself: websites and Shorts are closed too. */
    val withCurbox: Boolean = false,
    /** Curbox was meant to block along and does not, or no longer says so. */
    val curboxProblem: CurboxProblem? = null,
)

/**
 * Focus sessions ("Fokus"): during one, distracting apps open neither from Calm nor after the
 * pause. With a Curbox group chosen, Curbox runs the session (and also blocks websites and
 * Shorts); Calm mirrors its end time. Without Curbox, or when Curbox does not take it, Calm keeps
 * its own end time in DataStore and says that Curbox is missing.
 */
class FocusRepository(
    private val settings: SettingsRepository,
    private val curbox: CurboxFocus,
    scope: CoroutineScope,
    private val now: () -> Long,
    /** Called when a session begins, e.g. to drop a running "Trotzdem öffnen" grace period. */
    private val onStarted: () -> Unit = {},
    /** The settings with the sleep times of the coming night (free days have their own). */
    private val tonight: (LauncherSettings) -> LauncherSettings = { it },
) {
    /** What Curbox last said. */
    private data class FromCurbox(val until: Long = 0L, val problem: CurboxProblem? = null)

    private val lock = Mutex()
    private val fromCurbox = MutableStateFlow(FromCurbox())
    private val _curboxStatus = MutableStateFlow<CurboxStatus?>(null)

    /** Null until asked once (the settings page asks when it opens). */
    val curboxStatus: StateFlow<CurboxStatus?> = _curboxStatus.asStateFlow()

    /** The running session, or one in the past. */
    val session: StateFlow<FocusSession> =
        combine(settings.settings.map { it.focusUntil }, fromCurbox) { own, curbox ->
            FocusSession(
                until = maxOf(own, curbox.until),
                withCurbox = curbox.until > 0L && curbox.problem == null,
                curboxProblem = curbox.problem,
            )
        }.stateIn(scope, SharingStarted.Eagerly, FocusSession())

    fun isActive(): Boolean = session.value.until > now()

    /**
     * Starts a session and returns its end. A running session is kept as it is: a second tap
     * never shortens or prolongs it.
     */
    suspend fun start(minuteOfDay: Int): Long = lock.withLock {
        val current = settings.settings.first()
        val running = maxOf(current.focusUntil, fromCurbox.value.until)
        val time = now()
        if (running > time) return running
        val startOfMinute = time - time % MINUTE
        val end = startOfMinute + FocusPlan.minutesFrom(minuteOfDay, tonight(current)) * MINUTE
        val group = current.curboxGroupId
        fromCurbox.value = if (group == null) FromCurbox() else startCurbox(group, end)
        if (fromCurbox.value.until == 0L) settings.setFocusUntil(end)
        onStarted()
        maxOf(end, fromCurbox.value.until)
    }

    /** "Noch einmal versuchen" while Calm's own session runs: same end, Curbox joins in. */
    suspend fun retryCurbox(): Unit = lock.withLock {
        val current = settings.settings.first()
        val group = current.curboxGroupId ?: return
        val end = maxOf(current.focusUntil, fromCurbox.value.until)
        if (end <= now()) return
        val answer = startCurbox(group, end)
        // Calm's own end stays until Curbox has really taken over.
        if (answer.until == 0L) settings.setFocusUntil(end)
        fromCurbox.value = answer
        if (answer.until > 0L) settings.setFocusUntil(0L)
    }

    /** Curbox's "OK" only means it took the command: believe the session once Curbox shows it. */
    private suspend fun startCurbox(group: String, end: Long): FromCurbox {
        curbox.start(group, end)?.let { return FromCurbox(problem = it) }
        repeat(CONFIRM_TRIES) { attempt ->
            if (attempt > 0) delay(CONFIRM_MILLIS)
            val until = curbox.activeUntil()
            if (until != null && until > now()) return FromCurbox(until = until)
        }
        return FromCurbox(problem = CurboxProblem.NotStarted)
    }

    /** Ends the session early; false if Curbox keeps it (group set to "no early exit"). */
    suspend fun stop(): Boolean = lock.withLock {
        val curboxPart = fromCurbox.value
        // Without an answer from Curbox only Calm's own part can be ended, and it should be.
        if (curboxPart.until > now() && curboxPart.problem == null && !curbox.stop()) return false
        fromCurbox.value = FromCurbox()
        settings.setFocusUntil(0L)
        true
    }

    /** Reads Curbox's session (also one started in Curbox itself). Cheap; no polling loop. */
    suspend fun refresh(): Unit = lock.withLock {
        val before = fromCurbox.value
        val until = curbox.activeUntil()
        if (until == null) {
            // Gone or no longer allowed: the known end still holds in Calm, but it is no claim
            // about Curbox any more.
            if (before.until > now() && before.problem == null) fromCurbox.value = before.copy(problem = whyNoAnswer())
            return
        }
        if (until > now()) {
            fromCurbox.value = FromCurbox(until = until)
            if (before.until <= now()) onStarted()
        } else if (before.until > 0L) {
            fromCurbox.value = FromCurbox()
        }
    }

    private suspend fun whyNoAnswer(): CurboxProblem = when (curbox.status()) {
        CurboxStatus.NotInstalled -> CurboxProblem.NotInstalled
        CurboxStatus.NotAllowed -> CurboxProblem.NotAllowed
        is CurboxStatus.Ready -> CurboxProblem.NoAnswer
    }

    /** Asks Curbox whether it is installed and allowed, and for its focus groups. */
    suspend fun refreshCurboxStatus(): CurboxStatus = curbox.status().also { _curboxStatus.value = it }

    private companion object {
        const val MINUTE = 60_000L
        const val CONFIRM_TRIES = 3
        const val CONFIRM_MILLIS = 350L
    }
}
