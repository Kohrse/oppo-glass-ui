package com.glassui.oppo.feature.settings.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.glassui.oppo.core.common.PermissionSnapshot
import com.glassui.oppo.core.common.SettingsIntents
import com.glassui.oppo.core.common.startSettingsSafely
import com.glassui.oppo.core.settings.ThemeMode
import com.glassui.oppo.feature.island.service.IslandService
import kotlin.math.roundToInt

/** MVP home screen: onboarding (permissions) + island toggle + appearance + ColorOS guide. */
@Composable
fun HomeScreen(viewModel: HomeViewModel) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()
    val running by viewModel.islandRunning.collectAsState()

    // Special permissions are granted on OTHER screens, so re-check whenever we come back.
    var perms by remember { mutableStateOf(PermissionSnapshot.read(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { perms = PermissionSnapshot.read(context) }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { perms = PermissionSnapshot.read(context) }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .systemBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("OPPO Glass UI", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

            Card("1. Permissions") {
                PermissionRow(
                    title = "Display over other apps",
                    description = "Lets the island float above other apps. Nothing else.",
                    granted = perms.overlay,
                    onClick = { context.startSettingsSafely(SettingsIntents.overlay(context)) },
                )
                PermissionRow(
                    title = "Notification access",
                    description = "Required by Android to read media sessions (Spotify). " +
                        "This app never reads or stores your notification text.",
                    granted = perms.notificationAccess,
                    onClick = {
                        context.startSettingsSafely(
                            SettingsIntents.notificationAccess(context),
                            SettingsIntents.notificationAccessFallback(),
                        )
                    },
                )
                if (Build.VERSION.SDK_INT >= 33) {
                    PermissionRow(
                        title = "Show service notification (optional)",
                        description = "Shows the small 'Glass Island is running' notification with a Stop button.",
                        granted = perms.postNotifications,
                        onClick = { notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                    )
                }
            }

            Card("2. Glass Island") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Enable island", fontWeight = FontWeight.SemiBold)
                        Text(
                            if (perms.islandReady) "Play a song in Spotify to see it."
                            else "Grant the two required permissions first.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Switch(
                        checked = running,
                        enabled = perms.islandReady,
                        onCheckedChange = { on ->
                            if (on) IslandService.start(context) else IslandService.stop(context)
                        },
                    )
                }
            }

            Card("3. Appearance") {
                Text("Theme", fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { viewModel.update { it.copy(themeMode = mode) } },
                            label = { Text(mode.name.lowercase().replaceFirstChar { c -> c.uppercase() }) },
                        )
                    }
                }
                SliderRow("Glass opacity", settings.glassOpacity, 0.35f..0.95f, { "${(it * 100).roundToInt()}%" }) { v ->
                    viewModel.update { it.copy(glassOpacity = v) }
                }
                SliderRow("Vertical offset", settings.topOffsetDp.toFloat(), -10f..30f, { "${it.roundToInt()} dp" }) { v ->
                    viewModel.update { it.copy(topOffsetDp = v.roundToInt()) }
                }
                SwitchRow("Tint from album art", null, settings.tintFromArtwork) { on ->
                    viewModel.update { it.copy(tintFromArtwork = on) }
                }
                SwitchRow(
                    "Backdrop blur (experimental)",
                    "May show square blur corners, and many devices disable it. Try it and tell me what you see.",
                    settings.backdropBlur,
                ) { on -> viewModel.update { it.copy(backdropBlur = on) } }
            }

            Card("4. Keep it alive on ColorOS") {
                Text(
                    "ColorOS aggressively stops background apps. For a reliable island:\n" +
                        "• Allow background activity / unrestricted battery for this app.\n" +
                        "• Enable auto-launch (Auto-start) for this app.\n" +
                        "• Lock the app card in the Recents screen.\n" +
                        "Menu names vary slightly between ColorOS versions.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        context.startSettingsSafely(SettingsIntents.appInfo(context))
                    }) { Text("App info") }
                    OutlinedButton(onClick = {
                        context.startSettingsSafely(SettingsIntents.batteryOptimization(), SettingsIntents.appInfo(context))
                    }) { Text("Battery") }
                }
            }
        }
    }
}

@Composable
private fun Card(title: String, content: @Composable () -> Unit) {
    Surface(shape = RoundedCornerShape(24.dp), tonalElevation = 2.dp) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun PermissionRow(title: String, description: String, granted: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(description, style = MaterialTheme.typography.bodySmall)
        }
        if (granted) Text("Granted ✓", color = MaterialTheme.colorScheme.primary)
        else Button(onClick = onClick) { Text("Grant") }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** Keeps the thumb position in local state while dragging; writes to DataStore once, on release. */
@Composable
private fun SliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    format: (Float) -> String,
    onCommit: (Float) -> Unit,
) {
    var local by remember(value) { mutableFloatStateOf(value) }
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontWeight = FontWeight.SemiBold)
            Text(format(local))
        }
        Slider(value = local, onValueChange = { local = it }, valueRange = range, onValueChangeFinished = { onCommit(local) })
    }
}
