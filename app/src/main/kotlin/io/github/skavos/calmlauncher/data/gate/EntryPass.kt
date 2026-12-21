package io.github.skavos.calmlauncher.data.gate

/**
 * A web app (pinned shortcut) runs inside the browser's package. When Calm opens one, the
 * browser may itself be marked distracting; this one-time pass lets exactly that next entry
 * through the accessibility catch-all. It expires after [validMillis] and is used up on
 * entry, so opening the browser itself later still gets the pause. In memory only.
 */
class EntryPass(
    private val now: () -> Long,
    private val validMillis: Long = DEFAULT_VALID_MILLIS,
) {
    private var packageName: String? = null
    private var validUntil = 0L

    @Synchronized
    fun allow(packageName: String) {
        this.packageName = packageName
        validUntil = now() + validMillis
    }

    /** True once if [packageName] holds a valid pass; the pass is then used up. */
    @Synchronized
    fun consume(packageName: String): Boolean {
        val granted = this.packageName == packageName && now() < validUntil
        if (granted || now() >= validUntil) this.packageName = null
        return granted
    }

    companion object {
        const val DEFAULT_VALID_MILLIS = 15_000L
    }
}
