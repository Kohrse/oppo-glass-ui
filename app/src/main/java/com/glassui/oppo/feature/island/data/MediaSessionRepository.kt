package com.glassui.oppo.feature.island.data

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.util.Log
import com.glassui.oppo.feature.island.domain.MediaRepository
import com.glassui.oppo.feature.island.domain.NowPlaying
import com.glassui.oppo.feature.island.domain.PlaybackAction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Reads the active media sessions through MediaSessionManager.
 *
 * Why this works without root: getActiveSessions() is allowed only for an app that has
 * an ENABLED NotificationListenerService. We pass that service's ComponentName as proof.
 * We never read notification contents; the listener is just the "key".
 *
 * All callbacks arrive on the main thread, so plain fields are safe here.
 */
class MediaSessionRepository(context: Context) : MediaRepository {

    private val manager = context.getSystemService(MediaSessionManager::class.java)

    private val _nowPlaying = MutableStateFlow<NowPlaying?>(null)
    override val nowPlaying: StateFlow<NowPlaying?> = _nowPlaying.asStateFlow()

    private var controller: MediaController? = null

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { list ->
        onSessions(list.orEmpty())
    }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
        override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
        override fun onSessionDestroyed() {
            controller?.unregisterCallback(this)
            controller = null
            publish()
        }
    }

    /** Called by MediaListenerService.onListenerConnected(). */
    fun attach(listener: ComponentName) {
        detach()
        try {
            manager.addOnActiveSessionsChangedListener(sessionsListener, listener)
            onSessions(manager.getActiveSessions(listener))
        } catch (e: SecurityException) {
            Log.w(TAG, "Notification access not granted yet", e)
        }
    }

    /** Called by MediaListenerService.onListenerDisconnected(). */
    fun detach() {
        runCatching { manager.removeOnActiveSessionsChangedListener(sessionsListener) }
        controller?.unregisterCallback(controllerCallback)
        controller = null
        _nowPlaying.value = null
    }

    override fun perform(action: PlaybackAction) {
        val controls = controller?.transportControls ?: return
        when (action) {
            PlaybackAction.PLAY -> controls.play()
            PlaybackAction.PAUSE -> controls.pause()
            PlaybackAction.NEXT -> controls.skipToNext()
            PlaybackAction.PREVIOUS -> controls.skipToPrevious()
        }
    }

    private fun onSessions(list: List<MediaController>) {
        val chosen = pickController(list)
        if (chosen?.sessionToken != controller?.sessionToken) {
            controller?.unregisterCallback(controllerCallback)
            controller = chosen
            chosen?.registerCallback(controllerCallback)
        }
        publish()
    }

    /** Spotify first. Optionally fall back to any player so you can test with other apps. */
    private fun pickController(list: List<MediaController>): MediaController? {
        list.firstOrNull { it.packageName == SPOTIFY_PACKAGE }?.let { return it }
        if (!FALLBACK_TO_ANY_PLAYER) return null
        return list.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: list.firstOrNull()
    }

    private fun publish() {
        val c = controller
        val metadata = c?.metadata
        val state = c?.playbackState
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)

        // Early returns (instead of one boolean) so the compiler can smart-cast to non-null.
        if (c == null || metadata == null || state == null || title.isNullOrBlank()) {
            _nowPlaying.value = null
            return
        }
        if (state.state == PlaybackState.STATE_NONE || state.state == PlaybackState.STATE_STOPPED) {
            _nowPlaying.value = null
            return
        }

        _nowPlaying.value = NowPlaying(
            packageName = c.packageName,
            title = title,
            artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty(),
            artwork = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON),
            isPlaying = state.state == PlaybackState.STATE_PLAYING,
            positionMs = state.position,
            positionUpdatedAtMs = state.lastPositionUpdateTime.takeIf { it > 0 } ?: SystemClock.elapsedRealtime(),
            playbackSpeed = state.playbackSpeed,
            durationMs = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION),
            canSkipNext = (state.actions and PlaybackState.ACTION_SKIP_TO_NEXT) != 0L,
            canSkipPrevious = (state.actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS) != 0L,
        )
    }

    private companion object {
        const val TAG = "MediaSessionRepo"
        const val SPOTIFY_PACKAGE = "com.spotify.music"
        const val FALLBACK_TO_ANY_PLAYER = true
    }
}
