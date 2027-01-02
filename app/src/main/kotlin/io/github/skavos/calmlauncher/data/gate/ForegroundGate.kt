package io.github.skavos.calmlauncher.data.gate

/**
 * Decides, for every foreground window change reported by the accessibility service, whether
 * the breathing pause must be shown. Only a *transition into* a distracting app triggers it;
 * transient system windows (System UI, keyboards) do not count as leaving the app.
 */
class ForegroundGate(
    private val isDistracting: (String) -> Boolean,
    private val grace: GateGrace,
    private val isTransient: (String) -> Boolean,
    private val entryPass: EntryPass? = null,
) {
    private var lastApp: String? = null

    @Synchronized
    fun onForeground(packageName: String): Boolean {
        if (isTransient(packageName)) return false
        val previous = lastApp
        lastApp = packageName
        if (packageName == previous) return false
        if (previous != null) grace.left(previous)
        if (!isDistracting(packageName)) return false
        // A web app opened from Calm lives in the (distracting) browser: let that entry through.
        if (entryPass?.consume(packageName) == true) return false
        return !grace.isAllowed(packageName)
    }
}
