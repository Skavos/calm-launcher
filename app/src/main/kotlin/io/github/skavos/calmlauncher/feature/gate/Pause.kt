package io.github.skavos.calmlauncher.feature.gate

import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.skavos.calmlauncher.core.format.DurationFormat
import io.github.skavos.calmlauncher.data.gate.GateGrace
import io.github.skavos.calmlauncher.data.gate.GateReason
import io.github.skavos.calmlauncher.data.usage.UsageRepository

/**
 * One breathing pause in front of one app. "Zurück zum Alltag" is always available at once; only
 * "Trotzdem öffnen" waits for the first full breath ([Breath.FIRST_BREATH_MILLIS]).
 *
 * There is one clock, [elapsedMillis], driven by the frames that are really shown. The picture,
 * the word and the release read it, so they cannot drift apart, and time in which nothing was to
 * be seen (screen off) does not count as breathing.
 */
@Stable
class Pause(
    val packageName: String,
    val label: String,
    private val grace: GateGrace,
    /** Decides the wording: distracting app, Nachtruhe, the morning half hour or focus. */
    val reason: GateReason = GateReason.Distracting,
    /** "07:00": wake-up time at night, end of the morning half hour, end of the focus session. */
    val until: String? = null,
) {
    /** During focus there is no way through, so there is nothing to wait for either. */
    val isClosed: Boolean get() = reason == GateReason.Focus

    private var elapsedNanos = 0L

    var elapsedMillis by mutableLongStateOf(0L)
        private set

    /** Today's foreground time of this app, formatted; null without usage access or before the first use. */
    var usageToday by mutableStateOf<String?>(null)
        private set

    val isInhaling: Boolean by derivedStateOf { Breath.isInhaling(elapsedMillis) }

    val canProceed: Boolean by derivedStateOf { !isClosed && elapsedMillis >= Breath.FIRST_BREATH_MILLIS }

    /** A frame was shown [nanos] after the one before. Counted finely: 120 frames a second are no whole millis. */
    fun onFrame(nanos: Long) {
        elapsedNanos += nanos.coerceIn(0L, LONGEST_FRAME_NANOS)
        elapsedMillis = elapsedNanos / 1_000_000L
    }

    suspend fun loadUsage(usage: UsageRepository) {
        val millis = usage.today()?.millisFor(packageName) ?: return
        if (millis >= 60_000L) usageToday = DurationFormat.format(millis)
    }

    /** Returns true if the app may be opened now; it is then not paused again while in use. */
    fun proceed(): Boolean {
        if (!canProceed) return false
        grace.allow(packageName)
        return true
    }

    private companion object {
        /** Longer gaps are no slow frames but an invisible screen. */
        const val LONGEST_FRAME_NANOS = 250_000_000L
    }
}
