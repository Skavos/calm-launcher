package io.github.skavos.calmlauncher.feature.gate

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import io.github.skavos.calmlauncher.R
import io.github.skavos.calmlauncher.core.designsystem.Dimens
import io.github.skavos.calmlauncher.core.designsystem.FitText
import io.github.skavos.calmlauncher.core.designsystem.Palette
import io.github.skavos.calmlauncher.core.designsystem.Scenery
import io.github.skavos.calmlauncher.core.designsystem.StageText
import io.github.skavos.calmlauncher.core.motion.progress
import io.github.skavos.calmlauncher.data.gate.GateReason
import io.github.skavos.calmlauncher.feature.stage.EXIT_ARRIVES
import io.github.skavos.calmlauncher.feature.stage.StageActions
import io.github.skavos.calmlauncher.feature.stage.StageScene
import io.github.skavos.calmlauncher.feature.stage.pressLight
import io.github.skavos.calmlauncher.feature.stage.pressable
import io.github.skavos.calmlauncher.feature.stage.rememberPressLight
import kotlin.math.abs

/** Drives the one clock of the pause with the frames that are really shown. */
@Composable
internal fun BreatheWhile(pause: Pause?) {
    LaunchedEffect(pause) {
        if (pause == null || pause.isClosed) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                pause.onFrame(now - last)
                last = now
            }
        }
    }
}

/** In the sky: what one was about to open, and how long it has been open today. */
@Composable
internal fun GateSky(pause: Pause, scene: StageScene, colors: Scenery, modifier: Modifier = Modifier) {
    val scale = scene.metrics.gateScale
    Box(
        modifier
            .fillMaxSize()
            .semantics { paneTitle = pause.label }
            .graphicsLayer {
                alpha = progress(scene.stage.gate.value, 0.5f, 1f)
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
            .padding(start = 22.dp, end = Dimens.EdgeMargin),
    ) {
        Column(Modifier.padding(top = (if (scene.metrics.isFlat) 50f else 78 * scale).dp)) {
            FitText(
                text = AnnotatedString(pause.label),
                style = StageText.PauseName,
                // In dp: it already is as large as the screen allows, whatever the font setting.
                largest = with(LocalDensity.current) { (78 * scale.coerceAtMost(1f)).dp.toSp() },
                smallest = with(LocalDensity.current) { 32.dp.toSp() },
                color = Color(colors.onSky),
            )
            // During focus nothing can be decided here, so the number would only be a reproach.
            pause.usageToday?.takeIf { pause.reason == GateReason.Distracting }?.let {
                Text(
                    text = stringResource(R.string.gate_usage_today, it),
                    style = StageText.Info,
                    color = Color(colors.onSky),
                    maxLines = 1,
                    modifier = Modifier.padding(start = 2.dp, top = (8 * scale).dp),
                )
            }
        }
    }
}

/** In the sea: the breath in words, the deliberate way on and, always, the way back. */
@Composable
internal fun GateSea(
    pause: Pause,
    actions: StageActions,
    scene: StageScene,
    colors: Scenery,
    modifier: Modifier = Modifier,
) {
    val metrics = scene.metrics
    val stage = scene.stage
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(pause.canProceed) { if (pause.canProceed) stage.go(stage.through, 1f) }
    Box(modifier.fillMaxSize()) {
        Box(
            Modifier
                .offset(y = metrics.labelTop.dp)
                .padding(horizontal = Dimens.EdgeMargin)
                .width((metrics.width - 48).dp)
                .graphicsLayer {
                    alpha = progress(stage.gate.value, 0.5f, 1f)
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                },
        ) {
            if (pause.isClosed) {
                Text(stringResource(R.string.gate_focus_title), style = StageText.Breath, color = Color(colors.onSea))
            } else {
                Text(
                    text = stringResource(if (pause.isInhaling) R.string.gate_inhale else R.string.gate_exhale),
                    style = StageText.Breath,
                    color = Color(colors.onSea),
                    modifier = Modifier
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .graphicsLayer { alpha = wordAlpha(pause.elapsedMillis) },
                )
            }
            pause.detail()?.let {
                Text(
                    text = it,
                    style = StageText.Info,
                    color = Color(colors.onSeaMuted),
                    modifier = Modifier.padding(top = if (metrics.isFlat) 38.dp else 46.dp),
                )
            }
        }
        if (pause.canProceed) {
            val light = rememberPressLight()
            Box(
                modifier = Modifier
                    .offset(x = if (metrics.isFlat) (metrics.width / 2).dp else 0.dp, y = metrics.throughTop.dp)
                    .fillMaxWidth()
                    .height(60.dp)
                    .graphicsLayer {
                        val shown = stage.through.value
                        alpha = shown.coerceIn(0f, 1f) * progress(stage.gate.value, 0.5f, 1f)
                        translationY = (18 * (1 - shown)).dp.toPx()
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                    }
                    .pressLight(light)
                    .pressable(light, onTap = actions.onOpenAnyway)
                    .padding(horizontal = Dimens.EdgeMargin),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(stringResource(R.string.gate_open_anyway), style = StageText.Through, color = Color(colors.onSeaMuted), maxLines = 1)
            }
        }
        val light = rememberPressLight()
        Box(
            modifier = Modifier
                .offset(y = metrics.exitTop.dp)
                .fillMaxWidth()
                .height(metrics.exitHeight.dp)
                .graphicsLayer { translationY = (scene.exitTop - metrics.exitTop).dp.toPx() }
                .pressLight(light, Color(Palette.INK))
                .pressable(
                    light = light,
                    // The second half of a double tap on a favourite lands here before the band
                    // has arrived; it must not undo what the first half opened.
                    onTap = {
                        if (stage.gate.value >= EXIT_ARRIVES) {
                            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                            actions.onPauseLeft()
                        }
                    },
                )
                .padding(start = Dimens.EdgeMargin, end = Dimens.EdgeMargin, bottom = if (metrics.isFlat) 8.dp else 18.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = stringResource(if (pause.reason == GateReason.Night) R.string.gate_night_back else R.string.gate_back),
                style = StageText.Exit,
                color = Color(Palette.INK),
                maxLines = 1,
            )
        }
    }
}

/** Why there is a pause although the app is not a distracting one. */
@Composable
private fun Pause.detail(): String? = until?.let {
    when (reason) {
        GateReason.Distracting -> null
        GateReason.Night -> stringResource(R.string.gate_night_body, it)
        GateReason.Morning -> stringResource(R.string.gate_morning_body, it)
        GateReason.Focus -> stringResource(R.string.gate_focus_body, label, it)
    }
}

/** The word fades out and in again around the moment it changes, on the same clock as the breath. */
internal fun wordAlpha(elapsedMillis: Long): Float {
    if (elapsedMillis < Breath.ARRIVE_MILLIS + WORD_FADE) return 1f
    val t = (elapsedMillis - Breath.ARRIVE_MILLIS).mod(Breath.CYCLE_MILLIS)
    val distance = minOf(t, abs(t - Breath.INHALE_MILLIS), Breath.CYCLE_MILLIS - t)
    return (distance / WORD_FADE.toFloat()).coerceIn(0f, 1f)
}

private const val WORD_FADE = 180L
