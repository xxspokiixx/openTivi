package com.greatest.player.core.vod

/** Metadata gathered from IMDb's public suggestion endpoint and/or OMDb. */
data class ImdbMetadata(
    val imdbId: String? = null,
    val poster: String? = null,
    val cast: String? = null,
    val plot: String? = null,
    val director: String? = null,
    val rating: Float? = null,
    val year: String? = null,
)
