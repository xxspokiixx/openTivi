package com.example.strorrent

import android.app.ActivityManager
import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.libtorrent4j.SessionManager
import org.libtorrent4j.SettingsPack
import org.libtorrent4j.Sha1Hash
import org.libtorrent4j.TorrentFlags
import java.io.File
import java.net.URLEncoder

data class TorrentProgress(
  val phase: String = "idle",
  val percent: Int = 0,
  val doneBytes: Long = 0L,
  val totalBytes: Long = 0L,
  val peers: Int = 0,
  val speedBps: Long = 0L,
)

/** Turns an addon infoHash into a locally playing file using libtorrent4j sequential download. */
object TorrentStreamBridge {
  private const val TAG = "TorrentStream"
  private const val METADATA_ATTEMPTS = 60 // 30s at 500ms, like Stremio's stream/metadata timeout
  private val DEFAULT_TRACKERS = listOf(
    "udp://tracker.opentrackr.org:1337/announce",
    "udp://open.stealth.si:80/announce",
    "udp://tracker.torrent.eu.org:451/announce",
    "udp://exodus.desync.com:6969/announce",
    "udp://tracker.moeking.me:6969/announce",
  )
  private var manager: SessionManager? = null
  private val _progress = MutableStateFlow(TorrentProgress())
  val progress: StateFlow<TorrentProgress> = _progress.asStateFlow()

