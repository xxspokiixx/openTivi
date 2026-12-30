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
import org.libtorrent4j.Priority
import org.libtorrent4j.SessionManager
import org.libtorrent4j.SettingsPack
import org.libtorrent4j.Sha1Hash
import org.libtorrent4j.TorrentFlags
import org.libtorrent4j.TorrentHandle
import java.io.File
import java.net.URLEncoder

data class TorrentProgress(
  val phase: String = "idle",
  val percent: Int = 0,
  val doneBytes: Long = 0L,
  val totalBytes: Long = 0L,
  val peers: Int = 0,
  val speedBps: Long = 0L,
  val etaSec: Long = -1L,
  val detail: String = "",
)

/** Turns an addon infoHash into a locally playing file using libtorrent4j sequential download. */
object TorrentStreamBridge {
  private const val TAG = "TorrentStream"
  private const val METADATA_ATTEMPTS = 60 // 30s at 500ms, same budget as Stremio's metadata timeout
  private const val MAX_ATTEMPTS = 360 // 180s total wait
  private const val MB = 1024L * 1024L
  private val DEFAULT_TRACKERS = listOf(
    "udp://tracker.opentrackr.org:1337/announce",
    "udp://open.stealth.si:80/announce",
    "udp://tracker.torrent.eu.org:451/announce",
    "udp://exodus.desync.com:6969/announce",
    "udp://tracker.moeking.me:6969/announce",
  )
  private var manager: SessionManager? = null
  private var appliedSettingsSignature: String? = null
  private val _progress = MutableStateFlow(TorrentProgress())
  val progress: StateFlow<TorrentProgress> = _progress.asStateFlow()

  /** Why the last resolve() returned null; mapped to a localized issue by the UI. */
  @Volatile var lastIssue: PlaybackIssue? = null

  // Active torrent layout, retained while playing so seek positions can be prioritized.
  @Volatile private var activeHash: String? = null
  @Volatile private var activeHandle: TorrentHandle? = null
  @Volatile private var activeFileOffsetBytes: Long = 0L
  @Volatile private var activeFileLength: Long = 0L
  @Volatile private var activePieceLength: Int = 0
  @Volatile private var activeNumPieces: Int = 0
  @Volatile private var activePrefixPieces: Int = 0
  @Volatile private var seekPriorityEnabled: Boolean = true

  /** Remaining bytes / rate → seconds; -1 when the rate is unknown. */
  internal fun estimateEtaSec(remainingBytes: Long, speedBps: Long): Long = when {
    remainingBytes <= 0L -> 0L
    speedBps <= 0L -> -1L
    else -> ((remainingBytes + speedBps - 1) / speedBps).coerceAtMost(24L * 3600L)
  }

  private fun detectLowRam(context: Context): Boolean = runCatching {
    val mgr = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val info = ActivityManager.MemoryInfo().also { mgr?.getMemoryInfo(it) }
    mgr?.isLowRamDevice == true || info.totalMem < 2L * 1024 * MB
  }.getOrDefault(false)

  private fun settingsSignature(connections: Int, download: Int, upload: Int, diskQueue: Int) =
    "$connections|$download|$upload|$diskQueue"

  private fun buildSettings(connections: Int, download: Int, upload: Int, diskQueue: Int): SettingsPack =
    SettingsPack()
      .activeDownloads(1)
      .activeSeeds(0)
      .connectionsLimit(connections)
      .downloadRateLimit(download)
      .uploadRateLimit(upload)
      .maxQueuedDiskBytes(diskQueue)

