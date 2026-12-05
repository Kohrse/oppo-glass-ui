package com.glassui.oppo.feature.island.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import com.glassui.oppo.core.common.ComposeHostOwner
import com.glassui.oppo.core.settings.GlassSettings
import com.glassui.oppo.core.settings.SettingsRepository
import com.glassui.oppo.feature.island.domain.MediaRepository
import com.glassui.oppo.feature.island.domain.PlaybackAction
import com.glassui.oppo.feature.island.ui.IslandDimens
import com.glassui.oppo.feature.island.ui.IslandRoot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Owns the floating window: adds/removes it via WindowManager, positions it near the
 * camera cut-out, and resizes it when the island expands or collapses.
 *
 * Window sizing strategy (important for smooth animation AND for not blocking touches):
 *  - COLLAPSED: window = WRAP_CONTENT, so it is exactly the size of the small pill.
 *    Touches anywhere else go straight to the app underneath.
 *  - EXPANDED: window is enlarged to the full card size *before* Compose animates, and
 *    shrunk back *after* the collapse animation ends. Compose animates inside a stable
 *    window instead of the system re-laying-out a window on every frame.
 */
class OverlayController(
    private val context: Context,
    private val mediaRepository: MediaRepository,
    private val settingsRepository: SettingsRepository,
) {
    private val windowManager = context.getSystemService(WindowManager::class.java)
    private val density = context.resources.displayMetrics.density
    private val handler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val hostOwner = ComposeHostOwner()

    private var view: ComposeView? = null
    private var params: WindowManager.LayoutParams? = null
    private var latestSettings = GlassSettings()

    /** Compose state: changing it recomposes the island. */
    private var expanded by mutableStateOf(false)

    private val autoCollapse = Runnable { requestExpanded(false) }
    private val shrinkWindow = Runnable { resizeWindow(expandedSize = false) }

    fun show() {
        hostOwner.start()
        scope.launch {
            settingsRepository.settings.collect {
                latestSettings = it
                applyLayout()
            }
        }
        // The window only exists while there is something to show.
        scope.launch {
            mediaRepository.nowPlaying.map { it != null }.distinctUntilChanged().collect { hasMedia ->
                if (hasMedia) attachWindow() else detachWindow()
            }
        }
    }

    fun hide() {
        handler.removeCallbacksAndMessages(null)
        scope.cancel()
        detachWindow()
        hostOwner.stop()
    }

    // ---- window lifecycle -------------------------------------------------------------

    private fun attachWindow() {
        if (view != null) return
        val composeView = ComposeView(context).apply {
            hostOwner.attachTo(this)
            setContent {
                val nowPlaying by mediaRepository.nowPlaying.collectAsState()
                val settings by settingsRepository.settings.collectAsState(initial = latestSettings)
                IslandRoot(
                    nowPlaying = nowPlaying,
                    settings = settings,
                    expanded = expanded,
                    onToggleExpanded = { requestExpanded(!expanded) },
                    onAction = { onAction(it) },
                )
            }
        }
        val layoutParams = baseLayoutParams()
        runCatching { windowManager.addView(composeView, layoutParams) }
            .onSuccess {
                view = composeView
                params = layoutParams
            }
    }

    private fun detachWindow() {
        handler.removeCallbacks(autoCollapse)
        handler.removeCallbacks(shrinkWindow)
        expanded = false
        view?.let { runCatching { windowManager.removeViewImmediate(it) } }
        view = null
        params = null
    }

    @Suppress("DEPRECATION")
    private fun baseLayoutParams() = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        // Overlay type for normal (non-system) apps. Requires "Display over other apps".
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or      // never steal keyboard focus
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or // outside touches pass through
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        // Allow drawing into the camera cut-out area.
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        title = "GlassIsland"
        y = computeTopY()
        applyBlur(this)
    }

    // ---- layout -----------------------------------------------------------------------

    private fun dp(value: Int) = (value * density).toInt()

    /** Centres the collapsed pill on the punch-hole if Android reports it, plus user nudge. */
    private fun computeTopY(): Int {
        val pillHeightPx = (IslandDimens.CollapsedHeight.value * density).toInt()
        val cutoutRect = runCatching {
            windowManager.currentWindowMetrics.windowInsets.displayCutout?.boundingRectTop
        }.getOrNull()
        val base = if (cutoutRect != null && !cutoutRect.isEmpty) {
            cutoutRect.centerY() - pillHeightPx / 2
        } else {
            dp(2)
        }
        return (base + dp(latestSettings.topOffsetDp)).coerceAtLeast(0)
    }

    @Suppress("DEPRECATION")
    private fun applyBlur(lp: WindowManager.LayoutParams) {
        if (latestSettings.backdropBlur && windowManager.isCrossWindowBlurEnabled) {
            lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            lp.blurBehindRadius = dp(24)
        } else {
            lp.flags = lp.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
            lp.blurBehindRadius = 0
        }
    }

    private fun applyLayout() {
        val v = view ?: return
        val lp = params ?: return
        lp.y = computeTopY()
        applyBlur(lp)
        runCatching { windowManager.updateViewLayout(v, lp) }
    }

    private fun resizeWindow(expandedSize: Boolean) {
        val v = view ?: return
        val lp = params ?: return
        if (expandedSize) {
            lp.width = (IslandDimens.ExpandedWidth.value * density).toInt()
            lp.height = (IslandDimens.ExpandedHeight.value * density).toInt()
        } else {
            lp.width = WindowManager.LayoutParams.WRAP_CONTENT
            lp.height = WindowManager.LayoutParams.WRAP_CONTENT
        }
        runCatching { windowManager.updateViewLayout(v, lp) }
    }

    // ---- interaction ------------------------------------------------------------------

    private fun requestExpanded(value: Boolean) {
        if (view == null) return
        handler.removeCallbacks(autoCollapse)
        handler.removeCallbacks(shrinkWindow)
        if (value) {
            resizeWindow(expandedSize = true)   // 1. make room
            expanded = true                     // 2. animate into it
            handler.postDelayed(autoCollapse, AUTO_COLLAPSE_MS)
        } else {
            expanded = false                    // 1. animate out
            handler.postDelayed(shrinkWindow, SHRINK_DELAY_MS) // 2. release the space
        }
    }

    private fun onAction(action: PlaybackAction) {
        mediaRepository.perform(action)
        // The user is interacting: restart the idle timer.
        handler.removeCallbacks(autoCollapse)
        handler.postDelayed(autoCollapse, AUTO_COLLAPSE_MS)
    }

    private companion object {
        const val AUTO_COLLAPSE_MS = 7_000L
        const val SHRINK_DELAY_MS = 450L
    }
}
