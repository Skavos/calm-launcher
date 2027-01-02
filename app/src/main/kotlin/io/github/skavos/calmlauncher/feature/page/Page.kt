package io.github.skavos.calmlauncher.feature.page

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.skavos.calmlauncher.R
import io.github.skavos.calmlauncher.core.designsystem.Dimens
import io.github.skavos.calmlauncher.core.designsystem.FitText
import io.github.skavos.calmlauncher.core.designsystem.LocalScenery
import io.github.skavos.calmlauncher.core.designsystem.StageText
import io.github.skavos.calmlauncher.feature.stage.LocalStageMetrics
import io.github.skavos.calmlauncher.feature.stage.StageMetrics
import kotlin.math.abs

/**
 * Settings, collected notifications and related apps stand in the same picture as home: the
 * title in the sky, everything to tap in the sea, and the way out in the band at the bottom,
 * where "Suchen" and "Zurück zum Alltag" are as well.
 */
@Composable
internal fun PageFrame(
    title: String,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier,
    /** One step back inside the settings, instead of home. */
    isSubPage: Boolean = false,
    listState: LazyListState = rememberLazyListState(),
    content: LazyListScope.() -> Unit,
) {
    val metrics = LocalStageMetrics.current
    val colors = LocalScenery.current
    Box(modifier.fillMaxSize()) {
        TitleDensity {
            Box(
                Modifier
                    .padding(top = metrics.statusBar.dp, start = Dimens.EdgeMargin, end = Dimens.EdgeMargin)
                    .fillMaxWidth()
                    .height((metrics.pageHorizon - metrics.statusBar).dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                FitText(
                    text = AnnotatedString(title),
                    style = StageText.Name,
                    largest = 31.sp,
                    smallest = 19.sp,
                    color = Color(colors.onSky),
                    modifier = Modifier.semantics { heading() },
                )
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.padding(top = metrics.pageHorizon.dp, bottom = (metrics.height - metrics.fieldTop).dp).fillMaxSize(),
            contentPadding = PaddingValues(top = 10.dp, bottom = 20.dp),
            content = content,
        )
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height((metrics.height - metrics.fieldTop).dp)
                .clickable(role = Role.Button, onClick = onLeave),
        ) {
            Box(Modifier.height(StageMetrics.FIELD_HEIGHT.dp).padding(horizontal = Dimens.EdgeMargin), Alignment.CenterStart) {
                Text(
                    text = stringResource(if (isSubPage) R.string.settings_back else R.string.settings_done),
                    style = StageText.Hint,
                    color = Color(colors.onSea),
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * From one page to the next: deeper comes from the right, back from the left. Only what is new
 * moves, sky, sea and band stay where they are.
 */
@Composable
internal fun PageTurn(page: Any, depth: Int, content: @Composable () -> Unit) {
    val last = remember { LastPage() }
    val turn = remember(page) { Animatable(if (last.depth == null) 0f else if (depth < last.depth!!) -1f else 1f) }
    SideEffect { last.depth = depth }
    LaunchedEffect(turn) { turn.animateTo(0f, spring(Spring.DampingRatioNoBouncy, TURN_STIFFNESS)) }
    Box(
        Modifier.fillMaxSize().graphicsLayer {
            translationX = (turn.value * TURN_WAY).dp.toPx()
            alpha = (1 - abs(turn.value)).coerceIn(0f, 1f)
        },
    ) { content() }
}

private class LastPage(var depth: Int? = null)

/** The strip of sky is as high as it is: the title is large anyway and stops growing at 150 %. */
@Composable
private fun TitleDensity(content: @Composable () -> Unit) {
    val full = LocalDensity.current
    val density = remember(full) { Density(full.density, full.fontScale.coerceAtMost(1.5f)) }
    CompositionLocalProvider(LocalDensity provides density, content = content)
}

private const val TURN_WAY = 40f
private const val TURN_STIFFNESS = 520f
