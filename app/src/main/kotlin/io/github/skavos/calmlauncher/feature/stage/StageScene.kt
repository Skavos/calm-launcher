package io.github.skavos.calmlauncher.feature.stage

import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import io.github.skavos.calmlauncher.core.designsystem.Scenery
import io.github.skavos.calmlauncher.core.motion.mix
import io.github.skavos.calmlauncher.core.motion.progress

/** Live height of the keyboard in dp, and the height it is heading for. Read [height] only while drawing. */
@Stable
class Keyboard(private val now: () -> Float, private val goal: () -> Float) {
    val height: Float get() = now()
    val target: Float get() = goal()

    companion object {
        val None = Keyboard({ 0f }, { 0f })
    }
}

/**
 * Turns the springs of [StageState] into places on the screen. All properties are live: read
 * them only while drawing or in graphics layers, never in composition, so that a movement
 * neither recomposes nor lays out anything.
 */
@Stable
class StageScene(
    val stage: StageState,
    val menu: HoldMenuState,
    val metrics: StageMetrics,
    val keyboard: Keyboard,
    /** 0 = breathed out, 1 = breathed in. */
    private val breath: () -> Float = { 0f },
) {
    val horizon: Float
        get() = metrics.horizon(
            pull = stage.pull.value,
            gate = stage.gate.value,
            menu = stage.menu.value,
            needed = menu.neededHorizon,
            page = stage.page.value,
            raise = stage.raise.value,
            tug = stage.tugY.value,
        )

    /** 0 = large clock, 1 = small in the corner. */
    val clockShrink: Float get() = maxOf(stage.pull.value, 1.5f * stage.gate.value).coerceIn(0f, 1f)

    /** Top edge of the field: the same element at home and above the keyboard, and the band "Fertig" of a page. */
    val fieldTop: Float
        get() = metrics.fieldTop - metrics.lift(keyboard.height) + FIELD_EXIT * stage.gate.value

    /** The band "Zurück zum Alltag" is there early in the movement: the way out never waits. */
    val exitTop: Float get() = mix(metrics.height, metrics.exitTop, progress(stage.gate.value, 0f, EXIT_ARRIVES))

    val breathLevel: Float get() = breath()

    private companion object {
        const val FIELD_EXIT = 110f
    }
}

internal const val EXIT_ARRIVES = 0.42f

/**
 * [Scenery] as light: brighter towards the horizon and around the sun, deeper towards the bottom.
 * The brushes stay the same while something moves; drawing only shifts them.
 */
@Stable
class StageLight(val colors: Scenery, density: Float) {
    val skyPx = SKY_DP * density
    val seaPx = SEA_DP * density
    val sunPx = SUN * density
    val skyLow = Brush.verticalGradient(listOf(Color(colors.skyLow).copy(alpha = 0f), Color(colors.skyLow)), startY = 0f, endY = skyPx)
    val seaLow = Brush.verticalGradient(listOf(Color(colors.seaLow).copy(alpha = 0f), Color(colors.seaLow)), startY = 0f, endY = seaPx)
    val glow = Brush.radialGradient(
        0f to Color(colors.sun).copy(alpha = 0.5f),
        1 / GLOW to Color(colors.sun).copy(alpha = 0.24f),
        0.55f to Color(colors.sun).copy(alpha = 0.08f),
        1f to Color(colors.sun).copy(alpha = 0f),
        center = Offset.Zero,
        radius = sunPx * GLOW,
    )

    internal companion object {
        const val SKY_DP = 380f
        const val SEA_DP = 520f
        const val GLOW = 2.7f
    }
}

