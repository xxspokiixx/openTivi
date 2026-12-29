package com.example

import com.example.data.db.ChannelEntity
import com.example.data.db.ChannelGroupEntity
import com.example.data.db.PlaylistEntity
import com.example.ui.GroupSelection
import com.example.ui.MainSection
import com.example.ui.TvPlayerScreenState
import com.example.ui.TvUiSessionState
import com.example.ui.zappingChannels
import org.junit.Assert.assertEquals
import org.junit.Test

class ZappingSectionScopeTest {
  private val playlists = listOf(
    PlaylistEntity(id = 1, name = "TV", url = "http://xtream"),
    PlaylistEntity(id = 2, name = "Mi Hogar", url = "mihogar://live", playlistType = "MIHOGAR"),
  )
  private val groups = listOf(
    ChannelGroupEntity(id = 10, playlistId = 1, name = "CANALES 24/7"),
    ChannelGroupEntity(id = 20, playlistId = 2, name = "XuGar en vivo"),
    ChannelGroupEntity(id = 21, playlistId = 2, name = "Deportes"),
  )
  private val channels = listOf(
    ChannelEntity(id = 100, playlistId = 1, groupId = 10, name = "TV 1", url = "http://x/1", positionInPlaylist = 0),
    ChannelEntity(id = 101, playlistId = 1, groupId = 10, name = "TV 2", url = "http://x/2", positionInPlaylist = 1),
    ChannelEntity(id = 200, playlistId = 2, groupId = 20, name = "XG 1", url = "titan://a", positionInPlaylist = 0),
    ChannelEntity(id = 201, playlistId = 2, groupId = 20, name = "XG 2", url = "titan://b", positionInPlaylist = 1),
    ChannelEntity(id = 202, playlistId = 2, groupId = 21, name = "Dep 1", url = "titan://c", positionInPlaylist = 2),
  )

  @Test fun `tv guide zapping never includes xugar tv channels`() {
    val state = TvPlayerScreenState(
      playlists = playlists, groups = groups, channels = channels,
      session = TvUiSessionState(section = MainSection.TV, groupSelection = GroupSelection.CustomOrPlaylistGroup(10)),
    )
    assertEquals(listOf(100L, 101L), state.zappingChannels().map { it.id })
  }

  @Test fun `xugar tv zapping stays inside the selected category`() {
    val state = TvPlayerScreenState(
      playlists = playlists, groups = groups, channels = channels,
      session = TvUiSessionState(section = MainSection.MIHOGAR, groupSelection = GroupSelection.CustomOrPlaylistGroup(21)),
    )
    assertEquals(listOf(202L), state.zappingChannels().map { it.id })
  }

  @Test fun `xugar tv zapping never mixes tv channels when a tv category id is stale`() {
    val state = TvPlayerScreenState(
      playlists = playlists, groups = groups, channels = channels,
      session = TvUiSessionState(section = MainSection.MIHOGAR, groupSelection = GroupSelection.CustomOrPlaylistGroup(10)),
    )
    assertEquals(setOf(200L, 201L, 202L), state.zappingChannels().map { it.id }.toSet())
  }
}
