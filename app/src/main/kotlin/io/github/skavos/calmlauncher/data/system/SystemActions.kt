package io.github.skavos.calmlauncher.data.system

interface SystemActions {

    /** Pulls down the notification shade. Returns false if no method worked. */
    fun expandNotifications(): Boolean
}