/** Sky with its sun. Drawn first, so that the sea covers whatever sinks below the horizon. */
internal fun DrawScope.drawSky(scene: StageScene, light: StageLight, alpha: Float = 1f) {
    val m = scene.metrics
    val colors = light.colors
    val gate = scene.stage.gate.value
    val page = scene.stage.page.value
    val breath = scene.breathLevel
    val horizon = scene.horizon
    val breathing = lerp(Color(colors.exhaled), Color(colors.inhaled), breath)
    val bottom = (horizon + 1).dp.toPx().coerceAtLeast(0f)
    clipRect(bottom = bottom) {
        drawRect(color = lerp(Color(colors.sky), breathing, gate.coerceIn(0f, 1f)), size = Size(size.width, bottom), alpha = alpha)
        translate(top = bottom - light.skyPx) {
            drawRect(light.skyLow, size = Size(size.width, light.skyPx), alpha = alpha * (1 - 0.5f * gate.coerceIn(0f, 1f)))
        }
        val small = SUN * m.skyScale
        val radius = mix(small, SUN_PAUSE * m.gateScale, gate)
        val atHome = mix(m.homeHorizon, NOON * m.skyScale, colors.sunHeight) + scene.stage.tugY.value * 0.5f
        val low = mix(atHome, m.pageHorizon + small + 8, page)
        val y = mix(low, m.gateHorizon + mix(70f, -112f, breath) * m.gateScale, gate)
        val center = Offset(mix(m.width - 24, m.width * 0.682f, gate).dp.toPx(), y.dp.toPx())
        translate(center.x, center.y) {
            scale(radius / SUN, pivot = Offset.Zero) { drawCircle(light.glow, radius = light.sunPx * StageLight.GLOW, center = Offset.Zero, alpha = alpha) }
        }
        if (y - radius < horizon) drawCircle(color = Color(colors.sun), radius = radius.dp.toPx(), center = center, alpha = alpha)
    }
}

/** Sea, the field's band, the line that shortens during focus and the way out of the pause. */
internal fun DrawScope.drawSea(scene: StageScene, light: StageLight, focusLeft: Float?, alpha: Float = 1f) {
    fun band(top: Float, color: Long) {
        val y = top.dp.toPx()
        if (y < size.height) drawRect(Color(color), Offset(0f, y), Size(size.width, size.height - y), alpha = alpha)
    }
    val colors = light.colors
    val horizon = scene.horizon
    band(horizon, colors.sea)
    translate(top = horizon.dp.toPx()) { drawRect(light.seaLow, size = Size(size.width, light.seaPx), alpha = alpha) }
    val below = horizon.dp.toPx() + light.seaPx
    if (below < size.height) drawRect(Color(colors.seaLow), Offset(0f, below), Size(size.width, size.height - below), alpha = alpha)
    band(maxOf(scene.fieldTop, horizon), colors.deep)
    band(scene.exitTop, colors.exit)
    if (focusLeft != null) {
        val visible = 1 - scene.stage.page.value.coerceIn(0f, 1f)
        drawRect(
            color = Color(FOCUS_LINE),
            topLeft = Offset(0f, horizon.dp.toPx()),
            size = Size(size.width * focusLeft, 4.dp.toPx()),
            alpha = alpha * visible,
        )
    }
}

internal fun Modifier.sky(scene: StageScene, light: StageLight) = drawBehind { drawSky(scene, light) }

internal fun Modifier.sea(scene: StageScene, light: StageLight, focusLeft: Float?) = drawBehind { drawSea(scene, light, focusLeft) }

/** Without animations the new picture fades in over its own sky and sea instead of travelling there. */
internal fun Modifier.fadeAfterCut(scene: StageScene, light: StageLight, focusLeft: Float?) = drawWithContent {
    drawContent()
    val cut = scene.stage.cut.value
    if (cut > 0.004f) {
        drawSky(scene, light, cut)
        drawSea(scene, light, focusLeft, cut)
    }
}

/** While the long-press menu is open, TalkBack finds only the menu. */
internal fun Modifier.silentBehind(menu: HoldMenuState) = if (menu.isOpen) clearAndSetSemantics { } else this

/**
 * Keeps a layer composed and measured but neither placed, drawn, touchable nor readable by
 * TalkBack while it is not [isShown]: opening it then costs no more than a draw.
 */
internal fun Modifier.parked(isShown: () -> Boolean) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width, placeable.height) { if (isShown()) placeable.place(0, 0) }
}

private const val SUN = 52f
private const val SUN_PAUSE = 96f
private const val NOON = 104f
private const val FOCUS_LINE = 0xFFFFF1C4
