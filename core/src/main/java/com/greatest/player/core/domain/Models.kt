package com.greatest.player.core.domain

/** A channel parsed from a playlist, before it gets a database id. */
data class ChannelDraft(
    val name: String,
    val url: String,
    val tvgId: String? = null,
    val tvgName: String? = null,
    val logo: String? = null,
    val group: String? = null,
    val catchupSource: String? = null,
    val catchupDays: Int? = null,
)

/** A programme parsed from XMLTV EPG data, before storage. */
data class ProgrammeDraft(
    val tvgId: String,
    val start: Long,
    val stop: Long?,
    val title: String,
    val desc: String? = null,
)
