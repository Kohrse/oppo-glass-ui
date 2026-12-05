package com.glassui.oppo.feature.island.service

import android.content.ComponentName
import android.service.notification.NotificationListenerService
import com.glassui.oppo.app.appContainer

/**
 * PRIVACY NOTE: this service intentionally does NOT override onNotificationPosted() or
 * onNotificationRemoved(). It never sees or stores notification text. Its only job is to
 * be an "enabled listener" so Android lets us query media sessions.
 *
 * The system binds it automatically (even after the app process died) once the user
 * grants Notification access.
 */
class MediaListenerService : NotificationListenerService() {

    private val component get() = ComponentName(this, MediaListenerService::class.java)

    override fun onListenerConnected() {
        appContainer.mediaSessionRepository.attach(component)
    }

    override fun onListenerDisconnected() {
        appContainer.mediaSessionRepository.detach()
        // ColorOS (like other OEMs) sometimes unbinds listeners; ask to be reconnected.
        requestRebind(component)
    }
}
