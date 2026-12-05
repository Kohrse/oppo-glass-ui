package com.glassui.oppo.core.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

/**
 * The reusable "liquid glass" look. Shared by Island, Keyboard and Control Center.
 *
 * Android cannot refract the pixels of other apps, so we fake the material with layers:
 *  1. translucent base colour (optionally tinted by album art),
 *  2. a top-down specular sheen (light catching the upper edge),
 *  3. a gradient rim that is bright on two corners, like a bevelled glass edge.
 *
 * The caller decides the size and shape, so this works for a pill and for a keycap.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape,
    dark: Boolean,
    opacity: Float,
    tint: Color = Color.Unspecified,
    content: @Composable BoxScope.() -> Unit,
) {
    val base = if (dark) Color(0xFF0C0C10) else Color(0xFFF6F6FA)
    val body = if (tint.isSpecified) lerp(base, tint, if (dark) 0.30f else 0.24f) else base

    val sheen = Brush.verticalGradient(
        0f to Color.White.copy(alpha = if (dark) 0.14f else 0.60f),
        0.5f to Color.Transparent,
    )
    val rim = if (dark) {
        Brush.linearGradient(listOf(Color.White.copy(0.60f), Color.White.copy(0.06f), Color.White.copy(0.30f)))
    } else {
        Brush.linearGradient(listOf(Color.White.copy(0.95f), Color(0x14000000), Color.White.copy(0.70f)))
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(body.copy(alpha = opacity.coerceIn(0f, 1f)))
            .background(sheen)
            .border(1.dp, rim, shape),
        content = content,
    )
}
