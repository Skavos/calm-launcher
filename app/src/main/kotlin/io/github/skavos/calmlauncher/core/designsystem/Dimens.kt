package io.github.skavos.calmlauncher.core.designsystem

import androidx.compose.ui.unit.dp

/** Ergonomic constants for the 6.7" S24 FE, see CLAUDE.md. */
object Dimens {
    /** Side margin: keeps targets away from the back gesture and phone-case edges. */
    val EdgeMargin = 24.dp

    /** Checkbox and radio button carry 2 dp of their own: their visible edge lands on [EdgeMargin]. */
    val ControlEndMargin = 22.dp

    /** Comfortable one-thumb row height (above the 48 dp Material minimum). */
    val RowHeight = 58.dp

    /** Minimum travel before a drag on the home screen counts as a swipe. */
    val MinSwipeDistance = 56.dp

    /** Thumb zone; the passive viewing area (clock, date) gets the rest, about 38 %. */
    const val INTERACTION_AREA_SHARE = 0.62f
}