  suspend fun resolve(
    context: Context,
    stream: StremioStream,
  ): String? = withContext(Dispatchers.IO) {
    val hash = stream.infoHash ?: return@withContext null
    val prefs = StrorrentPrefs(context)
    val lowRam = prefs.isLowRam(detectLowRam(context))
    lastIssue = null
    seekPriorityEnabled = prefs.btSeekPriority

    val connections = prefs.btMaxConnections.takeIf { it > 0 } ?: if (lowRam) 55 else 120
    val downloadLimit = prefs.btDownloadLimitKbps.takeIf { it > 0 }?.let { it * 1024 }
      ?: if (lowRam) 3_500_000 else 0
    val uploadLimit = if (lowRam) 500_000 else 0
    val diskQueue = (if (lowRam) 8 * MB else 32 * MB).toInt()
    val prefixLimit = (prefs.btPrefixMb.takeIf { it > 0 }?.toLong() ?: if (lowRam) 4L else 12L) * MB

    _progress.value = TorrentProgress(phase = "metadata", detail = "metadata")
    // Only one torrent session at a time; weak 32-bit TVs stall and exhaust storage otherwise.
    clearOldDownloads(context, hash)
    val signature = settingsSignature(connections, downloadLimit, uploadLimit, diskQueue)
    val session = synchronized(this) {
      try {
        if (manager == null) {
          val settings = buildSettings(connections, downloadLimit, uploadLimit, diskQueue)
          manager = SessionManager().also { it.applySettings(settings); it.start() }
          appliedSettingsSignature = signature
        } else if (appliedSettingsSignature != signature) {
          // Tunables changed in Strorrent options since the session was created.
          manager?.applySettings(buildSettings(connections, downloadLimit, uploadLimit, diskQueue))
          appliedSettingsSignature = signature
        }
        manager?.resume()
        manager
      } catch (t: Throwable) {
        Log.e(TAG, "could not start libtorrent session", t)
        null
      }
    } ?: run {
      lastIssue = PlaybackIssue.Network("torrent session unavailable")
      _progress.value = TorrentProgress(phase = "error")
      return@withContext null
    }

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
      lastIssue = PlaybackIssue.Network("could not add torrent")
      _progress.value = TorrentProgress(phase = "error")
      return@withContext null
    }

