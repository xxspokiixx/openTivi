package com.example.strorrent

import android.app.ActivityManager
import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.libtorrent4j.SessionManager
import org.libtorrent4j.Sha1Hash
import org.libtorrent4j.TorrentFlags
import java.io.File
import java.net.URLEncoder

/** Turns an addon infoHash into a locally playing file using libtorrent4j sequential download. */
object TorrentStreamBridge {
  private const val TAG = "TorrentStream"
  private val DEFAULT_TRACKERS = listOf(
    "udp://tracker.opentrackr.org:1337/announce",
    "udp://open.stealth.si:80/announce",
    "udp://tracker.torrent.eu.org:451/announce",
    "udp://exodus.desync.com:6969/announce",
    "udp://tracker.moeking.me:6969/announce",
  )
  private var manager: SessionManager? = null

  suspend fun resolve(
    context: Context,
    stream: StremioStream,
  ): String? = withContext(Dispatchers.IO) {
    val hash = stream.infoHash ?: return@withContext null
    // Only one torrent session at a time; weak 32-bit TVs stall and exhaust storage otherwise.
    stop()
    clearOldDownloads(context, hash)
    val session = synchronized(this) {
      if (manager == null) {
        manager = runCatching { SessionManager().also { it.start() } }.getOrNull()
      }
      manager
    } ?: run {
      Log.e(TAG, "could not start libtorrent session")
      return@withContext null
    }
    val lowRam = runCatching {
      val mgr = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
      val info = ActivityManager.MemoryInfo().also { mgr?.getMemoryInfo(it) }
      mgr?.isLowRamDevice == true || info.totalMem < 2L * 1024 * 1024 * 1024
    }.getOrDefault(false)
    val prefixLimit = if (lowRam) 4L * 1024 * 1024 else 12L * 1024 * 1024
    val dir = File(context.cacheDir, "strorrent/$hash")
    if (!dir.exists()) dir.mkdirs()
    val trackers = stream.sources.filter { it.startsWith("tracker:") }.map { it.removePrefix("tracker:") }
      .ifEmpty { DEFAULT_TRACKERS }
    val magnet = "magnet:?xt=urn:btih:$hash" + trackers.joinToString("") {
      "&tr=" + URLEncoder.encode(it, "UTF-8")
    }
    Log.d(TAG, "adding $magnet")
    val added = runCatching { session.download(magnet, dir, TorrentFlags.SEQUENTIAL_DOWNLOAD) }
    if (added.isFailure) {
      Log.e(TAG, "could not add torrent", added.exceptionOrNull())
      return@withContext null
    }

    val key = runCatching { Sha1Hash.parseHex(hash) }.getOrNull() ?: return@withContext null
    var playable: String? = null
    for (attempt in 0 until 360) {
      val handle = runCatching { session.find(key) }.getOrNull()
      val info = runCatching { handle?.torrentFile() }.getOrNull()
      val status = runCatching { handle?.status() }.getOrNull()
      if (info != null && status != null && info.numFiles() > 0) {
        val count = info.numFiles()
        val idx = stream.fileIdx?.takeIf { it in 0 until count }
          ?: (0 until count).maxByOrNull { runCatching { info.files().fileSize(it) }.getOrDefault(0) }
          ?: 0
        val total = runCatching { info.files().fileSize(idx) }.getOrDefault(0L)
        val target = if (total in 1..prefixLimit) total else prefixLimit
        val done = runCatching { status.totalDone() }.getOrDefault(0L)
        // Sparse files report full length with zero-filled holes before pieces arrive. ExoPlayer
        // fails on those holes, so require every piece covering the playback prefix to be present.
        val pieceLength = runCatching { info.pieceLength() }.getOrDefault(0)
        val numPieces = runCatching { info.numPieces() }.getOrDefault(0)
        val prefixPieces = if (pieceLength > 0) ((target + pieceLength - 1) / pieceLength).toInt() else 0
        val prefixReady = handle != null && prefixPieces > 0 && prefixPieces <= numPieces &&
          (0 until prefixPieces).all { runCatching { handle.havePiece(it) }.getOrDefault(false) }
        // Some peers deliver pieces out of order; request the prefix urgently so mpv can start.
        if (handle != null && !prefixReady && prefixPieces > 0 && prefixPieces <= numPieces) {
          runCatching {
            for (p in 0 until prefixPieces) {
              handle.piecePriority(p, org.libtorrent4j.Priority.TOP_PRIORITY)
              handle.setPieceDeadline(p, 0)
            }
          }
        }
        val canPlay = prefixReady || status.isSeeding || status.isFinished
        val file = runCatching { File(dir, info.files().filePath(idx)) }.getOrNull()
        if (file != null && file.exists() && canPlay) {
          playable = "file://${file.absolutePath}"
          Log.d(TAG, "playable file ready ($done of $total bytes, prefix $prefixPieces pieces): $playable")
          break
        }
        if (attempt % 20 == 0) {
          Log.d(TAG, "buffering pieces: $done / $total bytes, prefixReady=$prefixReady, attempt=$attempt")
        }
      } else if (attempt % 20 == 0) {
        Log.d(TAG, "waiting for metadata: $hash attempt=$attempt")
      }
      delay(500)
    }
    if (playable == null) Log.w(TAG, "no playable file for $hash")
    playable
  }

  /** Removes old torrent downloads so low-storage TVs do not fill up and stall new streams. */
  fun clearOldDownloads(context: Context, activeHash: String? = null) {
    val root = File(context.cacheDir, "strorrent")
    val cutoff = System.currentTimeMillis() - 24 * 3600_000L
    runCatching {
      root.listFiles()?.forEach { entry ->
        if (entry.name == activeHash) return@forEach
        val lowSpace = root.usableSpace < 400L * 1024 * 1024
        if (entry.lastModified() < cutoff || lowSpace) {
          Log.d(TAG, "clearing old torrent cache: ${entry.name}")
          entry.deleteRecursively()
        }
      }
    }
  }

  fun stop() {
    synchronized(this) {
      manager?.stop()
      manager = null
    }
  }
}
