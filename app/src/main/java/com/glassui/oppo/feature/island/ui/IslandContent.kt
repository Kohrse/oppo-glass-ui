package com.glassui.oppo.feature.island.ui

import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassui.oppo.core.glass.GlassSurface
import com.glassui.oppo.core.glass.dominantTint
import com.glassui.oppo.core.settings.GlassSettings
import com.glassui.oppo.core.settings.ThemeMode
import com.glassui.oppo.feature.island.domain.NowPlaying
import com.glassui.oppo.feature.island.domain.PlaybackAction
import kotlinx.coroutines.delay

/** Sizes shared by the Compose UI and by OverlayController (which sizes the window). */
object IslandDimens {
    val CollapsedWidth = 124.dp   // narrow on purpose: it hugs the punch-hole
    val CollapsedHeight = 34.dp
    val ExpandedWidth = 340.dp
    val ExpandedHeight = 184.dp
    val CollapsedCorner = 17.dp
    val ExpandedCorner = 32.dp
}

/**
 * Root composable of the overlay. Stateless: everything comes in as parameters and
 * every user action goes out as a callback (unidirectional data flow).
 */
@Composable
fun IslandRoot(
    nowPlaying: NowPlaying?,
    settings: GlassSettings,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onAction: (PlaybackAction) -> Unit,
) {
    if (nowPlaying == null) return

    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val textPrimary = if (dark) Color.White else Color(0xFF16161A)
    val textSecondary = textPrimary.copy(alpha = 0.68f)
    val tint = rememberArtworkTint(nowPlaying.artwork, settings.tintFromArtwork)
    val accent = if (tint.isSpecified) lerp(tint, if (dark) Color.White else Color.Black, 0.35f) else textPrimary

    // One spring for all three dimensions keeps width, height and corner radius in sync.
    val spec = spring<Dp>(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
    val width by animateDpAsState(if (expanded) IslandDimens.ExpandedWidth else IslandDimens.CollapsedWidth, spec, label = "w")
    val height by animateDpAsState(if (expanded) IslandDimens.ExpandedHeight else IslandDimens.CollapsedHeight, spec, label = "h")
    val corner by animateDpAsState(if (expanded) IslandDimens.ExpandedCorner else IslandDimens.CollapsedCorner, spec, label = "r")
    val bodyAlpha by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = tween(durationMillis = if (expanded) 260 else 110, delayMillis = if (expanded) 90 else 0),
        label = "bodyAlpha",
    )

    Box(contentAlignment = Alignment.TopCenter) {
        GlassSurface(
            modifier = Modifier.size(width, height),
            shape = RoundedCornerShape(corner),
            dark = dark,
            opacity = settings.glassOpacity,
            tint = tint,
        ) {
            if (expanded || bodyAlpha > 0f) {
                ExpandedBody(
                    nowPlaying = nowPlaying,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    accent = accent,
                    onAction = onAction,
                    modifier = Modifier
                        .padding(top = IslandDimens.CollapsedHeight)
                        .graphicsLayer { alpha = bodyAlpha },
                )
            }
            // Header is drawn last so it stays tappable on top of the body.
            Header(
                nowPlaying = nowPlaying,
                accent = accent,
                fallback = tint,
                miniArtAlpha = { 1f - bodyAlpha },
                onClick = onToggleExpanded,
            )
        }
    }
}

/** The collapsed pill AND the top strip of the expanded card: art left, bars right. */
@Composable
private fun Header(
    nowPlaying: NowPlaying,
    accent: Color,
    fallback: Color,
    miniArtAlpha: () -> Float,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IslandDimens.CollapsedHeight)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // The empty middle is where the camera punch-hole sits.
        Artwork(
            bitmap = nowPlaying.artwork,
            fallback = fallback,
            corner = 7.dp,
            modifier = Modifier.size(22.dp).graphicsLayer { alpha = miniArtAlpha() },
        )
        AudioBars(playing = nowPlaying.isPlaying, color = accent)
    }
}

@Composable
private fun ExpandedBody(
    nowPlaying: NowPlaying,
    textPrimary: Color,
    textSecondary: Color,
    accent: Color,
    onAction: (PlaybackAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    // requiredWidth: the body keeps its final layout while the card is still growing,
    // so text never re-wraps mid-animation (the card just reveals it).
    Column(
        modifier = modifier
            .requiredWidth(IslandDimens.ExpandedWidth)
            .padding(horizontal = 20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Artwork(nowPlaying.artwork, accent, 14.dp, Modifier.size(56.dp))
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = nowPlaying.title,
                    color = textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = nowPlaying.artist,
                    color = textSecondary,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        ProgressSection(nowPlaying, accent, textSecondary)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TransportButton(TransportKind.PREVIOUS, textPrimary, nowPlaying.canSkipPrevious, { onAction(PlaybackAction.PREVIOUS) })
            Spacer(Modifier.size(14.dp))
            TransportButton(
                kind = if (nowPlaying.isPlaying) TransportKind.PAUSE else TransportKind.PLAY,
                color = textPrimary,
                enabled = true,
                onClick = { onAction(if (nowPlaying.isPlaying) PlaybackAction.PAUSE else PlaybackAction.PLAY) },
                iconSize = 28.dp,
            )
            Spacer(Modifier.size(14.dp))
            TransportButton(TransportKind.NEXT, textPrimary, nowPlaying.canSkipNext, { onAction(PlaybackAction.NEXT) })
        }
    }
}

@Composable
private fun ProgressSection(nowPlaying: NowPlaying, fill: Color, labelColor: Color) {
    var position by remember { mutableLongStateOf(nowPlaying.positionAt(SystemClock.elapsedRealtime())) }

    // Re-sync when the system reports a new position; tick locally while playing.
    LaunchedEffect(nowPlaying.positionMs, nowPlaying.positionUpdatedAtMs, nowPlaying.isPlaying, nowPlaying.durationMs) {
        while (true) {
            position = nowPlaying.positionAt(SystemClock.elapsedRealtime())
            if (!nowPlaying.isPlaying) break
            delay(250)
        }
    }

    val target = if (nowPlaying.durationMs > 0) position.toFloat() / nowPlaying.durationMs else 0f
    val fraction by animateFloatAsState(target.coerceIn(0f, 1f), tween(250, easing = LinearEasing), label = "progress")

    Box(
        Modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(labelColor.copy(alpha = 0.25f))
    ) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(fill))
    }
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(formatTime(position), color = labelColor, fontSize = 11.sp)
        Text(if (nowPlaying.durationMs > 0) formatTime(nowPlaying.durationMs) else "--:--", color = labelColor, fontSize = 11.sp)
    }
}

@Composable
private fun Artwork(bitmap: Bitmap?, fallback: Color, corner: Dp, modifier: Modifier) {
    val shape = RoundedCornerShape(corner)
    val image = remember(bitmap) { bitmap?.asImageBitmap() }
    if (image != null) {
        Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier.clip(shape))
    } else {
        Box(modifier.clip(shape).background(fallback.copy(alpha = 0.35f)))
    }
}

/** Computes the artwork tint off the main thread and re-computes only when the art changes. */
@Composable
private fun rememberArtworkTint(artwork: Bitmap?, enabled: Boolean): Color {
    val tint by produceState(Color.Unspecified, artwork, enabled) {
        value = if (enabled && artwork != null) artwork.dominantTint() else Color.Unspecified
    }
    return tint
}

private fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}
