package io.github.skavos.calmlauncher.data.system

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import io.github.skavos.calmlauncher.CalmApplication
import io.github.skavos.calmlauncher.data.gate.ForegroundGate
import io.github.skavos.calmlauncher.feature.gate.GateActivity
import java.lang.ref.WeakReference

/**
 * Optional accessibility service. It receives only window-state changes and cannot read window
 * content. It performs global actions and shows the breathing pause when a distracting app
 * comes to the front some other way than through Calm (notification, recents, link).
 * Never use DevicePolicyManager.lockNow() instead (AGENTS.md).
 */
class CalmAccessibilityService : AccessibilityService() {

    private var gate: ForegroundGate? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        current = WeakReference(this)
        val container = (application as CalmApplication).container
        val keyboards = getSystemService(InputMethodManager::class.java)
            ?.enabledInputMethodList
            ?.mapTo(HashSet()) { it.packageName }
            .orEmpty()
        val transient = TRANSIENT_PACKAGES + keyboards
        gate = ForegroundGate(
            isDistracting = container::isDistracting,
            grace = container.gateGrace,
            isTransient = { it in transient },
            entryPass = container.entryPass,
        )
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val packageName = event.packageName?.toString() ?: return
        if (gate?.onForeground(packageName) == true) {
            startActivity(GateActivity.intent(this, packageName, key = null, fromForeground = true))
        }
    }

    override fun onUnbind(intent: Intent?): Boolean {
        current = null
        gate = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        current = null
        gate = null
        super.onDestroy()
    }

    override fun onInterrupt() = Unit

    companion object {
        /** Windows that float over an app without "leaving" it. */
        private val TRANSIENT_PACKAGES = setOf(
            "android",
            "com.android.systemui",
            "com.android.intentresolver",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "com.samsung.android.app.cocktailbarservice",
        )

        @Volatile
        private var current: WeakReference<CalmAccessibilityService>? = null

        val isRunning: Boolean get() = current?.get() != null

        fun performGlobal(action: Int): Boolean = current?.get()?.performGlobalAction(action) ?: false
    }
}
