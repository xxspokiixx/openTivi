package com.greatest.player.core.domain

/** One catalog item from an Xtream panel (movie or series), before storage. */
data class VodDraft(
    val id: Long,
    val title: String,
    val kind: String,
    val year: String? = null,
    val icon: String? = null,
    val rating: Float? = null,
    val categoryId: String? = null,
    val container: String? = null,
    val plot: String? = null,
    val cast: String? = null,
    val director: String? = null,
    val genre: String? = null,
    val backdrops: List<String> = emptyList(),
)
