package com.greatest.player.core.player

/** How the video is fitted into the player surface. */
enum class AspectMode { FIT, FILL, ZOOM, ORIGINAL }

/** A selectable audio, subtitle or video stream exposed by the active engine. */
enum class TrackKind { AUDIO, SUBTITLE, VIDEO }

data class PlayerTrack(
    val id: Int,
    val type: TrackKind,
    val label: String,
    val selected: Boolean,
)
