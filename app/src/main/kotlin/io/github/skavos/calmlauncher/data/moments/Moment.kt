package io.github.skavos.calmlauncher.data.moments

import androidx.compose.runtime.Immutable
import io.github.skavos.calmlauncher.core.normalizedForSearch
import io.github.skavos.calmlauncher.data.apps.AppEntry
import io.github.skavos.calmlauncher.data.apps.AppKey

/** The person's own web apps that a line can open. */
enum class MomentApp(val label: String, private val path: String) {
    Siebenschlaefer("Siebenschläfer", "siebenschlaefer"),
    Klarheit("Klarheit", "klarheit");

    private val searchName = label.normalizedForSearch()

    /**
     * Found by itself, so there is nothing to set up: Firefox names the shortcut of a web app
     * after its address; the name helps with other browsers.
     */
    fun findIn(apps: List<AppEntry>): AppEntry? =
        apps.firstOrNull { path in it.key.shortcutId.orEmpty().split('/') }
            ?: apps.firstOrNull { it.label.trim().normalizedForSearch() == searchName }
}

/**
 * What is worth one line above the favourites, each at its own time of day. The names are
 * stored: never rename them.
 *
 * @property isOptional off until the person switches it on.
 */
enum class Moment(val app: MomentApp, val isOptional: Boolean = false) {
    /** "Letzte Nacht eintragen" */
    LastNight(MomentApp.Siebenschlaefer, isOptional = true),

    /** "Tag abschließen" */
    CloseDay(MomentApp.Klarheit),

    /** "Licht aus ab 22:45" */
    LightsOut(MomentApp.Siebenschlaefer, isOptional = true);

    companion object {
        val Optional: Set<Moment> = entries.filterTo(LinkedHashSet()) { it.isOptional }
    }
}

/** The one line that stands there now; [time] only for [Moment.LightsOut]. */
@Immutable
data class MomentLine(val moment: Moment, val app: AppKey, val time: String = "")
