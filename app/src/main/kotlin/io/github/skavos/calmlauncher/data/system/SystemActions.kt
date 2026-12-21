package io.github.skavos.calmlauncher.data.system

interface SystemActions {

    /** Pulls down the notification shade. Returns false if no method worked. */
    fun expandNotifications(): Boolean

    /**
     * Locks the screen via the accessibility service (keeps fingerprint unlock working).
     * Returns false if the service is not enabled. Never DevicePolicyManager.lockNow().
     */
    fun lockScreen(): Boolean
}
