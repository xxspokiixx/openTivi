package com.greatest.player.core.epg

import com.greatest.player.core.data.db.EpgEntity
import com.greatest.player.core.data.db.GreatestDatabase
import com.greatest.player.core.data.network.PlaylistFetcher
import com.greatest.player.core.data.network.XtreamEpgParser
import com.greatest.player.core.domain.ProgrammeDraft
import com.greatest.player.core.guide.GuideSettings
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** Imports an external XMLTV source into the existing EPG table (Fase 3). */
@Singleton
class EpgImporter @Inject constructor(
    private val database: GreatestDatabase,
    private val fetcher: PlaylistFetcher,
) {
    suspend fun import(
        source: EpgSource,
        settings: GuideSettings,
        fallbackPlaylistId: Long?,
    ): Result<Int> = runCatching {
        val playlistId = source.assignedPlaylistId ?: fallbackPlaylistId
            ?: error("EPG source has no assigned playlist")
        // Parsing reads the response stream, so it must stay on IO just like syncEpg.
        val drafts = withContext(Dispatchers.IO) {
            fetcher.fetchBytes(source.url).use { XtreamEpgParser.parse(it) }
        }
        val entities = prepare(drafts, settings, playlistId)
        database.withTransaction {
            if (source.priority <= 0) database.epgDao().deleteForPlaylist(playlistId)
            database.epgDao().insertAll(entities)
        }
        entities.size
    }

    companion object {
        /** Pure mapping so offset, retention and assignment can be tested without network. */
        fun prepare(
            drafts: List<ProgrammeDraft>,
            settings: GuideSettings,
            playlistId: Long,
        ): List<EpgEntity> {
            val shiftMs = settings.offsetMinutes * 60_000L
            val cutoff = System.currentTimeMillis() - settings.pastDays * 86_400_000L
            return drafts.mapNotNull { draft ->
                val start = draft.start + shiftMs
                val stop = (draft.stop ?: draft.start) + shiftMs
                if (stop < cutoff) {
                    null
                } else {
                    EpgEntity(
                        playlistId = playlistId,
                        tvgId = draft.tvgId,
                        start = start,
                        stop = stop,
                        title = draft.title,
                        desc = draft.desc,
                    )
                }
            }
        }
    }
}
