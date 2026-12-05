package com.glassui.oppo.feature.island.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

// Integer frequencies make the loop seamless (abs(sin(pi*x)) has period 1).
private val Frequencies = floatArrayOf(1f, 2f, 1f, 3f)
private val Offsets = floatArrayOf(0f, 0.25f, 0.55f, 0.8f)

/**
 * Decorative equaliser. NOT real audio analysis: reading Spotify's audio would need the
 * RECORD_AUDIO permission, which conflicts with this app's privacy rules.
 * Animates only while playing, so it costs nothing when paused.
 */
@Composable
fun AudioBars(playing: Boolean, color: Color, modifier: Modifier = Modifier) {
    val phase = remember { Animatable(0f) }
    LaunchedEffect(playing) {
        if (playing) {
            while (true) {
                phase.animateTo(phase.value + 1f, tween(1600, easing = LinearEasing))
            }
        }
    }
    val level by animateFloatAsState(if (playing) 1f else 0f, tween(450), label = "barsLevel")

    Canvas(modifier.size(width = 22.dp, height = 16.dp)) {
        val count = Frequencies.size
        val barW = size.width / (count + (count - 1) * 0.55f)
        val gap = barW * 0.55f
        for (i in 0 until count) {
            val wave = abs(sin(PI.toFloat() * (phase.value * Frequencies[i] + Offsets[i])))
            val active = 0.25f + 0.75f * wave
            val fraction = IDLE + (active - IDLE) * level
            val h = size.height * fraction
            drawRoundRect(
                color = color,
                topLeft = Offset(i * (barW + gap), (size.height - h) / 2f),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f),
            )
        }
    }
}

private const val IDLE = 0.22f
