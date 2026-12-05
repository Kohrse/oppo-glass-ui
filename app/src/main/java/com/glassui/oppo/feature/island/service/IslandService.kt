package com.glassui.oppo.feature.island.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.glassui.oppo.R
import com.glassui.oppo.app.appContainer
import com.glassui.oppo.feature.island.overlay.OverlayController
import com.glassui.oppo.feature.settings.ui.MainActivity

/**
 * Foreground service that owns the overlay window.
 *
 * Why a foreground service? Android 8+ kills plain background services, and ColorOS is
 * even stricter. A foreground service (with its ongoing notification) is the supported
 * way to keep a process alive for a long-running, user-visible feature.
 */
class IslandService : Service() {

    private var controller: OverlayController? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        // Must happen within a few seconds of startForegroundService(), so do it first.
        createChannel()
        startForeground(
            NOTIFICATION_ID,
            buildNotification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
        )

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (controller == null) {
            controller = OverlayController(
                context = this,
                mediaRepository = appContainer.mediaRepository,
                settingsRepository = appContainer.settingsRepository,
            ).also { it.show() }
            appContainer.islandRunning.value = true
        }
        return START_STICKY
    }

    override fun onDestroy() {
        controller?.hide()
        controller = null
        appContainer.islandRunning.value = false
        super.onDestroy()
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.channel_island_name),
            NotificationManager.IMPORTANCE_LOW, // silent, no heads-up
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getService(
            this, 1,
            Intent(this, IslandService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_glass)
            .setContentTitle(getString(R.string.island_notification_title))
            .setContentText(getString(R.string.island_notification_text))
            .setContentIntent(open)
            .addAction(0, getString(R.string.action_stop), stop)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "glass_island_status"
        private const val NOTIFICATION_ID = 1001
        private const val ACTION_STOP = "com.glassui.oppo.action.STOP_ISLAND"

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, IslandService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, IslandService::class.java))
        }
    }
}
