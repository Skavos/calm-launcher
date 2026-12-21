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
) {
    private var lastApp: String? = null

    @Synchronized
    fun onForeground(packageName: String): Boolean {
        if (isTransient(packageName)) return false
        val previous = lastApp
        lastApp = packageName
        if (packageName == previous) return false
        return isDistracting(packageName) && !grace.isAllowed(packageName)
    }
}
