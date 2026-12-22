package io.github.skavos.calmlauncher.feature.gate

import androidx.compose.runtime.Immutable
import io.github.skavos.calmlauncher.data.gate.GateReason

@Immutable
data class GateUiState(
    val appLabel: String,
    /** Today's foreground time of this app, formatted; null without usage access. */
    val usageToday: String?,
    /** "Trotzdem öffnen" becomes available only after the breathing pause. */
    val canProceed: Boolean,
    /** Decides the wording: distracting app, Nachtruhe or the morning half hour. */
    val reason: GateReason = GateReason.Distracting,
    /** "07:00": wake-up time at night, end of the morning half hour in the morning. */
    val until: String? = null,
)
