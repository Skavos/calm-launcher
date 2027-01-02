package io.github.skavos.calmlauncher.feature.stage

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import io.github.skavos.calmlauncher.core.designsystem.PRESS_ALPHA
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** What a finger leaves on a row: there in the same frame, gone softly. */
@Stable
class PressLight(private val scope: CoroutineScope) {
    var brightness by mutableFloatStateOf(0f)
        private set
    private var job: Job? = null

    /** In lists a little later ([afterMillis]), or every scroll would flash the row under the finger. */
    fun on(afterMillis: Long = 0L) {
        job?.cancel()
        if (afterMillis == 0L) {
            brightness = 1f
        } else {
            job = scope.launch {
                delay(afterMillis)
                brightness = 1f
            }
        }
    }

    fun off(flash: Boolean = false) {
        job?.cancel()
        if (flash) brightness = 1f
        if (brightness == 0f) return
        job = scope.launch { animate(brightness, 0f, animationSpec = tween(FADE_MILLIS)) { value, _ -> brightness = value } }
    }

    private companion object {
        const val FADE_MILLIS = 220
    }
}

@Composable
internal fun rememberPressLight(): PressLight {
    val scope = rememberCoroutineScope()
    return remember(scope) { PressLight(scope) }
}

/** Follows the finger after a long press, in root coordinates, until it is lifted. */
internal class HoldTrack(val onSlide: (y: Float) -> Unit, val onLetGo: () -> Unit)

internal fun Modifier.pressLight(light: PressLight, color: Color = Color.White, alpha: Float = PRESS_ALPHA) = drawBehind {
    if (light.brightness > 0f) drawRect(color, alpha = alpha * light.brightness)
}

/**
 * A row under the thumb: lights up on touch, opens on letting go, and after [HOLD_MILLIS] hands
 * the same finger over to the long-press menu. Moving away before that belongs to whoever
 * scrolls or swipes. TalkBack and Switch Access get both actions as plain semantics.
 *
 * [onHold] receives the top edge of the row in root pixels.
 */
@Composable
internal fun Modifier.pressable(
    light: PressLight,
    onTap: () -> Unit,
    tapLabel: String? = null,
    holdLabel: String? = null,
    isInList: Boolean = false,
    onHold: ((top: Float) -> HoldTrack)? = null,
): Modifier {
    val tap by rememberUpdatedState(onTap)
    val hold by rememberUpdatedState(onHold)
    val place = remember { arrayOfNulls<LayoutCoordinates>(1) }
    fun top() = place[0]?.takeIf { it.isAttached }?.localToRoot(Offset.Zero)?.y ?: 0f

    return onPlaced { place[0] = it }
        .semantics(mergeDescendants = true) {
            role = Role.Button
            onClick(tapLabel) {
                tap()
                true
            }
            if (onHold != null) {
                onLongClick(holdLabel) {
                    hold?.invoke(top())
                    true
                }
            }
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown()
                down.consume()
                light.on(afterMillis = if (isInList) LIST_DELAY_MILLIS else 0L)
                var tapped = false
                try {
                    val isHeld = hold != null && !endsWithin(HOLD_MILLIS) { tapped = it }
                    if (hold == null) tapped = waitForUpOrCancellation()?.also { it.consume() } != null
                    if (isHeld) hold?.invoke(top())?.let { follow(down.id, it) { y -> (place[0]?.localToRoot(Offset(0f, y))?.y ?: y) } }
                } finally {
                    light.off(flash = tapped)
                }
                if (tapped) tap()
            }
        }
}

/** True if the finger was lifted ([onEnd] true) or taken over by someone else (false) within [millis]. */
private suspend fun AwaitPointerEventScope.endsWithin(millis: Long, onEnd: (Boolean) -> Unit): Boolean =
    withTimeoutOrNull(millis) {
        onEnd(waitForUpOrCancellation()?.also { it.consume() } != null)
        true
    } ?: false

private suspend fun AwaitPointerEventScope.follow(finger: PointerId, track: HoldTrack, toRoot: (Float) -> Float) {
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == finger } ?: return
        if (change.isConsumed) return // taken away by the system
        change.consume()
        if (!change.pressed) {
            track.onLetGo()
            return
        }
        track.onSlide(toRoot(change.position.y))
    }
}

/** Shorter than Android's 400 ms: nothing else competes for a resting finger on these rows. */
private const val HOLD_MILLIS = 360L
private const val LIST_DELAY_MILLIS = 70L
