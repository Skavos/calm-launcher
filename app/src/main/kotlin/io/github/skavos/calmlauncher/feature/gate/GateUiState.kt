package io.github.skavos.calmlauncher.feature.gate

import androidx.compose.runtime.Immutable

@Immutable
data class GateUiState(
    val appLabel: String,
    /** Today's foreground time of this app, formatted; null without usage access. */
    val usageToday: String?,
    /** "Trotzdem öffnen" becomes available only after the breathing pause. */
    val canProceed: Boolean,
)