  suspend fun resolve(
    context: Context,
    stream: StremioStream,
  ): String? = withContext(Dispatchers.IO) {
    val hash = stream.infoHash ?: return@withContext null
    val lowRam = runCatching {
      val mgr = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
      val info = ActivityManager.MemoryInfo().also { mgr?.getMemoryInfo(it) }
      mgr?.isLowRamDevice == true || info.totalMem < 2L * 1024 * 1024 * 1024
    }.getOrDefault(false)
    _progress.value = TorrentProgress(phase = "metadata")
    // Only one torrent session at a time; weak 32-bit TVs stall and exhaust storage otherwise.
    clearOldDownloads(context, hash)
    val session = synchronized(this) {
      if (manager == null) {
        val settings = SettingsPack()
          .activeDownloads(1)
          .activeSeeds(0)
          .connectionsLimit(if (lowRam) 55 else 120)
          .downloadRateLimit(if (lowRam) 3_500_000 else 0)
          .uploadRateLimit(if (lowRam) 500_000 else 0)
          .maxQueuedDiskBytes(if (lowRam) 8 * 1024 * 1024 else 32 * 1024 * 1024)
        manager = runCatching { SessionManager().also { it.applySettings(settings); it.start() } }.getOrNull()
      }
      manager?.resume()
      manager
    } ?: run {
      Log.e(TAG, "could not start libtorrent session")
      _progress.value = TorrentProgress(phase = "error")
      return@withContext null
    }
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
      _progress.value = TorrentProgress(phase = "error")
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
          ?: (0 until count)
            .filter { runCatching { info.files().filePath(it) }.getOrDefault("").let { p ->
              !p.contains("sample", true) && (
                p.endsWith(".mkv", true) || p.endsWith(".mp4", true) || p.endsWith(".avi", true)
                )
            } }
            .maxByOrNull { runCatching { info.files().fileSize(it) }.getOrDefault(0L) }
          ?: 0
        val total = runCatching { info.files().fileSize(idx) }.getOrDefault(0L)
        val filePath = runCatching { info.files().filePath(idx) }.getOrDefault("")
        val target = if (total in 1..prefixLimit) total else prefixLimit
        val done = runCatching { status.totalDone() }.getOrDefault(0L)
        val torrentTotal = runCatching { status.total() }.getOrDefault(0L).takeIf { it > 0 }
          ?: runCatching { info.totalSize() }.getOrDefault(0L)
        val peers = runCatching { status.numPeers() }.getOrDefault(0)
        val speed = runCatching { status.downloadRate() }.getOrDefault(0).toLong()
        // Stremio-style capped loading percentage: peers + downloaded + speed, capped at 99%.
        val bufferTarget = (torrentTotal * 0.008).toLong().coerceIn(2L * 1024 * 1024, 8L * 1024 * 1024)
        val percent = ((done.toDouble() / bufferTarget) * 70 + (peers / 8.0) * 20 +
          (speed / 1_000_000.0) * 10).toInt().coerceIn(0, 99)
        _progress.value = TorrentProgress("buffering", percent, done, torrentTotal, peers, speed)

        val pieceLength = runCatching { info.pieceLength() }.getOrDefault(0)
        val numPieces = runCatching { info.numPieces() }.getOrDefault(0)
        val prefixPieces = if (pieceLength > 0) ((target + pieceLength - 1) / pieceLength).toInt() else 0
        // MP4/mov files usually store the moov atom at the end: prioritize the tail pieces too.
        val needsMoov = filePath.endsWith(".mp4", true) || filePath.endsWith(".mov", true)
        val tailPieces = if (needsMoov && pieceLength > 0 && numPieces > prefixPieces) {
          val tailCount = ((1L * 1024 * 1024 + pieceLength - 1) / pieceLength).toInt()
          (maxOf(prefixPieces, numPieces - tailCount) until numPieces).toList()
        } else emptyList()
        val prefixReady = handle != null && prefixPieces > 0 && prefixPieces <= numPieces &&
          (0 until prefixPieces).all { runCatching { handle.havePiece(it) }.getOrDefault(false) }
        val tailReady = tailPieces.all { p -> runCatching { handle?.havePiece(p) }.getOrNull() == true }
        if (handle != null && prefixPieces > 0 && prefixPieces <= numPieces) {
          runCatching {
            for (p in 0 until prefixPieces) {
              if (!runCatching { handle.havePiece(p) }.getOrDefault(false)) {
                handle.piecePriority(p, org.libtorrent4j.Priority.TOP_PRIORITY)
                handle.setPieceDeadline(p, 0)
              }
            }
            for (p in tailPieces) {
              if (!runCatching { handle.havePiece(p) }.getOrDefault(false)) {
                handle.piecePriority(p, org.libtorrent4j.Priority.TOP_PRIORITY)
                handle.setPieceDeadline(p, 0)
              }
            }
          }
        }
        val canPlay = (prefixReady && tailReady) || status.isSeeding == true || status.isFinished == true
        val file = runCatching { File(dir, filePath) }.getOrNull()
        if (file != null && file.exists() && canPlay) {
          playable = "file://${file.absolutePath}"
          _progress.value = TorrentProgress("ready", 100, done, torrentTotal, peers, speed)
          Log.d(TAG, "playable file ready ($done / $torrentTotal bytes, prefix=$prefixPieces tail=${tailPieces.size}): $playable")
          break
        }
        if (attempt % 20 == 0) {
          Log.d(TAG, "buffering pieces: $done / $torrentTotal bytes, prefixReady=$prefixReady tailReady=$tailReady attempt=$attempt")
        }
      } else if (attempt >= METADATA_ATTEMPTS) {
        Log.w(TAG, "metadata timeout for $hash")
        _progress.value = TorrentProgress(phase = "error")
        return@withContext null
      } else if (attempt % 20 == 0) {
        Log.d(TAG, "waiting for metadata: $hash attempt=$attempt")
      }
      delay(500)
    }
    if (playable == null) {
      Log.w(TAG, "no playable file for $hash")
      _progress.value = TorrentProgress(phase = "error")
    }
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
    // libtorrent4j 2.1.0-39 corrupts its native heap when a session is deleted and recreated;
    // pause instead so one session stays alive for the process lifetime.
    synchronized(this) { manager?.pause() }
    _progress.value = TorrentProgress()
  }
}
