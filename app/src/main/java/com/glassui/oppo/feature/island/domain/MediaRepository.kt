package com.glassui.oppo.feature.island.domain

import kotlinx.coroutines.flow.StateFlow

/**
 * The contract the UI/overlay depends on. They never see MediaSession APIs, which
 * keeps them testable (fake repository) and the data layer replaceable.
 */
interface MediaRepository {
    /** Null when nothing relevant is playing. */
    val nowPlaying: StateFlow<NowPlaying?>

    fun perform(action: PlaybackAction)
}
