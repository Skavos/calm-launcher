package io.github.skavos.calmlauncher.feature.home

import androidx.compose.runtime.Immutable
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.moments.MomentLine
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
    val favorites: List<FavoriteUi>,
    /** The next appointment of today; null without one, when hidden or without calendar access. */
    val nextEvent: EventUi? = null,
    /** Today's total screen time, formatted; null when hidden or without usage access. */
    val screenTime: String? = null,
    /** "14:30" while a focus session runs; replaces the Nachtruhe line. */
    val focusUntil: String? = null,
    /** Curbox was meant to block along and surely does not: the line says "ohne Curbox". */
    val focusLacksCurbox: Boolean = false,
    /** What is left of the focus, 1 = a whole usual length or more; drawn as a line that shortens. */
    val focusLeft: Float? = null,
    /** Nachtruhe: "In 25 Min. Schlafenszeit", "Nachtruhe bis 7:00"; null on a normal day. */
    val restLine: RestLine? = null,
    /**
     * Evening, night and the first half hour after waking, while no focus runs: a quiet offer
     * above the favourites. Only then, so the home screen stays calm the rest of the day.
     */
    val focusOffer: FocusOffer? = null,
    /** The one thing worth doing now ("Tag abschließen"), above the favourites; null most of the day. */
    val moment: MomentLine? = null,
    /** Show the system status bar on the home screen (off by default). */
    val showStatusBar: Boolean = false,
    /** False until apps and settings have been read once (avoids flashing the empty hint). */
    val isLoaded: Boolean,
) {
    companion object {
        val Initial = HomeUiState(
            time = "",
            date = "",
            favorites = emptyList(),
            isLoaded = false,
        )
    }
}

/** "14:00 Zahnarzt"; a blank [title] is shown as "Termin". */
@Immutable
data class EventUi(val time: String, val title: String)

/** [overnight]: "Über Nacht fokussieren"; otherwise the morning: "Bis [until] fokussieren". */
@Immutable
data class FocusOffer(val until: String)
