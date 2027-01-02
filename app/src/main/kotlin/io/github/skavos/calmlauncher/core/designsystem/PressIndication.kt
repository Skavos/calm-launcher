package io.github.skavos.calmlauncher.core.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import kotlinx.coroutines.launch

/** Rows answer everywhere like the favourites: lit at once, dark again softly. No ripple. */
data class PressIndication(private val color: Color = Color.White) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = PressNode(interactionSource, color)
}

private class PressNode(private val source: InteractionSource, private val color: Color) : Modifier.Node(), DrawModifierNode {
    private val light = Animatable(0f)

    override fun onAttach() {
        coroutineScope.launch {
            source.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> launch { light.snapTo(1f) }
                    is PressInteraction.Release, is PressInteraction.Cancel -> launch { light.animateTo(0f, tween(FADE_MILLIS)) }
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        if (light.value > 0f) drawRect(color, alpha = PRESS_ALPHA * light.value)
    }
}

internal const val PRESS_ALPHA = 0.13f
private const val FADE_MILLIS = 220
