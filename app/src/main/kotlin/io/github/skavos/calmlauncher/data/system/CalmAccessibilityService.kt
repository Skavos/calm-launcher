package io.github.skavos.calmlauncher.data.system

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import java.lang.ref.WeakReference

/**
 * Optional accessibility service. It subscribes to no events and cannot read window content;
 * it only performs global actions. Never use DevicePolicyManager.lockNow() instead (CLAUDE.md).
 */
class CalmAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        current = WeakReference(this)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        current = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        current = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    companion object {
        @Volatile
        private var current: WeakReference<CalmAccessibilityService>? = null

        val isRunning: Boolean get() = current?.get() != null

        fun performGlobal(action: Int): Boolean = current?.get()?.performGlobalAction(action) ?: false
    }
}
