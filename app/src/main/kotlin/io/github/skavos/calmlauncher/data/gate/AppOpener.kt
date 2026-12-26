package io.github.skavos.calmlauncher.data.gate

import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.apps.AppsRepository

/**
 * Single entry point for opening apps from Calm: distracting apps go through the gate. Web apps
 * (pinned shortcuts) are judged on their own, never by their browser's flag: the person pinned
 * them deliberately, so they open directly.
 */
interface AppOpener {
    /** Returns true if the app was started or the gate was shown. */
    fun open(key: AppKey, from: OpenedFrom): Boolean
}

/** The way an app was opened; only for the journal. */
enum class OpenedFrom {
    Favorite,
    Related,
    Search,
    Swipe,

    /** The line above the favourites ("Tag abschließen"). */
    Line,
    Collected,

    /** Not by Calm: a notification, a link or recents. */
    Outside,
}

class GatingAppOpener(
    private val apps: AppsRepository,
    private val isDistracting: (String) -> Boolean,
    private val grace: GateGrace,
    private val entryPass: EntryPass? = null,
    /** After every successful opening; `paused`: the gate came up instead of the app. */
    private val onOpened: (key: AppKey, from: OpenedFrom, paused: Boolean) -> Unit = { _, _, _ -> },
    private val showGate: (AppKey) -> Unit,
) : AppOpener {

    override fun open(key: AppKey, from: OpenedFrom): Boolean {
        val packageName = key.packageName
        if (key.isShortcut) {
            entryPass?.allow(packageName)
        } else if (isDistracting(packageName) && !grace.isAllowed(packageName)) {
            showGate(key)
            onOpened(key, from, true)
            return true
        }
        return apps.launch(key).also { started -> if (started) onOpened(key, from, false) }
    }
}
