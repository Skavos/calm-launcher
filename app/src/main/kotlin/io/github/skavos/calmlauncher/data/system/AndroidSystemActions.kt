package io.github.skavos.calmlauncher.data.system

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.app.StatusBarManager
import android.content.Context

class AndroidSystemActions(private val context: Context) : SystemActions {

    /**
     * Preferred: the official global action of Calm's optional accessibility service.
     * Fallback: StatusBarManager.expandNotificationsPanel(), a non-SDK method that other
     * launchers rely on as well; it may be blocked on future Android versions.
     */
    override fun expandNotifications(): Boolean =
        CalmAccessibilityService.performGlobal(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS) ||
            expandViaStatusBarManager()

    override fun lockScreen(): Boolean =
        CalmAccessibilityService.performGlobal(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)

    @SuppressLint("DiscouragedPrivateApi")
    private fun expandViaStatusBarManager(): Boolean = try {
        val statusBar = context.getSystemService(StatusBarManager::class.java)
        if (statusBar == null) {
            false
        } else {
            StatusBarManager::class.java.getMethod("expandNotificationsPanel").invoke(statusBar)
            true
        }
    } catch (e: ReflectiveOperationException) {
        false
    } catch (e: SecurityException) {
        false
    }
}
