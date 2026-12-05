package com.glassui.oppo.feature.island.domain

import android.graphics.Bitmap

/**
 * What the island needs to know about the current track.
 * (Bitmap is an Android type; accepted here as a pragmatic choice. If this layer
 * ever moves to a pure-Kotlin module, swap it for a ByteArray or an interface.)
 */
data class NowPlaying(
    val packageName: String,
    val title: String,
    val artist: String,
    val artwork: Bitmap?,
    val isPlaying: Boolean,
    val positionMs: Long,
    /** SystemClock.elapsedRealtime() at the moment positionMs was reported. */
    val positionUpdatedAtMs: Long,
    val playbackSpeed: Float,
    val durationMs: Long,
    val canSkipNext: Boolean,
    val canSkipPrevious: Boolean,
) {
    /** Android reports position only on changes, so we extrapolate while playing. */
    fun positionAt(elapsedRealtimeMs: Long): Long {
        val base = positionMs.coerceAtLeast(0L)
        if (!isPlaying) return base
        val advanced = ((elapsedRealtimeMs - positionUpdatedAtMs) * playbackSpeed).toLong()
        val result = base + advanced
        return if (durationMs > 0) result.coerceIn(0L, durationMs) else result.coerceAtLeast(0L)
    }
}

enum class PlaybackAction { PLAY, PAUSE, NEXT, PREVIOUS }
