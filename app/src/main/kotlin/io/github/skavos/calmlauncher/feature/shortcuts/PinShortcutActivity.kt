package io.github.skavos.calmlauncher.feature.shortcuts

import android.app.Activity
import android.content.pm.LauncherApps
import android.os.Bundle
import android.widget.Toast
import io.github.skavos.calmlauncher.CalmApplication
import io.github.skavos.calmlauncher.R

/**
 * Receives "Add to home screen" from a browser. The person asked for it a moment ago, so
 * Calm accepts without a second dialog; the web app then appears in the A–Z list and can be
 * picked as a favourite or swipe target. No UI of its own: translucent, finishes at once.
 */
class PinShortcutActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val request = getSystemService(LauncherApps::class.java).getPinItemRequest(intent)
        if (request != null &&
            request.isValid &&
            request.requestType == LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT &&
            request.accept()
        ) {
            (application as CalmApplication).container.onShortcutPinned()
            val label = request.shortcutInfo?.shortLabel?.toString()
            val message = if (label.isNullOrBlank()) getString(R.string.pin_added_unnamed) else getString(R.string.pin_added, label)
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        }
        finish()
    }
}
