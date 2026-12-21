package io.github.skavos.calmlauncher.feature.gate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.skavos.calmlauncher.core.format.DurationFormat
import io.github.skavos.calmlauncher.data.gate.GateGrace
import io.github.skavos.calmlauncher.data.gate.GateReason
import io.github.skavos.calmlauncher.data.usage.UsageRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The breathing pause. "Zurück zum Alltag" is always available immediately; only
 * "Trotzdem öffnen" waits for [pauseMillis]: exactly one full breath of the guide (about 10 s;
 * see [Breath]), so the breath itself shows how long the pause lasts.
 */
class GateViewModel(
    private val packageName: String,
    appLabel: String,
    usage: UsageRepository,
    private val grace: GateGrace,
    reason: GateReason = GateReason.Distracting,
    until: String? = null,
    pauseMillis: Long = PAUSE_MILLIS,
) : ViewModel() {

    private val _state = MutableStateFlow(
        GateUiState(appLabel, usageToday = null, canProceed = false, reason = reason, until = until),
    )
    val state: StateFlow<GateUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val snapshot = usage.today()
            if (snapshot != null) {
                _state.update { it.copy(usageToday = DurationFormat.format(snapshot.millisFor(packageName))) }
            }
        }
        // During focus there is no way through: only "Zurück zum Alltag".
        if (reason != GateReason.Focus) {
            viewModelScope.launch {
                delay(pauseMillis)
                _state.update { it.copy(canProceed = true) }
            }
        }
    }

    /** Returns true if the app may be opened now; grants the grace period for it. */
    fun proceed(): Boolean {
        if (!_state.value.canProceed) return false
        grace.allow(packageName)
        return true
    }

    companion object {
        const val PAUSE_MILLIS = Breath.FIRST_BREATH_MILLIS
    }
}
