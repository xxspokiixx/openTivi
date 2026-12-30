package com.example.data.repo

import android.content.Context
import com.example.data.db.ChannelEntity
import com.example.data.db.ChannelGroupEntity
import com.example.data.db.MovieCategoryEntity
import com.example.data.db.MovieEntity
import com.example.data.db.PlaylistEntity
import com.example.data.db.SeriesCategoryEntity
import com.example.data.db.SeriesEntity
import com.example.data.db.TvgSourceEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File

/** Last loaded catalog/channels kept on disk so the next launch can paint the guide immediately. */
data class CatalogSnapshot(
  val playlists: List<PlaylistEntity> = emptyList(),
  val groups: List<ChannelGroupEntity> = emptyList(),
  val channels: List<ChannelEntity> = emptyList(),
  val epgSources: List<TvgSourceEntity> = emptyList(),
  val movieCategories: List<MovieCategoryEntity> = emptyList(),
  val movies: List<MovieEntity> = emptyList(),
  val seriesCategories: List<SeriesCategoryEntity> = emptyList(),
  val series: List<SeriesEntity> = emptyList(),
)

/** Compact binary snapshot of the light catalog projections (no EPG window). */
object CatalogSnapshotStore {
  private const val MAGIC = 0x43415431 // "CAT1"
  private const val VERSION = 1
  private const val FILE_NAME = "catalog-snapshot.bin"
  private const val MAX_ROWS = 500_000
  private const val MAX_STRING_BYTES = 8 * 1024 * 1024

  fun file(context: Context): File = File(context.filesDir, FILE_NAME)

  fun read(context: Context): CatalogSnapshot? = read(file(context))

  fun read(file: File): CatalogSnapshot? {
    if (!file.exists() || file.length() == 0L) return null
    return runCatching {
      DataInputStream(BufferedInputStream(file.inputStream())).use { inp ->
        if (inp.readInt() != MAGIC) return@use null
        if (inp.readInt() != VERSION) return@use null
        val playlists = ArrayList<PlaylistEntity>().also { list ->
          repeat(inp.readSize()) { list.add(readPlaylist(inp)) }
        }
        val groups = ArrayList<ChannelGroupEntity>().also { list ->
          repeat(inp.readSize()) { list.add(readGroup(inp)) }
        }
        val channels = ArrayList<ChannelEntity>().also { list ->
          repeat(inp.readSize()) { list.add(readChannel(inp)) }
        }
        val epgSources = ArrayList<TvgSourceEntity>().also { list ->
          repeat(inp.readSize()) { list.add(readEpgSource(inp)) }
        }
        val movieCategories = ArrayList<MovieCategoryEntity>().also { list ->
          repeat(inp.readSize()) { list.add(readMovieCategory(inp)) }
        }
        val movies = ArrayList<MovieEntity>().also { list ->
          repeat(inp.readSize()) { list.add(readMovie(inp)) }
        }
        val seriesCategories = ArrayList<SeriesCategoryEntity>().also { list ->
          repeat(inp.readSize()) { list.add(readSeriesCategory(inp)) }
        }
        val series = ArrayList<SeriesEntity>().also { list ->
          repeat(inp.readSize()) { list.add(readSeries(inp)) }
        }
        CatalogSnapshot(
          playlists = playlists,
          groups = groups,
          channels = channels,
          epgSources = epgSources,
          movieCategories = movieCategories,
          movies = movies,
          seriesCategories = seriesCategories,
          series = series,
        )
      }
    }.getOrNull()
  }

  fun write(context: Context, snapshot: CatalogSnapshot): Boolean = write(file(context), snapshot)

