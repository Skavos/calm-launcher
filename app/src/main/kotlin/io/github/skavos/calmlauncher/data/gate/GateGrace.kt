package io.github.skavos.calmlauncher.data.gate

/**
 * After "Trotzdem öffnen" the app stays open without another pause for as long as it is in front.
 * Once it is left, [graceMillis] remain for coming back (a code, a link, a call). Counting from
 * the opening instead would let the pause fall into the middle of a longer, deliberate visit.
 * In memory only.
 */
class GateGrace(
    private val now: () -> Long,
    private val graceMillis: Long = DEFAULT_GRACE_MILLIS,
) {
    private val inUse = HashSet<String>()
    private val allowedUntil = HashMap<String, Long>()

    @Synchronized
    fun allow(packageName: String) {
        inUse += packageName
        allowedUntil -= packageName
    }

    /** Another app is in front now; only the first report after [allow] starts the time. */
    @Synchronized
    fun left(packageName: String) {
        if (inUse.remove(packageName)) allowedUntil[packageName] = now() + graceMillis
    }

    /** Calm itself is in front: whatever was open has been left. All that is known without the service. */
    @Synchronized
    fun leftAll() {
        inUse.toList().forEach(::left)
    }

    @Synchronized
    fun isAllowed(packageName: String): Boolean {
        if (packageName in inUse) return true
        val until = allowedUntil[packageName] ?: return false
        if (now() < until) return true
        allowedUntil.remove(packageName)
        return false
    }

    /** A focus session begins: earlier "Trotzdem öffnen" no longer counts. */
    @Synchronized
    fun clear() {
        inUse.clear()
        allowedUntil.clear()
    }

    companion object {
        const val DEFAULT_GRACE_MILLIS = 5 * 60_000L
    }
}
