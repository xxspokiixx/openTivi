package com.example.player

import android.content.Context
import android.os.StatFs
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import java.io.File
import kotlin.math.abs

/** Local Timeshift via Media3 SimpleCache + 10 s backward-seek buffer guard (TiviMate m522). */
object TimeshiftController {
  const val MIN_FREE_BYTES = 1024L * 1024 * 1024
  const val BACKWARD_BUFFER_GUARD_MS = 10_000L

  @Volatile private var cache: SimpleCache? = null
  @Volatile private var cacheMaxBytes: Int = 0

  fun hasEnoughSpace(dir: File): Boolean = runCatching {
    dir.mkdirs()
    StatFs(dir.absolutePath).availableBytes >= MIN_FREE_BYTES
  }.getOrDefault(false)

  @Synchronized
  fun cacheFactory(
    context: Context,
    upstream: DataSource.Factory,
    maxCacheMb: Int,
  ): CacheDataSource.Factory {
    val maxBytes = maxCacheMb.coerceIn(64, 1024) * 1024 * 1024
    val dir = File(context.filesDir, "timeshift")
    val existing = cache
    if (existing == null || cacheMaxBytes != maxBytes) {
      existing?.release()
      cache = SimpleCache(dir, LeastRecentlyUsedCacheEvictor(maxBytes.toLong()), StandaloneDatabaseProvider(context))
      cacheMaxBytes = maxBytes
    }
    return CacheDataSource.Factory()
      .setCache(cache!!)
      .setUpstreamDataSourceFactory(upstream)
      .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
  }

  /** TiviMate CustomPlayerControlView.m522: require 10 s of buffered media before rewinding. */
  fun canSeekBackward(bufferedPositionMs: Long, currentPositionMs: Long): Boolean =
    bufferedPositionMs - currentPositionMs >= BACKWARD_BUFFER_GUARD_MS

  fun canSeek(bufferedPositionMs: Long, currentPositionMs: Long, deltaMs: Long): Boolean =
    if (deltaMs < 0L) canSeekBackward(bufferedPositionMs, currentPositionMs) else abs(deltaMs) > 0L

  @Synchronized fun release() {
    cache?.release()
    cache = null
    cacheMaxBytes = 0
  }
}
