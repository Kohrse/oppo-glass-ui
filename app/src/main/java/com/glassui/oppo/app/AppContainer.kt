package com.glassui.oppo.app

import android.content.Context
import com.glassui.oppo.core.settings.SettingsRepository
import com.glassui.oppo.feature.island.data.MediaSessionRepository
import com.glassui.oppo.feature.island.domain.MediaRepository
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Manual dependency injection: one place that creates and owns long-lived objects.
 * Services and Activities ask for what they need. No framework (Hilt) required, and
 * when we split into Gradle modules this class stays in :app and wires them together.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val settingsRepository = SettingsRepository(appContext)

    /** Concrete type is kept because MediaListenerService must call attach()/detach(). */
    val mediaSessionRepository = MediaSessionRepository(appContext)

    /** What the rest of the app sees: the domain interface only. */
    val mediaRepository: MediaRepository get() = mediaSessionRepository

    /** True while IslandService is alive. Written by the service, read by the UI. */
    val islandRunning = MutableStateFlow(false)
}
