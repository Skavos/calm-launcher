package io.github.skavos.calmlauncher.core.designsystem

import android.app.Activity
import android.view.ViewTreeObserver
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
        fun hideNow() {
            if (controller == null || !hidden) return
            controller.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsets.Type.statusBars())
        }
        // Dialogs, the shade or a recreated window can bring the bar back: hide it again
        // whenever the home screen has the focus.
        val onFocus = ViewTreeObserver.OnWindowFocusChangeListener { hasFocus -> if (hasFocus) hideNow() }
        view.viewTreeObserver.addOnWindowFocusChangeListener(onFocus)
        hideNow()
        view.post { hideNow() }
        onDispose {
            view.viewTreeObserver.removeOnWindowFocusChangeListener(onFocus)
            controller?.show(WindowInsets.Type.statusBars())
        }
    }
}
