package com.glassui.oppo.feature.island.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class TransportKind { PLAY, PAUSE, NEXT, PREVIOUS }

/**
 * Round-less transport button with icons drawn on a Canvas. Drawing them ourselves
 * avoids pulling in the large material-icons-extended dependency for four glyphs.
 */
@Composable
fun TransportButton(
    kind: TransportKind,
    color: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 22.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.84f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pressScale",
    )
    Box(
        modifier = modifier
            .size(48.dp) // comfortable touch target
            .scale(scale)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(iconSize).alpha(if (enabled) 1f else 0.35f)) {
            drawTransport(kind, color)
        }
    }
}

private fun DrawScope.drawTransport(kind: TransportKind, color: Color) {
    val w = size.width
    val h = size.height
    val round = Stroke(width = w * 0.10f, join = StrokeJoin.Round)

    fun triangle(x1: Float, x2: Float): Path = Path().apply {
        moveTo(x1 * w, h * 0.10f); lineTo(x2 * w, h * 0.5f); lineTo(x1 * w, h * 0.90f); close()
    }

    when (kind) {
        TransportKind.PLAY -> triangle(0.20f, 0.90f).let {
            drawPath(it, color); drawPath(it, color, style = round)
        }
        TransportKind.PAUSE -> {
            val bar = Size(w * 0.26f, h * 0.84f)
            val r = CornerRadius(w * 0.07f)
            drawRoundRect(color, Offset(w * 0.14f, h * 0.08f), bar, r)
            drawRoundRect(color, Offset(w * 0.60f, h * 0.08f), bar, r)
        }
        TransportKind.NEXT -> {
            triangle(0.06f, 0.70f).let { drawPath(it, color); drawPath(it, color, style = round) }
            drawRoundRect(color, Offset(w * 0.78f, h * 0.10f), Size(w * 0.14f, h * 0.80f), CornerRadius(w * 0.05f))
        }
        TransportKind.PREVIOUS -> {
            val mirrored = Path().apply {
                moveTo(0.94f * w, h * 0.10f); lineTo(0.30f * w, h * 0.5f); lineTo(0.94f * w, h * 0.90f); close()
            }
            drawPath(mirrored, color); drawPath(mirrored, color, style = round)
            drawRoundRect(color, Offset(w * 0.08f, h * 0.10f), Size(w * 0.14f, h * 0.80f), CornerRadius(w * 0.05f))
        }
    }
}
