@file:OptIn(ExperimentalLayoutApi::class)

package io.github.skavos.calmlauncher.feature.stage

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp

/** The system keyboard, followed frame by frame. */
@Composable
internal fun rememberKeyboard(): Keyboard {
    val density = LocalDensity.current
    val now = WindowInsets.ime
    val goal = WindowInsets.imeAnimationTarget
    return remember(density, now, goal) {
        Keyboard({ now.getBottom(density) / density.density }, { goal.getBottom(density) / density.density })
    }
}

/** Insets count even while the status bar is hidden, so nothing jumps between home and a page. */
@Composable
internal fun rememberStageMetrics(width: Dp, height: Dp): StageMetrics {
    val density = LocalDensity.current
    val status = WindowInsets.statusBarsIgnoringVisibility.getTop(density) / density.density
    val navigation = WindowInsets.navigationBarsIgnoringVisibility.getBottom(density) / density.density
    return remember(width, height, status, navigation) { StageMetrics(width.value, height.value, status, navigation) }
}
