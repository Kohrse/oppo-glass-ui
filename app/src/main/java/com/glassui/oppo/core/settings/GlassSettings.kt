package com.glassui.oppo.core.settings

enum class ThemeMode { SYSTEM, DARK, LIGHT }

/**
 * Appearance settings shared by every module (Island now, Keyboard later).
 * Contains NO user content, only visual preferences.
 */
data class GlassSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Opacity of the glass base layer. Lower = more see-through but less legible. */
    val glassOpacity: Float = 0.72f,
    /** Tint the glass with the dominant colour of the album artwork. */
    val tintFromArtwork: Boolean = true,
    /** Manual vertical nudge of the island, to line it up with the camera punch-hole. */
    val topOffsetDp: Int = 0,
    /** Experimental: ask the system to blur whatever is behind the island window. */
    val backdropBlur: Boolean = false,
)
