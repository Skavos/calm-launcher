package io.github.skavos.calmlauncher.data.focus

import io.github.skavos.calmlauncher.data.settings.LauncherSettings
import io.github.skavos.calmlauncher.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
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
 * Focus sessions ("Fokus"): during one, distracting apps open neither from Calm nor after the
 * pause. With a Curbox group chosen, Curbox runs the session (and also blocks websites and
 * Shorts); Calm mirrors its end time. Without Curbox, Calm keeps its own end time in DataStore.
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
    private val lock = Mutex()
    private val curboxUntil = MutableStateFlow(0L)
    private val _curboxStatus = MutableStateFlow<CurboxStatus?>(null)

    /** Null until asked once (the settings page asks when it opens). */
    val curboxStatus: StateFlow<CurboxStatus?> = _curboxStatus.asStateFlow()

    /** End of the running session in epoch millis; anything in the past means no focus. */
    val focusUntil: StateFlow<Long> =
        combine(settings.settings.map { it.focusUntil }, curboxUntil) { own, fromCurbox -> maxOf(own, fromCurbox) }
            .stateIn(scope, SharingStarted.Eagerly, 0L)

    fun isActive(): Boolean = focusUntil.value > now()

    /**
     * Starts a session and returns its end. A running session is kept as it is: a second tap
     * never shortens or prolongs it.
     */
    suspend fun start(minuteOfDay: Int): Long = lock.withLock {
        val current = settings.settings.first()
        val running = maxOf(current.focusUntil, curboxUntil.value)
        val time = now()
        if (running > time) return running
        val startOfMinute = time - time % MINUTE
        val end = startOfMinute + FocusPlan.minutesFrom(minuteOfDay, tonight(current)) * MINUTE
        val group = current.curboxGroupId
        if (group != null && curbox.start(group, end)) {
            curboxUntil.value = end
        } else {
            settings.setFocusUntil(end)
        }
        onStarted()
        end
    }

    /** Ends the session early; false if Curbox keeps it (group set to "no early exit"). */
    suspend fun stop(): Boolean = lock.withLock {
        if (curboxUntil.value > now()) {
            if (!curbox.stop()) return false
            curboxUntil.value = 0L
        }
        settings.setFocusUntil(0L)
        true
    }

    /** Reads Curbox's session (also one started in Curbox itself). Cheap; no polling loop. */
    suspend fun refresh() {
        val until = curbox.activeUntil() ?: return
        val wasActive = curboxUntil.value > now()
        curboxUntil.value = until
        if (!wasActive && until > now()) onStarted()
    }

    /** Asks Curbox whether it is installed and allowed, and for its focus groups. */
    suspend fun refreshCurboxStatus(): CurboxStatus = curbox.status().also { _curboxStatus.value = it }

    private companion object {
        const val MINUTE = 60_000L
    }
}
