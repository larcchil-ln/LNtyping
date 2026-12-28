package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import kotlinx.coroutines.launch

private val PressSpring = spring<Float>(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)

/** Default feedback for every plain clickable: a soft shrink and a faint tint, draw phase only. */
object SmoothIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = Node(interactionSource)
    override fun equals(other: Any?) = other === this
    override fun hashCode() = 1

    private class Node(private val source: InteractionSource) : Modifier.Node(), DrawModifierNode {
        private val press = Animatable(0f)

        override fun onAttach() {
            coroutineScope.launch {
                source.interactions.collect { event ->
                    val target = when (event) {
                        is PressInteraction.Press -> 1f
                        is PressInteraction.Release, is PressInteraction.Cancel -> 0f
                        else -> null
                    } ?: return@collect
                    launch { press.animateTo(target, PressSpring) { invalidateDraw() } }
                }
            }
        }

        override fun ContentDrawScope.draw() {
            val p = press.value
            scale(1f - 0.035f * p) {
                this@draw.drawContent()
                if (p > 0f) drawRect(Color.Gray.copy(alpha = (0.10f * p).coerceIn(0f, 1f)))
            }
        }
    }
}

/** Same shrink for Material buttons, chips and FAB. It only watches touches, never consumes them. */
fun Modifier.pressScale(): Modifier = composed {
    var down by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (down) 0.93f else 1f, PressSpring, label = "press")
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                down = true
                waitForUpOrCancellation(PointerEventPass.Initial)
                down = false
            }
        }
}