    val key = runCatching { Sha1Hash.parseHex(hash) }.getOrNull()
    if (key == null) {
      lastIssue = PlaybackIssue.Unsupported("torrent hash")
      _progress.value = TorrentProgress(phase = "error")
      return@withContext null
    }
    var playable: String? = null
    for (attempt in 0 until MAX_ATTEMPTS) {
      val handle = runCatching { session.find(key) }.getOrNull()
      val info = runCatching { handle?.torrentFile() }.getOrNull()
      val status = runCatching { handle?.status() }.getOrNull()
      if (info != null && status != null && info.numFiles() > 0) {
        val count = info.numFiles()
        val idx = stream.fileIdx?.takeIf { it in 0 until count }
          ?: (0 until count)
            .filter {
              runCatching { info.files().filePath(it) }.getOrDefault("").let { p ->
                !p.contains("sample", true) && (
                  p.endsWith(".mkv", true) || p.endsWith(".mp4", true) || p.endsWith(".avi", true)
                  )
              }
            }
            .maxByOrNull { runCatching { info.files().fileSize(it) }.getOrDefault(0L) }
          ?: 0
        val total = runCatching { info.files().fileSize(idx) }.getOrDefault(0L)
        val filePath = runCatching { info.files().filePath(idx) }.getOrDefault("")
        var fileOffset = 0L
        for (i in 0 until idx) fileOffset += runCatching { info.files().fileSize(i) }.getOrDefault(0L)
        val target = if (total in 1..prefixLimit) total else prefixLimit
        val done = runCatching { status.totalDone() }.getOrDefault(0L)
        val torrentTotal = runCatching { status.total() }.getOrDefault(0L).takeIf { it > 0 }
          ?: runCatching { info.totalSize() }.getOrDefault(0L)
        val peers = runCatching { status.numPeers() }.getOrDefault(0)
        val speed = runCatching { status.downloadRate() }.getOrDefault(0).toLong()
        // Stremio-style capped loading percentage: peers + downloaded + speed, capped at 99%.
        val bufferTarget = (torrentTotal * 0.008).toLong().coerceIn(2L * MB, 8L * MB)
        val percent = ((done.toDouble() / bufferTarget) * 70 + (peers / 8.0) * 20 +
          (speed / 1_000_000.0) * 10).toInt().coerceIn(0, 99)
        val etaSec = estimateEtaSec((bufferTarget - done).coerceAtLeast(0L), speed)
        _progress.value = TorrentProgress("buffering", percent, done, torrentTotal, peers, speed, etaSec, "buffering")

        val pieceLength = runCatching { info.pieceLength() }.getOrDefault(0)
        val numPieces = runCatching { info.numPieces() }.getOrDefault(0)
        val prefixPieces = if (pieceLength > 0) ((target + pieceLength - 1) / pieceLength).toInt() else 0
        // MP4/mov files usually store the moov atom at the end: prioritize the tail pieces too.
        val needsMoov = filePath.endsWith(".mp4", true) || filePath.endsWith(".mov", true)
        val tailPieces = if (needsMoov && pieceLength > 0 && numPieces > prefixPieces) {
          val tailCount = ((1L * MB + pieceLength - 1) / pieceLength).toInt()
          (maxOf(prefixPieces, numPieces - tailCount) until numPieces).toList()
        } else emptyList()
        if (handle != null) {
          activeHash = hash.lowercase()
          activeHandle = handle
          activeFileOffsetBytes = fileOffset
          activeFileLength = total
          activePieceLength = pieceLength
          activeNumPieces = numPieces
          activePrefixPieces = prefixPieces
        }
        val prefixReady = handle != null && prefixPieces > 0 && prefixPieces <= numPieces &&
          (0 until prefixPieces).all { runCatching { handle.havePiece(it) }.getOrDefault(false) }
        val tailReady = tailPieces.all { p -> runCatching { handle?.havePiece(p) }.getOrNull() == true }
        if (handle != null && prefixPieces > 0 && prefixPieces <= numPieces) {
          runCatching {
            for (p in 0 until prefixPieces) {
              if (!runCatching { handle.havePiece(p) }.getOrDefault(false)) {
                handle.piecePriority(p, Priority.TOP_PRIORITY)
                handle.setPieceDeadline(p, 0)
              }
            }
            for (p in tailPieces) {
              if (!runCatching { handle.havePiece(p) }.getOrDefault(false)) {
                handle.piecePriority(p, Priority.TOP_PRIORITY)
                handle.setPieceDeadline(p, 0)
              }
            }
          }
        }
        val canPlay = (prefixReady && tailReady) || status.isSeeding == true || status.isFinished == true
        val file = runCatching { File(dir, filePath) }.getOrNull()
        if (file != null && file.exists() && canPlay) {
          playable = "file://${file.absolutePath}"
          _progress.value = TorrentProgress("ready", 100, done, torrentTotal, peers, speed, 0L, "ready")
          Log.d(TAG, "playable file ready ($done / $torrentTotal bytes, prefix=$prefixPieces tail=${tailPieces.size}): $playable")
          break
        }
        if (attempt % 20 == 0) {
          Log.d(TAG, "buffering pieces: $done / $torrentTotal bytes, prefixReady=$prefixReady tailReady=$tailReady attempt=$attempt")
        }
      } else if (attempt >= METADATA_ATTEMPTS) {
        Log.w(TAG, "metadata timeout for $hash")
        lastIssue = PlaybackIssue.ResolveTimeout(30)
        _progress.value = TorrentProgress(phase = "error")
        return@withContext null
      } else if (attempt % 20 == 0) {
        Log.d(TAG, "waiting for metadata: $hash attempt=$attempt")
      }
      delay(500)
    }
    if (playable == null) {
      Log.w(TAG, "no playable file for $hash")
      lastIssue = PlaybackIssue.ResolveTimeout((MAX_ATTEMPTS * 500L / 1000L).toInt())
      _progress.value = TorrentProgress(phase = "error")
    }
    playable
  }

  /**
   * Prioritizes the pieces around the playback position (progressive seeking), mirroring
   * Stremio's streaming-server seek behavior. No-op when the hash is not the active torrent.
   */
  fun prioritizeAt(hash: String, positionMs: Long, durationMs: Long) {
    if (!seekPriorityEnabled || hash.isBlank() || durationMs <= 0L) return
    if (hash.lowercase() != activeHash) return
    val handle = activeHandle ?: return
    val pieceLength = activePieceLength
    val numPieces = activeNumPieces
    val window = activePrefixPieces.coerceAtLeast(1)
    if (pieceLength <= 0 || numPieces <= 0) return
    val fraction = (positionMs.toDouble() / durationMs.toDouble()).coerceIn(0.0, 1.0)
    val targetByte = activeFileOffsetBytes + (activeFileLength * fraction).toLong()
    val center = (targetByte / pieceLength).toInt().coerceIn(0, numPieces - 1)
    val start = (center - 1).coerceAtLeast(0)
    val end = (start + window).coerceAtMost(numPieces)
    runCatching {
      for (p in start until end) {
        if (!handle.havePiece(p)) {
          handle.piecePriority(p, Priority.TOP_PRIORITY)
          handle.setPieceDeadline(p, 0)
        }
      }
    }
  }

  /** Removes old torrent downloads so low-storage TVs do not fill up and stall new streams. */
  fun clearOldDownloads(context: Context, activeHash: String? = null) {
    val root = File(context.cacheDir, "strorrent")
    val cutoff = System.currentTimeMillis() - 24 * 3600_000L
    runCatching {
      root.listFiles()?.forEach { entry ->
        if (entry.name == activeHash) return@forEach
        val lowSpace = root.usableSpace < 400L * MB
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
    activeHash = null
    activeHandle = null
    _progress.value = TorrentProgress()
  }
}
