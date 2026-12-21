package io.github.skavos.calmlauncher.data.apps

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherApps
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
import kotlinx.coroutines.flow.map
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

    override val apps: Flow<List<AppEntry>> = packageChanges()
        .conflate()
        .map { loadApps() }
        .flowOn(Dispatchers.IO)
        .shareIn(scope, SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000), replay = 1)

    override fun launch(key: AppKey): Boolean {
        val user = key.userSerial?.let(userManager::getUserForSerialNumber) ?: return false
        return try {
            launcherApps.startMainActivity(ComponentName(key.packageName, key.activityName), user, null, null)
            true
        } catch (e: ActivityNotFoundException) {
            false
        } catch (e: SecurityException) {
            false
        }
    }

    override fun showDetails(key: AppKey): Boolean {
        val user = key.userSerial?.let(userManager::getUserForSerialNumber) ?: return false
        return try {
            launcherApps.startAppDetailsActivity(ComponentName(key.packageName, key.activityName), user, null, null)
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
                launcherApps.getActivityList(null, user)
                    .filter { it.componentName.packageName != context.packageName }
                    .map { info ->
                        AppEntry(
                            key = AppKey.of(info.componentName.packageName, info.componentName.className, serial),
                            label = info.label.toString(),
                            isWorkProfile = user != me,
                        )
                    }
            }
        return AppSorting.byLabel(entries)
    }
}
