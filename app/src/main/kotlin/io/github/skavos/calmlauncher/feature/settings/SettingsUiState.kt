package io.github.skavos.calmlauncher.feature.settings

import androidx.compose.runtime.Immutable
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.focus.CurboxGroup
import io.github.skavos.calmlauncher.data.focus.CurboxProblem
import io.github.skavos.calmlauncher.data.moments.Moment

@Immutable
data class AppRowUi(
    val key: AppKey,
    val label: String,
    val isWorkProfile: Boolean = false,
    val isFavorite: Boolean = false,
    /** Not in the A–Z list (still found by search). */
    val isHidden: Boolean = false,
    /** Distracting apps are hidden anyway; shown ticked and greyed on the hidden page. */
    val isDistracting: Boolean = false,
)

/** One row per package: work-profile copies of an app share the distraction flag. */
@Immutable
data class PackageRowUi(
    val packageName: String,
    val label: String,
    val isChecked: Boolean,
    /** Notifications go silently to the hub (always true for distracting apps). */
    val isCollected: Boolean = isChecked,
    /** The app's own category is game, social, video or news: listed first as a suggestion. */
    val isSuggested: Boolean = false,
    /** Opens without the pause during Nachtruhe too. */
    val isAlwaysAllowed: Boolean = false,
)

@Immutable
data class SettingsUiState(
    val favorites: List<AppRowUi>,
    val allApps: List<AppRowUi>,
    val swipeLeftLabel: String?,
    val swipeRightLabel: String?,
    val maxFavorites: Int,
    val isLoaded: Boolean,
    /** Tools per favourite (installed ones only), for the tool editor. */
    val tools: Map<AppKey, List<AppKey>> = emptyMap(),
    val maxTools: Int = 0,
    /** All launchable packages for the distraction picker, alphabetical. */
    val packages: List<PackageRowUi> = emptyList(),
    val distractingCount: Int = 0,
    val showScreenTime: Boolean = true,
    val showStatusBar: Boolean = false,
    val alwaysDark: Boolean = false,
    /** Current targets, to mark them in the picker; null = nothing (or no longer installed). */
    val swipeLeft: AppKey? = null,
    val swipeRight: AppKey? = null,
    val swipeLeftIsHub: Boolean = false,
    val swipeRightIsHub: Boolean = false,
    /** Extra apps collected in the hub (distracting apps not counted). */
    val collectedCount: Int = 0,
    val hiddenCount: Int = 0,
    /** Every app for the "Ausgeblendete Apps" page, distracting ones included (greyed). */
    val hideableApps: List<AppRowUi> = emptyList(),
    val nightRestEnabled: Boolean = false,
    /** Minutes of the day, for the time pickers. */
    val bedtimeMinute: Int = 0,
    val wakeMinute: Int = 0,
    /** "23:00", "07:00". */
    val bedtimeLabel: String = "",
    val wakeLabel: String = "",
    /** Null unless free days were taken over from Siebenschläfer. */
    val freeDays: FreeDaysUi? = null,
    val moments: List<MomentRowUi> = emptyList(),
    val showNextEvent: Boolean = true,
    val keepJournal: Boolean = true,
    val focus: FocusUi = FocusUi(),
    /** The "Gesammelt" tile is in the Quick Settings panel: stop offering it. */
    val hubTileAdded: Boolean = false,
) {
    val canAddFavorite: Boolean get() = favorites.size < maxFavorites

    companion object {
        val Initial = SettingsUiState(
            favorites = emptyList(),
            allApps = emptyList(),
            swipeLeftLabel = null,
            swipeRightLabel = null,
            maxFavorites = 0,
            isLoaded = false,
        )
    }
}

/** "Sa, So": "23:45", "08:00". */
@Immutable
data class FreeDaysUi(val days: String, val bedtimeLabel: String, val wakeLabel: String, val isEnabled: Boolean)

/** One switch per line above the favourites. */
@Immutable
data class MomentRowUi(
    val moment: Moment,
    val isShown: Boolean,
    /** The web app it opens is in Calm's app list; without it the line never appears. */
    val hasApp: Boolean,
    /** "06:00": from when it can appear on an ordinary day. */
    val from: String,
    /** The same while Calm may not read the calendar. */
    val fromWithoutCalendar: String,
)

/** What Calm knows about Curbox for the focus page. */
enum class CurboxState { Unknown, NotInstalled, NotAllowed, Ready }

@Immutable
data class FocusUi(
    val minutes: Int = 30,
    val minuteChoices: List<Int> = emptyList(),
    /** "14:30" while a session runs, else null. */
    val runningUntil: String? = null,
    /** "bis 7:30" if a session started now would last through the night, else null. */
    val overnightUntil: String? = null,
    val curbox: CurboxState = CurboxState.Unknown,
    val curboxGroups: List<CurboxGroup> = emptyList(),
    val curboxGroupId: String? = null,
    val curboxGroupName: String? = null,
    /** Curbox refused to end the session early (its group has "no early exit"). */
    val stopRefused: Boolean = false,
    /** Curbox itself reports the running session: websites and Shorts are closed too. */
    val withCurbox: Boolean = false,
    /** Curbox was meant to block along in the running session and does not. */
    val curboxProblem: CurboxProblem? = null,
    /** The "Fokus" tile is in the Quick Settings panel: stop offering it. */
    val tileAdded: Boolean = false,
)
