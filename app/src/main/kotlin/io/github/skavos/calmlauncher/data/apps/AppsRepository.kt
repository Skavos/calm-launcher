package io.github.skavos.calmlauncher.data.apps

import kotlinx.coroutines.flow.Flow

interface AppsRepository {

    /** All launchable apps of all available profiles, sorted alphabetically. Never polled. */
    val apps: Flow<List<AppEntry>>

    /** Starts the app's main activity or the pinned shortcut. False if it could not be started. */
    fun launch(key: AppKey): Boolean

    /** Opens the system "App-Info" page (uninstall, notifications, storage). */
    fun showDetails(key: AppKey): Boolean

    /** Unpins a pinned shortcut (web app). False for apps or if it failed. */
    fun removeShortcut(key: AppKey): Boolean
}
