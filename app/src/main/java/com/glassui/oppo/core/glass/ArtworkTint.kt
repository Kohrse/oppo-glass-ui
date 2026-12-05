package com.glassui.oppo.core.glass

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Cheap dominant colour: shrinking a bitmap to 1x1 with filtering averages every pixel.
 * Saturation is boosted and brightness clamped so the tint always looks "glassy".
 * Runs off the main thread. Returns Unspecified on any failure.
 */
suspend fun Bitmap.dominantTint(): Color = withContext(Dispatchers.Default) {
    runCatching {
        val pixel = Bitmap.createScaledBitmap(this@dominantTint, 1, 1, true).getPixel(0, 0)
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(pixel, hsv)
        hsv[1] = (hsv[1] * 1.25f).coerceIn(0f, 1f)
        hsv[2] = hsv[2].coerceIn(0.45f, 0.95f)
        Color(android.graphics.Color.HSVToColor(hsv))
    }.getOrDefault(Color.Unspecified)
}
