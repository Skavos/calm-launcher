package io.github.skavos.calmlauncher.core.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

/** Entries of long-press menus: a step below a home row (22 sp), clearly above body text. */
object MenuText {
    val Primary = TextStyle(fontSize = 20.sp, lineHeight = 26.sp)
    val Secondary = TextStyle(fontSize = 18.sp, lineHeight = 24.sp)
}

/**
 * Long-press menu that always opens **above** its row: the pressed app stays visible, and
 * the last entry sits right above the thumb. Put the most used entries last. Only if there is
 * no room above (never on the home screen) it falls back to below.
 */
@Composable
fun MenuAbove(expanded: Boolean, onDismissRequest: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    if (!expanded) return
    val density = LocalDensity.current
    val provider = with(density) { AbovePosition(gap = 4.dp.roundToPx(), margin = Dimens.EdgeMargin.roundToPx()) }
    Popup(
        popupPositionProvider = provider,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            shadowElevation = 3.dp,
        ) {
            Column(
                modifier = Modifier
                    .width(IntrinsicSize.Max)
                    .widthIn(min = 200.dp, max = 320.dp)
                    .padding(vertical = 8.dp),
                content = content,
            )
        }
    }
}

/** One entry of a long-press menu; [primary] for apps, muted for the rarer actions. */
@Composable
fun MenuEntry(text: String, primary: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    DropdownMenuItem(
        text = {
            Text(
                text = text,
                style = if (primary) MenuText.Primary else MenuText.Secondary,
                color = if (primary) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.heightIn(min = 52.dp),
    )
}

private class AbovePosition(private val gap: Int, private val margin: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val x = (anchorBounds.left + margin)
            .coerceAtMost(windowSize.width - popupContentSize.width - margin)
            .coerceAtLeast(0)
        val above = anchorBounds.top - gap - popupContentSize.height
        val y = if (above >= 0) {
            above
        } else {
            (anchorBounds.bottom + gap).coerceAtMost(windowSize.height - popupContentSize.height).coerceAtLeast(0)
        }
        return IntOffset(x, y)
    }
}
