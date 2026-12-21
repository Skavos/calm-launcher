package io.github.skavos.calmlauncher.data.gate

/**
 * After "Trotzdem öffnen" the same app is not gated again for [graceMillis], so switching
 * back and forth does not trigger the pause repeatedly. In memory only.
 */
class GateGrace(
    private val now: () -> Long,
    private val graceMillis: Long = DEFAULT_GRACE_MILLIS,
) {
    private val allowedUntil = HashMap<String, Long>()

    @Synchronized
    fun allow(packageName: String) {
        allowedUntil[packageName] = now() + graceMillis
    }

    @Synchronized
    fun isAllowed(packageName: String): Boolean {
        val until = allowedUntil[packageName] ?: return false
        if (now() < until) return true
        allowedUntil.remove(packageName)
        return false
    }

    /** A focus session begins: earlier "Trotzdem öffnen" no longer counts. */
    @Synchronized
    fun clear() {
        allowedUntil.clear()
    }

    companion object {
        const val DEFAULT_GRACE_MILLIS = 5 * 60_000L
    }
}