  fun write(file: File, snapshot: CatalogSnapshot): Boolean = runCatching {
    file.parentFile?.mkdirs()
    val tmp = File(file.parentFile, "${file.name}.tmp")
    DataOutputStream(BufferedOutputStream(tmp.outputStream())).use { out ->
      out.writeInt(MAGIC)
      out.writeInt(VERSION)
      out.writeInt(snapshot.playlists.size)
      snapshot.playlists.forEach { writePlaylist(out, it) }
      out.writeInt(snapshot.groups.size)
      snapshot.groups.forEach { writeGroup(out, it) }
      out.writeInt(snapshot.channels.size)
      snapshot.channels.forEach { writeChannel(out, it) }
      out.writeInt(snapshot.epgSources.size)
      snapshot.epgSources.forEach { writeEpgSource(out, it) }
      out.writeInt(snapshot.movieCategories.size)
      snapshot.movieCategories.forEach { writeMovieCategory(out, it) }
      out.writeInt(snapshot.movies.size)
      snapshot.movies.forEach { writeMovie(out, it) }
      out.writeInt(snapshot.seriesCategories.size)
      snapshot.seriesCategories.forEach { writeSeriesCategory(out, it) }
      out.writeInt(snapshot.series.size)
      snapshot.series.forEach { writeSeries(out, it) }
    }
    if (file.exists()) file.delete()
    if (!tmp.renameTo(file)) {
      tmp.copyTo(file, overwrite = true)
      tmp.delete()
    }
    true
  }.getOrDefault(false)

  private fun DataInputStream.readSize(): Int = readInt().coerceIn(0, MAX_ROWS)

  private fun DataOutputStream.writeStr(value: String?) {
    if (value == null) {
      writeInt(-1)
      return
    }
    val bytes = value.toByteArray(Charsets.UTF_8)
    writeInt(bytes.size)
    write(bytes)
  }

  private fun DataInputStream.readStr(): String? {
    val size = readInt()
    if (size < 0) return null
    require(size <= MAX_STRING_BYTES) { "string too large" }
    val bytes = ByteArray(size)
    readFully(bytes)
    return String(bytes, Charsets.UTF_8)
  }

  private fun writePlaylist(out: DataOutputStream, p: PlaylistEntity) = with(out) {
    writeLong(p.id); writeStr(p.name); writeStr(p.url); writeStr(p.playlistType)
    writeStr(p.xtreamServer); writeStr(p.xtreamUsername); writeStr(p.xtreamPassword)
    writeBoolean(p.isVodOnly); writeBoolean(p.isEnabled); writeBoolean(p.includeTvChannels)
    writeBoolean(p.includeVod); writeStr(p.tvgUrl); writeInt(p.tvgShiftHours)
    writeStr(p.userAgent); writeInt(p.channelCount); writeInt(p.movieCount); writeInt(p.seriesCount)
    writeLong(p.lastUpdateTime); writeBoolean(p.lastUpdateSuccess); writeInt(p.position)
  }

  private fun readPlaylist(inp: DataInputStream): PlaylistEntity = with(inp) {
    PlaylistEntity(
      id = readLong(), name = readStr().orEmpty(), url = readStr().orEmpty(),
      playlistType = readStr() ?: "M3U", xtreamServer = readStr().orEmpty(),
      xtreamUsername = readStr().orEmpty(), xtreamPassword = readStr().orEmpty(),
      isVodOnly = readBoolean(), isEnabled = readBoolean(), includeTvChannels = readBoolean(),
      includeVod = readBoolean(), tvgUrl = readStr().orEmpty(), tvgShiftHours = readInt(),
      userAgent = readStr().orEmpty(), channelCount = readInt(), movieCount = readInt(),
      seriesCount = readInt(), lastUpdateTime = readLong(), lastUpdateSuccess = readBoolean(),
      position = readInt(),
    )
  }

  private fun writeGroup(out: DataOutputStream, g: ChannelGroupEntity) = with(out) {
    writeLong(g.id); writeLong(g.playlistId); writeStr(g.name); writeStr(g.customName)
    writeBoolean(g.isCustom); writeBoolean(g.isVisible); writeBoolean(g.isBlocked)
    writeInt(g.sorting); writeInt(g.positionInPlaylist)
  }

