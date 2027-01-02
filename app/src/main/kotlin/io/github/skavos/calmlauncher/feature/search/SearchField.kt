package io.github.skavos.calmlauncher.feature.search

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.skavos.calmlauncher.R
import io.github.skavos.calmlauncher.core.designsystem.Dimens
import io.github.skavos.calmlauncher.core.designsystem.Scenery
import io.github.skavos.calmlauncher.core.designsystem.StageText
import io.github.skavos.calmlauncher.core.designsystem.PRESS_ALPHA
import io.github.skavos.calmlauncher.feature.stage.Place
import io.github.skavos.calmlauncher.feature.stage.StageMetrics
import io.github.skavos.calmlauncher.feature.stage.StageScene
import io.github.skavos.calmlauncher.feature.stage.pressable
import io.github.skavos.calmlauncher.feature.stage.rememberPressLight
import kotlin.math.abs

/**
 * One field for home and search: "Suchen" under the thumb at home, rising with the keyboard
 * and ready to type a moment later. The band behind it belongs to the sea.
 */
@Composable
internal fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onGo: () -> Unit,
    onOpen: () -> Unit,
    focusRequester: FocusRequester,
    scene: StageScene,
    colors: Scenery,
    modifier: Modifier = Modifier,
) {
    val stage = scene.stage
    val muted = Color(colors.onSeaMuted)
    val isSearching = stage.place == Place.Search
    val light = rememberPressLight()
    Box(
        modifier
            .fillMaxWidth()
            .height(StageMetrics.FIELD_HEIGHT.dp)
            .graphicsLayer {
                translationY = scene.fieldTop.dp.toPx()
                alpha = (1 - 2 * stage.gate.value).coerceIn(0f, 1f) * (1 - 2 * stage.page.value).coerceIn(0f, 1f) *
                    scene.menu.dim(FIELD, Int.MAX_VALUE)
            }
            .drawBehind {
                // The light fills the band down to the edge, also below the field itself.
                val height = scene.metrics.height - scene.metrics.fieldTop
                if (light.brightness > 0f) {
                    drawRect(Color.White, size = Size(size.width, height.dp.toPx()), alpha = PRESS_ALPHA * light.brightness)
                }
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = Dimens.EdgeMargin, end = 8.dp)
                .then(if (isSearching) Modifier else Modifier.clearAndSetSemantics { }),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = null,
                tint = muted,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(18.dp))
            // The hint lives inside the field's decoration so it belongs to the field for
            // TalkBack; as a sibling underneath, the field covered it and it was never read.
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = StageText.Typed.copy(color = Color(colors.onSea)),
                cursorBrush = SolidColor(Color(colors.accent)),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Go,
                ),
                keyboardActions = KeyboardActions(onGo = { onGo() }),
                decorationBox = { innerTextField ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) Hint(scene, muted)
                        innerTextField()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    // Never by itself, or the keyboard would greet one at home.
                    .focusProperties { canFocus = stage.place == Place.Search }
                    .focusRequester(focusRequester),
            )
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = {
                        onQueryChange("")
                        focusRequester.requestFocus()
                    },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.search_clear),
                        tint = muted,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
        if (stage.place == Place.Home) {
            // At home the whole band is one button, named like the text that is already drawn.
            val name = AnnotatedString(stringResource(R.string.home_search))
            Box(Modifier.fillMaxSize().pressable(light, onTap = onOpen).semantics { text = name })
        }
    }
}

/** "Suchen" becomes "App suchen oder rechnen" halfway, where the text is not to be seen. */
@Composable
private fun Hint(scene: StageScene, color: Color) {
    val pull = scene.stage.pull
    val isOpen by remember(pull) { derivedStateOf { pull.value > 0.5f } }
    Text(
        text = stringResource(if (isOpen) R.string.search_hint else R.string.home_search),
        style = StageText.Hint,
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.graphicsLayer { alpha = (abs(pull.value - 0.5f) * 5 - 0.5f).coerceIn(0f, 1f) },
    )
}

private const val FIELD = "field"
