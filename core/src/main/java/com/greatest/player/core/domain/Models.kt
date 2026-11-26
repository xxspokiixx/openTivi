package com.greatest.player.core.domain

/** A channel parsed from a playlist, before it gets a database id. */
data class ChannelDraft(
    val name: String,
    val url: String,
    val tvgId: String? = null,
    val tvgName: String? = null,
    val logo: String? = null,
    val group: String? = null,
)
