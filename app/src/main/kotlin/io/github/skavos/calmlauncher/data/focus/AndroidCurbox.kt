package io.github.skavos.calmlauncher.data.focus

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.IBinder
import android.os.RemoteException
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import neth.iecal.curbox.api.ICurboxApi

/**
 * Curbox's local API: a Binder service in the Curbox app (see CURBOX_API.md in its repository).
 * Each call binds, asks and unbinds again: calls are rare (tile, settings, app start), so no
 * long-lived connection or background polling is needed.
 */
class AndroidCurbox(context: Context) : CurboxFocus {

    private val context = context.applicationContext

    /** The installed Curbox, preferring the release build over a debug one. */
    fun installedPackage(): String? {
        val packages = context.packageManager
            .queryIntentServices(Intent(ACTION_BIND), PackageManager.ResolveInfoFlags.of(0L))
            .map { it.serviceInfo.packageName }
            .distinct()
        return packages.firstOrNull { it == RELEASE_PACKAGE } ?: packages.firstOrNull()
    }

    /** Curbox's own approval screen; must be started for result from an activity. */
    fun permissionIntent(): Intent? = installedPackage()?.let { Intent(ACTION_REQUEST_PERMISSION).setPackage(it) }

    override suspend fun status(): CurboxStatus {
        if (installedPackage() == null) return CurboxStatus.NotInstalled
        return call { api ->
            when {
                api.apiVersion() < MIN_VERSION -> CurboxStatus.NotInstalled
                !api.isGranted() -> CurboxStatus.NotAllowed
                else -> CurboxStatus.Ready(CurboxJson.groups(api.list("FOCUS_GROUPS")))
            }
        } ?: CurboxStatus.NotInstalled
    }

    override suspend fun start(groupId: String, endsAtMillis: Long): CurboxProblem? {
        if (installedPackage() == null) return CurboxProblem.NotInstalled
        val answer = call { api ->
            when {
                !api.isGranted() -> StartAnswer(CurboxProblem.NotAllowed)
                // Curbox says FAILED for an unknown group as well as for a session it protects.
                CurboxJson.groups(api.list("FOCUS_GROUPS")).none { it.id == groupId } -> StartAnswer(CurboxProblem.GroupGone)
                else -> StartAnswer(execute(api, groupId, endsAtMillis))
            }
        }
        return if (answer == null) CurboxProblem.NoAnswer else answer.problem
    }

    private fun execute(api: ICurboxApi, groupId: String, endsAtMillis: Long): CurboxProblem? {
        val minutes = ((endsAtMillis - System.currentTimeMillis()) / 60_000L).coerceIn(1L, 24 * 60L).toInt()
        val args = Bundle().apply {
            putString("target", groupId)
            putInt("minutes", minutes)
            putLong("ends_at", endsAtMillis)
        }
        return when (api.execute("START_FOCUS", args)) {
            OK -> null
            DENIED -> CurboxProblem.NotAllowed
            else -> CurboxProblem.NotStarted
        }
    }

    /** Tells "Curbox took it" (no problem) from "no answer at all" (no [StartAnswer]). */
    private class StartAnswer(val problem: CurboxProblem?)

    override suspend fun stop(): Boolean = call { api -> api.execute("STOP_FOCUS", Bundle()) == OK } == true

    override suspend fun activeUntil(): Long? = call { api ->
        if (!api.isGranted()) null else CurboxJson.focusEnd(api.query("FOCUS_ACTIVE"), System.currentTimeMillis())
    }

    /** Binds, runs [block] off the main thread, unbinds. Null if Curbox is gone or does not answer. */
    private suspend fun <T> call(block: (ICurboxApi) -> T): T? {
        val packageName = installedPackage() ?: return null
        val connection = Connection()
        return try {
            val api = withTimeoutOrNull(CONNECT_TIMEOUT_MILLIS) { connection.connect(packageName) } ?: return null
            withContext(Dispatchers.IO) { block(api) }
        } catch (e: RemoteException) {
            null
        } catch (e: SecurityException) {
            null
        } finally {
            connection.unbind()
        }
    }

    private inner class Connection : ServiceConnection {
        private var bound = false
        private var onResult: ((ICurboxApi?) -> Unit)? = null

        suspend fun connect(packageName: String): ICurboxApi? = suspendCancellableCoroutine { cont ->
            onResult = { api -> if (cont.isActive) cont.resume(api) }
            bound = try {
                context.bindService(Intent(ACTION_BIND).setPackage(packageName), this, Context.BIND_AUTO_CREATE)
            } catch (e: SecurityException) {
                false
            }
            if (!bound) onResult?.invoke(null)
        }

        fun unbind() {
            if (bound) {
                bound = false
                runCatching { context.unbindService(this) }
            }
        }

        override fun onServiceConnected(name: ComponentName, service: IBinder) {
            onResult?.invoke(ICurboxApi.Stub.asInterface(service))
        }

        override fun onServiceDisconnected(name: ComponentName) = Unit

        override fun onBindingDied(name: ComponentName) {
            onResult?.invoke(null)
        }

        override fun onNullBinding(name: ComponentName) {
            onResult?.invoke(null)
        }
    }

    private companion object {
        const val ACTION_BIND = "neth.iecal.curbox.api.BIND"
        const val ACTION_REQUEST_PERMISSION = "neth.iecal.curbox.api.REQUEST_PERMISSION"
        const val RELEASE_PACKAGE = "neth.iecal.curbox"
        const val OK = "OK"
        const val DENIED = "DENIED"

        /** Version 4 brought the exact end time (`ends_at`), which the night session needs. */
        const val MIN_VERSION = 4
        const val CONNECT_TIMEOUT_MILLIS = 3_000L
    }
}
