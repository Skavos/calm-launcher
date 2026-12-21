package io.github.skavos.calmlauncher.feature.gate

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.skavos.calmlauncher.R
import io.github.skavos.calmlauncher.core.designsystem.CalmTheme
import io.github.skavos.calmlauncher.core.designsystem.Dimens
import io.github.skavos.calmlauncher.data.gate.GateReason

@Composable
fun GateScreen(
    state: GateUiState,
    onBack: () -> Unit,
    onOpenAnyway: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = Dimens.EdgeMargin),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            BreathingCircle()
        }
        Text(
            text = stringResource(
                when (state.reason) {
                    GateReason.Distracting -> R.string.gate_question
                    GateReason.Night -> R.string.gate_night_title
                    GateReason.Morning -> R.string.gate_morning_title
                    GateReason.Focus -> R.string.gate_focus_title
                },
            ),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        val detail = when (state.reason) {
            GateReason.Distracting -> state.usageToday?.let {
                stringResource(R.string.gate_usage_today, state.appLabel, it)
            }
            GateReason.Night -> state.until?.let { stringResource(R.string.gate_night_body, it) }
            GateReason.Morning -> state.until?.let { stringResource(R.string.gate_morning_body, it) }
            GateReason.Focus -> state.until?.let { stringResource(R.string.gate_focus_body, it) }
        }
        if (detail != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(40.dp))
        Button(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.onBackground,
                contentColor = MaterialTheme.colorScheme.background,
            ),
        ) {
            Text(
                text = stringResource(
                    if (state.reason == GateReason.Night) R.string.gate_night_back else R.string.gate_back,
                ),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Spacer(Modifier.height(8.dp))
        if (state.reason == GateReason.Focus) {
            // Focus: no way through, so no greyed-out link either. Same height, nothing jumps.
            Spacer(Modifier.height(Dimens.RowHeight))
        } else {
            // Space is reserved from the start so nothing jumps when the link appears.
            val linkAlpha by animateFloatAsState(if (state.canProceed) 1f else 0f, tween(600), label = "openAnyway")
            TextButton(
                onClick = onOpenAnyway,
                enabled = state.canProceed,
                modifier = Modifier.height(Dimens.RowHeight).alpha(linkAlpha),
            ) {
                Text(
                    text = stringResource(R.string.gate_open_anyway),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

/**
 * Breathing guide (see [Breath]). Circle and label share one clock: raw frame time, which,
 * unlike Compose animations, is not stretched by the system animation scale. With faster or
 * reduced animations in One UI, the old animation ran ahead of the label. The circle is
 * read in the draw phase only; the label recomposes only when the phase changes.
 */
@Composable
private fun BreathingCircle() {
    val elapsed = remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val start = withFrameMillis { it }
        while (true) {
            withFrameMillis { elapsed.longValue = it - start }
        }
    }
    val inhale by remember { derivedStateOf { Breath.isInhaling(elapsed.longValue) } }
    val ring = MaterialTheme.colorScheme.onSurfaceVariant
    val fill = MaterialTheme.colorScheme.surfaceContainer
    Box(
        modifier = Modifier
            .size(220.dp)
            .drawBehind {
                val radius = size.minDimension / 2f * Breath.scale(elapsed.longValue)
                drawCircle(color = fill, radius = radius)
                drawCircle(color = ring, radius = radius, style = Stroke(width = 1.5.dp.toPx()))
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(if (inhale) R.string.gate_inhale else R.string.gate_exhale),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Preview(widthDp = 360, heightDp = 780)
@Composable
private fun GateScreenPreview() {
    CalmTheme {
        GateScreen(
            state = GateUiState(appLabel = "YouTube", usageToday = "24 Min.", canProceed = false),
            onBack = {},
            onOpenAnyway = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 780)
@Composable
private fun GateScreenNightPreview() {
    CalmTheme {
        GateScreen(
            state = GateUiState(
                appLabel = "Firefox",
                usageToday = null,
                canProceed = true,
                reason = GateReason.Night,
                until = "7:00",
            ),
            onBack = {},
            onOpenAnyway = {},
        )
    }
}
