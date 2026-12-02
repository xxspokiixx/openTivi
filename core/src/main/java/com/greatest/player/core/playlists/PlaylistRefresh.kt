package com.greatest.player.core.playlists

import com.greatest.player.core.data.db.ChannelEntity
import com.greatest.player.core.domain.ChannelDraft

/** Pure rebuild logic for playlist refreshes (S4 v0.2). */
object PlaylistRefresh {

    /**
     * Rebuilds channel rows from fresh drafts, reusing the database id and favorite
     * flag of channels whose URL is still present, so refreshes never lose favorites.
     */
    fun mergeChannels(
        playlistId: Long,
        existing: List<ChannelEntity>,
        drafts: List<ChannelDraft>,
    ): List<ChannelEntity> {
        val byUrl = existing.associateBy { it.url }
        return drafts.map { draft ->
            val old = byUrl[draft.url]
            ChannelEntity(
                id = old?.id ?: 0L,
                playlistId = playlistId,
                name = draft.name,
                url = draft.url,
                logo = draft.logo,
                groupName = draft.group,
                tvgId = draft.tvgId,
                isFavorite = old?.isFavorite ?: false,
                catchupSource = draft.catchupSource,
                catchupDays = draft.catchupDays,
            )
        }
    }
}