  private fun readGroup(inp: DataInputStream): ChannelGroupEntity = with(inp) {
    ChannelGroupEntity(
      id = readLong(), playlistId = readLong(), name = readStr().orEmpty(),
      customName = readStr(), isCustom = readBoolean(), isVisible = readBoolean(),
      isBlocked = readBoolean(), sorting = readInt(), positionInPlaylist = readInt(),
    )
  }

  private fun writeChannel(out: DataOutputStream, c: ChannelEntity) = with(out) {
    writeLong(c.id); writeLong(c.playlistId); writeLong(c.groupId); writeLong(c.xcId)
    writeStr(c.name); writeStr(c.customName); writeStr(c.url); writeStr(c.logo)
    writeStr(c.tvgId); writeStr(c.tvgName); writeInt(c.tvgChNo); writeInt(c.tvgShift)
    writeInt(c.catchupType); writeInt(c.catchupHours); writeStr(c.catchupSource)
    writeInt(c.positionInPlaylist); writeInt(c.positionInGroup); writeBoolean(c.isVisible)
    writeBoolean(c.isBlocked); writeBoolean(c.isFavorite); writeLong(c.lastTurnOnTime)
    writeLong(c.watchTimeSeconds); writeInt(c.displayMode); writeLong(c.audioOffsetMs)
    writeStr(c.userTvgId); writeBoolean(c.useExternalPlayer); writeLong(c.addedTime)
  }

  private fun readChannel(inp: DataInputStream): ChannelEntity = with(inp) {
    ChannelEntity(
      id = readLong(), playlistId = readLong(), groupId = readLong(), xcId = readLong(),
      name = readStr().orEmpty(), customName = readStr(), url = readStr().orEmpty(),
      logo = readStr(), tvgId = readStr(), tvgName = readStr(), tvgChNo = readInt(),
      tvgShift = readInt(), catchupType = readInt(), catchupHours = readInt(),
      catchupSource = readStr(), positionInPlaylist = readInt(), positionInGroup = readInt(),
      isVisible = readBoolean(), isBlocked = readBoolean(), isFavorite = readBoolean(),
      lastTurnOnTime = readLong(), watchTimeSeconds = readLong(), displayMode = readInt(),
      audioOffsetMs = readLong(), userTvgId = readStr(), useExternalPlayer = readBoolean(),
      addedTime = readLong(),
    )
  }

  private fun writeEpgSource(out: DataOutputStream, s: TvgSourceEntity) = with(out) {
    writeLong(s.id); writeLong(s.playlistId ?: Long.MIN_VALUE); writeStr(s.name); writeStr(s.url)
    writeInt(s.timeOffsetHours); writeInt(s.priority); writeLong(s.lastUpdateTime)
    writeInt(s.channelCount); writeBoolean(s.isPrimary)
  }

  private fun readEpgSource(inp: DataInputStream): TvgSourceEntity = with(inp) {
    val id = readLong()
    val playlistIdRaw = readLong()
    TvgSourceEntity(
      id = id, playlistId = if (playlistIdRaw == Long.MIN_VALUE) null else playlistIdRaw,
      name = readStr().orEmpty(), url = readStr().orEmpty(), timeOffsetHours = readInt(),
      priority = readInt(), lastUpdateTime = readLong(), channelCount = readInt(),
      isPrimary = readBoolean(),
    )
  }

  private fun writeMovieCategory(out: DataOutputStream, c: MovieCategoryEntity) = with(out) {
    writeLong(c.id); writeLong(c.playlistId); writeStr(c.xcId); writeStr(c.name)
    writeBoolean(c.isVisible); writeInt(c.positionInPlaylist)
  }

