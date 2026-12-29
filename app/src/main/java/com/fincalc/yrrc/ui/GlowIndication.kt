// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.fincalc.yrrc.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.max

/**
 * Brilho ao toque no estilo da calculadora da Samsung: nasce no ponto do dedo com um núcleo
 * quase branco, abre um halo translúcido na cor do tema até preencher a tecla, acende um aro fino
 * na borda e um halo leve por fora, e depois esmaece.
 */
class GlowIndication(private val color: Color, private val shape: Shape) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = GlowNode(interactionSource, color, shape)
    override fun equals(other: Any?) = other is GlowIndication && other.color == color && other.shape == shape
    override fun hashCode() = 31 * color.hashCode() + shape.hashCode()
}

private class GlowNode(
    private val source: InteractionSource,
    private val color: Color,
    private val shape: Shape,
) : Modifier.Node(), DrawModifierNode {
    private val glow = Animatable(0f)
    private val spread = Animatable(0f)
    private var center = Offset.Unspecified

    override fun onAttach() {
        coroutineScope.launch {
            source.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> {
                        center = interaction.pressPosition
                        launch {
                            spread.snapTo(0f)
                            spread.animateTo(1f, tween(280, easing = FastOutSlowInEasing))
                        }
                        launch { glow.animateTo(1f, tween(90, easing = FastOutSlowInEasing)) }
                    }
                    is PressInteraction.Release, is PressInteraction.Cancel -> launch {
                        if (glow.value < 1f) glow.animateTo(1f, tween(70))
                        glow.animateTo(0f, tween(420, easing = LinearOutSlowInEasing))
                    }
                }
                invalidateDraw()
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val g = glow.value
        if (g <= 0.002f) return
        val outline = shape.createOutline(size, layoutDirection, this)
        val path = Path().apply { addOutline(outline) }
        val c = if (center.isSpecified) center else Offset(size.width / 2, size.height / 2)
        val far = max(
            max(hypot(c.x, c.y), hypot(size.width - c.x, c.y)),
            max(hypot(c.x, size.height - c.y), hypot(size.width - c.x, size.height - c.y)),
        )
        val r = (far * (0.30f + 0.70f * spread.value)).coerceAtLeast(1f)
        val core = lerp(Color.White, color, 0.25f)
        clipPath(path) {
            drawCircle(
                brush = Brush.radialGradient(
                    0f to core.copy(alpha = 0.85f * g),
                    0.10f to core.copy(alpha = 0.55f * g),
                    0.35f to color.copy(alpha = 0.32f * g),
                    1f to color.copy(alpha = 0.14f * g),
                    center = c,
                    radius = r,
                ),
                radius = r,
                center = c,
            )
        }
        // halo por fora, em camadas que somem
        val halo = floatArrayOf(14f, 10f, 6f)
        val haloAlpha = floatArrayOf(0.035f, 0.06f, 0.09f)
        for (k in halo.indices) {
            drawOutline(outline, color.copy(alpha = haloAlpha[k] * g), style = Stroke(width = halo[k] * density))
        }
        // aro fino e luminoso
        drawOutline(outline, lerp(color, Color.White, 0.2f).copy(alpha = 0.75f * g), style = Stroke(width = 1.4f * density))
    }
}
