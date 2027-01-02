package io.github.skavos.calmlauncher.feature.page

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.skavos.calmlauncher.R
import io.github.skavos.calmlauncher.core.designsystem.Dimens
import io.github.skavos.calmlauncher.core.designsystem.LocalScenery
import io.github.skavos.calmlauncher.core.designsystem.Palette
import io.github.skavos.calmlauncher.core.designsystem.PressIndication

/** One row of a page: what it is, below it what is set, at the right what a tap does. */
@Composable
internal fun PageRow(
    title: String,
    modifier: Modifier = Modifier,
    value: String? = null,
    isEnabled: Boolean = true,
    valueLines: Int = 3,
    end: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.RowHeight)
            .padding(start = Dimens.EdgeMargin, end = Dimens.EdgeMargin, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isEnabled) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (value != null) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = valueLines,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        end()
    }
}

/** Leads somewhere ([leadsOn], with an arrow) or does what it says. */
@Composable
internal fun ActionRow(title: String, value: String?, onClick: () -> Unit, leadsOn: Boolean = false, valueLines: Int = 3) {
    PageRow(title, Modifier.clickable(role = Role.Button, onClick = onClick), value, valueLines = valueLines) {
        if (leadsOn) RowIcon(R.drawable.ic_chevron_right)
    }
}

@Composable
internal fun SwitchRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, value: String? = null) {
    PageRow(title, Modifier.toggleable(checked, role = Role.Switch, onValueChange = onCheckedChange), value) { Toggle(checked) }
}

/** Any number of many. */
@Composable
internal fun CheckRow(label: String, checked: Boolean, enabled: Boolean, onToggle: () -> Unit) {
    PageRow(
        title = label,
        modifier = Modifier.toggleable(checked, enabled = enabled, role = Role.Checkbox, onValueChange = { onToggle() }),
        isEnabled = enabled,
    ) { Ring(checked, enabled) }
}

/** One of many. */
@Composable
internal fun ChoiceRow(label: String, selected: Boolean, onSelect: () -> Unit) {
    PageRow(label, Modifier.selectable(selected, role = Role.RadioButton, onClick = onSelect)) {
        if (selected) RowIcon(R.drawable.ic_check, tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
internal fun RowIcon(@DrawableRes icon: Int, tint: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
}

/** A symbol that is a button of its own, 48 dp wide, its picture ending where the row ends. */
@Composable
internal fun RowButton(@DrawableRes icon: Int, description: String, onClick: () -> Unit, isEnabled: Boolean = true) {
    Box(
        Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(enabled = isEnabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        RowIcon(icon, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isEnabled) 1f else 0.3f))
    }
}

/** Explains once what a whole page is for. */
@Composable
internal fun Note(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = Dimens.EdgeMargin, vertical = 10.dp),
    )
}

internal fun LazyListScope.section(title: @Composable () -> String) {
    item { SectionTitle(title()) }
}

@Composable
internal fun SectionTitle(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = color,
        modifier = modifier
            .padding(start = Dimens.EdgeMargin, end = Dimens.EdgeMargin, top = 26.dp, bottom = 4.dp)
            .semantics { heading() },
    )
}

/** The one filled action of a page, in the colour of "Zurück zum Alltag". */
@Composable
internal fun MainAction(text: String, onClick: () -> Unit) {
    val ink = Color(Palette.INK)
    val surface = Color(LocalScenery.current.exit)
    Box(
        Modifier
            .padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp)
            .fillMaxWidth()
            .heightIn(min = 62.dp)
            .clip(RoundedCornerShape(20.dp))
            .drawBehind { drawRect(surface) }
            .clickable(remember { MutableInteractionSource() }, PressIndication(ink), role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.titleLarge, color = ink, textAlign = TextAlign.Center)
    }
}

/** On: the colour of the sun. Off: only the knob is bright. */
@Composable
private fun Toggle(isOn: Boolean) {
    val colors = LocalScenery.current
    val at by animateFloatAsState(if (isOn) 1f else 0f, spring(dampingRatio = 0.85f, stiffness = 650f), label = "toggle")
    Canvas(Modifier.size(width = 50.dp, height = 30.dp)) {
        val radius = size.height / 2
        drawRoundRect(
            color = lerp(Color(colors.onSeaMuted).copy(alpha = 0.3f), Color(colors.accent), at.coerceIn(0f, 1f)),
            cornerRadius = CornerRadius(radius),
        )
        drawCircle(
            color = lerp(Color(colors.onSea), Color(colors.sea), at.coerceIn(0f, 1f)),
            radius = radius - 3.5.dp.toPx(),
            center = Offset(radius + (size.width - 2 * radius) * at, radius),
        )
    }
}

@Composable
private fun Ring(isOn: Boolean, isEnabled: Boolean) {
    val colors = LocalScenery.current
    val fill = Color(if (isEnabled) colors.accent else colors.onSeaMuted).copy(alpha = if (isEnabled) 1f else 0.45f)
    Box(
        Modifier.size(28.dp).drawBehind {
            if (isOn) {
                drawCircle(fill)
            } else {
                val width = 1.75.dp.toPx()
                drawCircle(Color(colors.onSeaMuted).copy(alpha = if (isEnabled) 0.75f else 0.3f), size.minDimension / 2 - width, style = Stroke(width))
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        if (isOn) Icon(painterResource(R.drawable.ic_check), null, Modifier.size(22.dp), tint = Color(Palette.INK))
    }
}