  private fun readMovieCategory(inp: DataInputStream): MovieCategoryEntity = with(inp) {
    MovieCategoryEntity(
      id = readLong(), playlistId = readLong(), xcId = readStr().orEmpty(),
      name = readStr().orEmpty(), isVisible = readBoolean(), positionInPlaylist = readInt(),
    )
  }

  private fun writeMovie(out: DataOutputStream, m: MovieEntity) = with(out) {
    writeLong(m.id); writeLong(m.playlistId); writeLong(m.categoryId); writeLong(m.xcId)
    writeStr(m.name); writeStr(m.url); writeStr(m.image); writeStr(m.plot); writeStr(m.genre)
    writeStr(m.director); writeStr(m.cast); writeStr(m.year); writeInt(m.durationMinutes)
    writeDouble(m.rating); writeStr(m.trailerUrl); writeLong(m.addedTime)
    writeBoolean(m.isFavorite); writeLong(m.lastTurnOnTime); writeLong(m.lastPlayedPositionMs)
    writeLong(m.durationMs)
  }

  private fun readMovie(inp: DataInputStream): MovieEntity = with(inp) {
    MovieEntity(
      id = readLong(), playlistId = readLong(), categoryId = readLong(), xcId = readLong(),
      name = readStr().orEmpty(), url = readStr().orEmpty(), image = readStr(),
      plot = readStr().orEmpty(), genre = readStr().orEmpty(), director = readStr().orEmpty(),
      cast = readStr().orEmpty(), year = readStr().orEmpty(), durationMinutes = readInt(),
      rating = readDouble(), trailerUrl = readStr(), addedTime = readLong(),
      isFavorite = readBoolean(), lastTurnOnTime = readLong(),
      lastPlayedPositionMs = readLong(), durationMs = readLong(),
    )
  }

  private fun writeSeriesCategory(out: DataOutputStream, c: SeriesCategoryEntity) = with(out) {
    writeLong(c.id); writeLong(c.playlistId); writeStr(c.xcId); writeStr(c.name)
    writeBoolean(c.isVisible); writeInt(c.positionInPlaylist)
  }

  private fun readSeriesCategory(inp: DataInputStream): SeriesCategoryEntity = with(inp) {
    SeriesCategoryEntity(
      id = readLong(), playlistId = readLong(), xcId = readStr().orEmpty(),
      name = readStr().orEmpty(), isVisible = readBoolean(), positionInPlaylist = readInt(),
    )
  }

  private fun writeSeries(out: DataOutputStream, s: SeriesEntity) = with(out) {
    writeLong(s.id); writeLong(s.playlistId); writeLong(s.categoryId); writeLong(s.xcId)
    writeStr(s.name); writeStr(s.image); writeStr(s.plot); writeStr(s.genre); writeStr(s.cast)
    writeStr(s.year); writeDouble(s.rating); writeBoolean(s.isFavorite)
    writeLong(s.lastTurnOnTime); writeLong(s.lastEpisodeId); writeLong(s.addedTime)
  }

  private fun readSeries(inp: DataInputStream): SeriesEntity = with(inp) {
    SeriesEntity(
      id = readLong(), playlistId = readLong(), categoryId = readLong(), xcId = readLong(),
      name = readStr().orEmpty(), image = readStr(), plot = readStr().orEmpty(),
      genre = readStr().orEmpty(), cast = readStr().orEmpty(), year = readStr().orEmpty(),
      rating = readDouble(), isFavorite = readBoolean(), lastTurnOnTime = readLong(),
      lastEpisodeId = readLong(), addedTime = readLong(),
    )
  }
}

/** Background holder shared by the repository flows: snapshot read happens off the main thread. */
class CatalogSnapshotCache(private val context: Context) {
  private val deferred = CoroutineScope(SupervisorJob() + Dispatchers.IO).async {
    runCatching { CatalogSnapshotStore.read(context) }.getOrNull()
  }

  suspend fun await(): CatalogSnapshot? = deferred.await()
}
