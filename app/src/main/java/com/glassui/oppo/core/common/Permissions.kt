package com.glassui.oppo.core.common

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.glassui.oppo.feature.island.service.MediaListenerService

/** Snapshot of the special permissions Glass Island needs. */
data class PermissionSnapshot(
    val overlay: Boolean,
    val notificationAccess: Boolean,
    val postNotifications: Boolean,
) {
    /** Overlay + notification access are mandatory. POST_NOTIFICATIONS is only cosmetic. */
    val islandReady: Boolean get() = overlay && notificationAccess

    companion object {
        fun read(context: Context) = PermissionSnapshot(
            overlay = Settings.canDrawOverlays(context),
            notificationAccess = NotificationManagerCompat
                .getEnabledListenerPackages(context).contains(context.packageName),
            postNotifications = Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(
                    context, Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED,
        )
    }
}

/** Intents that open the right system settings screens. No extra permissions needed. */
object SettingsIntents {

    fun overlay(context: Context) = Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}")
    )

    /** Prefers the per-app detail page; falls back to the generic list on OEM ROMs. */
    fun notificationAccess(context: Context): Intent {
        val component = ComponentName(context, MediaListenerService::class.java)
        return Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
            .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component.flattenToString())
    }

    fun notificationAccessFallback() = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)

    fun appInfo(context: Context) = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:${context.packageName}")
    )

    fun batteryOptimization() = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
}

/** Starts an intent and never crashes if the OEM removed the target screen. */
fun Context.startSettingsSafely(primary: Intent, fallback: Intent? = null) {
    val ok = runCatching { startActivity(primary) }.isSuccess
    if (!ok && fallback != null) runCatching { startActivity(fallback) }
}
