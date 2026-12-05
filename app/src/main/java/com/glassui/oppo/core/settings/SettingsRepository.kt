package com.glassui.oppo.core.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.glassDataStore: DataStore<Preferences> by preferencesDataStore(name = "glass_settings")

private object Keys {
    val theme = stringPreferencesKey("theme_mode")
    val opacity = floatPreferencesKey("glass_opacity")
    val tint = booleanPreferencesKey("tint_from_artwork")
    val topOffset = intPreferencesKey("top_offset_dp")
    val blur = booleanPreferencesKey("backdrop_blur")
}

/** Single source of truth for appearance settings, persisted with Jetpack DataStore. */
class SettingsRepository(context: Context) {

    private val store = context.applicationContext.glassDataStore

    val settings: Flow<GlassSettings> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it.toSettings() }

    /** Read-modify-write in one atomic transaction. */
    suspend fun update(transform: (GlassSettings) -> GlassSettings) {
        store.edit { prefs -> prefs.write(transform(prefs.toSettings())) }
    }

    private fun Preferences.toSettings(): GlassSettings {
        val d = GlassSettings()
        return GlassSettings(
            themeMode = ThemeMode.entries.firstOrNull { it.name == this[Keys.theme] } ?: d.themeMode,
            glassOpacity = this[Keys.opacity] ?: d.glassOpacity,
            tintFromArtwork = this[Keys.tint] ?: d.tintFromArtwork,
            topOffsetDp = this[Keys.topOffset] ?: d.topOffsetDp,
            backdropBlur = this[Keys.blur] ?: d.backdropBlur,
        )
    }

    private fun MutablePreferences.write(s: GlassSettings) {
        this[Keys.theme] = s.themeMode.name
        this[Keys.opacity] = s.glassOpacity
        this[Keys.tint] = s.tintFromArtwork
        this[Keys.topOffset] = s.topOffsetDp
        this[Keys.blur] = s.backdropBlur
    }
}
