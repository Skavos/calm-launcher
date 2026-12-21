package io.github.skavos.calmlauncher.core.designsystem

import android.app.Activity
import android.view.WindowInsets
import android.view.WindowInsetsController
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView

/**
 * Hides the status bar while this is in the composition and [hidden] is true; leaving shows it
 * again. A swipe from the top edge still reveals it briefly, and the notification shade works
 * as always.
 */
@Composable
fun HideStatusBar(hidden: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    DisposableEffect(hidden) {
        val controller = (view.context as? Activity)?.window?.insetsController
        if (controller != null && hidden) {
            controller.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsets.Type.statusBars())
        }
        onDispose { controller?.show(WindowInsets.Type.statusBars()) }
    }
}
