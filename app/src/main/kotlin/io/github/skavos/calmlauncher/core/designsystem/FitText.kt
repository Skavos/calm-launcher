package io.github.skavos.calmlauncher.core.designsystem

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * As large as its width allows between [smallest] and [largest]. Only a name that is too long
 * even at [smallest] takes a second line; it is never cut without need.
 */
@Composable
fun FitText(
    text: AnnotatedString,
    style: TextStyle,
    largest: TextUnit,
    smallest: TextUnit,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer(cacheSize = 2)
    val density = LocalDensity.current
    BoxWithConstraints(modifier) {
        val width = constraints.maxWidth
        val size = remember(text, style, width, density, largest, smallest) {
            val wanted = measurer.measure(text, style.copy(fontSize = largest), maxLines = 1, softWrap = false).size.width
            // A hair less than calculated: glyph widths are rounded.
            val factor = if (wanted > width) width / wanted.toFloat() * 0.99f else 1f
            (largest.value * factor).sp
        }
        val fits = size.value >= smallest.value
        Text(
            text = text,
            style = style.copy(fontSize = if (fits) size else smallest, lineHeight = 1.16.em),
            color = color,
            maxLines = if (fits) 1 else 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
