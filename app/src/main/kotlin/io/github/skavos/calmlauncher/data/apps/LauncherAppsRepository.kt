package io.github.skavos.calmlauncher.data.apps

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.shareIn

/**
 * App list backed by [LauncherApps]. Changes arrive via [LauncherApps.Callback]; the list is
 * reloaded only when the system reports a change (no onResume polling).
 */
class LauncherAppsRepository(
    private val context: Context,
    scope: CoroutineScope,
) : AppsRepository {

    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)

    /** Nudges a reload after Calm itself pinned a shortcut (the callback may come late). */
    private val manualReloads = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    override val apps: Flow<List<AppEntry>> = merge(packageChanges(), manualReloads)
        .conflate()
        .map { loadApps() }
        .flowOn(Dispatchers.IO)
        .shareIn(scope, SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000), replay = 1)

    fun reload() {
        manualReloads.tryEmit(Unit)
    }

    override fun launch(key: AppKey): Boolean {
        val user = key.userSerial?.let(userManager::getUserForSerialNumber) ?: return false
        return try {
            val shortcutId = key.shortcutId
            if (shortcutId != null) {
                launcherApps.startShortcut(key.packageName, shortcutId, null, null, user)
            } else {
                launcherApps.startMainActivity(ComponentName(key.packageName, key.activityName), user, null, null)
            }
            true
        } catch (e: ActivityNotFoundException) {
            false
        } catch (e: IllegalStateException) {
            false // shortcut disabled or profile locked
        } catch (e: SecurityException) {
            false
        }
    }

    override fun removeShortcut(key: AppKey): Boolean {
        val shortcutId = key.shortcutId ?: return false
        val user = key.userSerial?.let(userManager::getUserForSerialNumber) ?: return false
        return try {
            // Unpinning means pinning all others of that package again.
            val remaining = pinnedShortcuts(user, key.packageName).map { it.id }.filter { it != shortcutId }
            launcherApps.pinShortcuts(key.packageName, remaining, user)
            reload()
            true
        } catch (e: IllegalStateException) {
            false
        } catch (e: SecurityException) {
            false
        }
    }

    override fun showDetails(key: AppKey): Boolean {
        val user = key.userSerial?.let(userManager::getUserForSerialNumber) ?: return false
        return try {
            // For a web app this is the browser's page; there is nothing else to show.
            val component = if (key.isShortcut) {
                launcherApps.getActivityList(key.packageName, user).firstOrNull()?.componentName ?: return false
            } else {
                ComponentName(key.packageName, key.activityName)
            }
            launcherApps.startAppDetailsActivity(component, user, null, null)
            true
        } catch (e: ActivityNotFoundException) {
            false
        } catch (e: SecurityException) {
            false
        }
    }

    private fun packageChanges(): Flow<Unit> = callbackFlow {
        val callback = object : LauncherApps.Callback() {
            override fun onPackageRemoved(packageName: String, user: UserHandle) {
                trySend(Unit)
            }

            override fun onPackageAdded(packageName: String, user: UserHandle) {
                trySend(Unit)
            }

            override fun onPackageChanged(packageName: String, user: UserHandle) {
                trySend(Unit)
            }

            override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
                trySend(Unit)
            }

            override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
                trySend(Unit)
            }

            override fun onShortcutsChanged(packageName: String, shortcuts: MutableList<ShortcutInfo>, user: UserHandle) {
                trySend(Unit)
            }
        }
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
        trySend(Unit) // initial load
        awaitClose { launcherApps.unregisterCallback(callback) }
    }

    private fun loadApps(): List<AppEntry> {
        val me = Process.myUserHandle()
        val entries = launcherApps.profiles
            // A paused work profile would only show unlaunchable apps.
            .filter { user -> user == me || !userManager.isQuietModeEnabled(user) }
            .flatMap { user ->
                val serial = userManager.getSerialNumberForUser(user)
                val apps = launcherApps.getActivityList(null, user)
                    .filter { it.componentName.packageName != context.packageName }
                    .map { info ->
                        AppEntry(
                            key = AppKey.of(info.componentName.packageName, info.componentName.className, serial),
                            label = info.label.toString(),
                            isWorkProfile = user != me,
                            isOftenDistracting = info.applicationInfo.category in OFTEN_DISTRACTING,
                        )
                    }
                val shortcuts = pinnedShortcuts(user, packageName = null)
                    .filter { it.isEnabled }
                    .map { info ->
                        AppEntry(
                            key = AppKey.ofShortcut(info.`package`, info.id, serial),
                            label = (info.shortLabel ?: info.longLabel ?: info.id).toString(),
                            isWorkProfile = user != me,
                        )
                    }
                apps + shortcuts
            }
        // Lists are keyed by it: the same entry twice would take the whole home screen down.
        return AppSorting.byLabel(entries.distinctBy { it.key })
    }

    /** Shortcuts pinned to Calm; empty unless Calm is the default home app. */
    private fun pinnedShortcuts(user: UserHandle, packageName: String?): List<ShortcutInfo> {
        if (!launcherApps.hasShortcutHostPermission()) return emptyList()
        val query = LauncherApps.ShortcutQuery()
            .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
            .apply { if (packageName != null) setPackage(packageName) }
        return try {
            launcherApps.getShortcuts(query, user).orEmpty()
        } catch (e: IllegalStateException) {
            emptyList() // profile locked
        } catch (e: SecurityException) {
            emptyList()
        }
    }

    private companion object {
        val OFTEN_DISTRACTING = setOf(
            ApplicationInfo.CATEGORY_GAME,
            ApplicationInfo.CATEGORY_SOCIAL,
            ApplicationInfo.CATEGORY_VIDEO,
            ApplicationInfo.CATEGORY_NEWS,
        )
    }
}
