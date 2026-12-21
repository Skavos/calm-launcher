package io.github.skavos.calmlauncher.data.gate

import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.apps.AppsRepository

/**
 * Single entry point for opening apps from Calm: distracting apps go through the gate. Web apps
 * (pinned shortcuts) are judged on their own, never by their browser's flag: the person pinned
 * them deliberately, so they open directly.
 */
fun interface AppOpener {
    /** Returns true if the app was started or the gate was shown. */
    fun open(key: AppKey): Boolean
}

class GatingAppOpener(
    private val apps: AppsRepository,
    private val isDistracting: (String) -> Boolean,
    private val grace: GateGrace,
    private val entryPass: EntryPass? = null,
    private val showGate: (AppKey) -> Unit,
) : AppOpener {

    override fun open(key: AppKey): Boolean {
        val packageName = key.packageName
        if (key.isShortcut) {
            entryPass?.allow(packageName)
            return apps.launch(key)
        }
        if (isDistracting(packageName) && !grace.isAllowed(packageName)) {
            showGate(key)
            return true
        }
        return apps.launch(key)
    }
}
