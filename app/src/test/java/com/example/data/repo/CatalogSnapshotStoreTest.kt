package com.example.data.repo

import com.example.data.db.ChannelEntity
import com.example.data.db.ChannelGroupEntity
import com.example.data.db.MovieCategoryEntity
import com.example.data.db.MovieEntity
import com.example.data.db.PlaylistEntity
import com.example.data.db.SeriesCategoryEntity
import com.example.data.db.SeriesEntity
import com.example.data.db.TvgSourceEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CatalogSnapshotStoreTest {
  @Test
  fun writeAndReadRoundTripsAllEntities() {
    val file = File.createTempFile("catalog-snapshot-test", ".bin")
    file.delete()
    try {
      val snapshot = CatalogSnapshot(
        playlists = listOf(
          PlaylistEntity(
            id = 3, name = "Mi Hogar", url = "mihogar://live", playlistType = "MIHOGAR",
            channelCount = 2, position = 1,
          ),
        ),
        groups = listOf(
          ChannelGroupEntity(id = 5, playlistId = 3, name = "XuGar en vivo", customName = null, positionInPlaylist = 2),
        ),
        channels = listOf(
          ChannelEntity(
            id = 11, playlistId = 3, groupId = 5, xcId = 77, name = "Canal", customName = "Mi Canal",
            url = "https://example/stream.m3u8", logo = "https://example/logo.png", tvgId = "tvg1",
            tvgChNo = 4, watchTimeSeconds = 42, isFavorite = true, isBlocked = false, userTvgId = "u1",
          ),
          ChannelEntity(id = 12, playlistId = 3, groupId = 5, name = "Otro", url = "titan://x", isVisible = false),
        ),
        epgSources = listOf(
          TvgSourceEntity(id = 2, playlistId = 3, name = "EPG", url = "https://epg/xml"),
          TvgSourceEntity(id = 4, playlistId = null, name = "Global", url = "https://epg/global"),
        ),
        movieCategories = listOf(MovieCategoryEntity(id = 7, playlistId = 3, xcId = "c1", name = "Acción")),
        movies = listOf(
          MovieEntity(
            id = 21, playlistId = 3, categoryId = 7, xcId = 99, name = "Dune", url = "https://movie",
            image = "img", plot = "plot", rating = 8.1, trailerUrl = "tr", durationMs = 120000,
          ),
        ),
        seriesCategories = listOf(SeriesCategoryEntity(id = 8, playlistId = 3, xcId = "s1", name = "Drama")),
        series = listOf(
          SeriesEntity(
            id = 31, playlistId = 3, categoryId = 8, xcId = 55, name = "Show", image = "i",
            rating = 7.5, lastEpisodeId = 9,
          ),
        ),
      )
      assertTrue(CatalogSnapshotStore.write(file, snapshot))
      assertEquals(snapshot, CatalogSnapshotStore.read(file))
    } finally {
      file.delete()
    }
  }

  @Test
  fun corruptOrMissingFileReturnsNull() {
    val missing = File(System.getProperty("java.io.tmpdir"), "missing-catalog-snapshot-${System.nanoTime()}.bin")
    assertNull(CatalogSnapshotStore.read(missing))
    val corrupt = File.createTempFile("catalog-snapshot-corrupt", ".bin")
    try {
      corrupt.writeBytes(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8))
      assertNull(CatalogSnapshotStore.read(corrupt))
    } finally {
      corrupt.delete()
    }
  }
}
