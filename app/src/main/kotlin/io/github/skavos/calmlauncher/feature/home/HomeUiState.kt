package io.github.skavos.calmlauncher.feature.home

import androidx.compose.runtime.Immutable
import io.github.skavos.calmlauncher.core.designsystem.Palette
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.rest.RestLine

@Immutable
data class ToolUi(
    val key: AppKey,
    val label: String,
)

@Immutable
data class FavoriteUi(
    val key: AppKey,
    val label: String,
    val isWorkProfile: Boolean = false,
    /** Related tools for the long-press pop-up, in user order. */
    val tools: List<ToolUi> = emptyList(),
)

@Immutable
data class HomeUiState(
    val time: String,
    val date: String,
    /** Opaque ARGB of the circadian background. */
    val backgroundArgb: Long,
    val favorites: List<FavoriteUi>,
    /** Today's total screen time, formatted; null when hidden or without usage access. */
    val screenTime: String? = null,
    /** "14:30" while a focus session runs; replaces the Nachtruhe line. */
    val focusUntil: String? = null,
    /** Nachtruhe: "In 25 Min. Schlafenszeit", "Nachtruhe bis 7:00"; null on a normal day. */
    val restLine: RestLine? = null,
    /**
     * Evening, night and the first half hour after waking, while no focus runs: a quiet offer
     * above the favourites. Only then, so the home screen stays calm the rest of the day.
     */
    val focusOffer: FocusOffer? = null,
    /** Show the system status bar on the home screen (off by default). */
    val showStatusBar: Boolean = false,
    /** False until apps and settings have been read once (avoids flashing the empty hint). */
    val isLoaded: Boolean,
) {
    companion object {
        val Initial = HomeUiState(
            time = "",
            date = "",
            backgroundArgb = Palette.BACKGROUND_NIGHT,
            favorites = emptyList(),
            isLoaded = false,
        )
    }
}

/** [overnight]: "Über Nacht fokussieren"; otherwise the morning: "Bis [until] fokussieren". */
@Immutable
data class FocusOffer(val overnight: Boolean, val until: String)
