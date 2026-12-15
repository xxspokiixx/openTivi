package com.example.strorrent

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
    val session = synchronized(this) {
      manager ?: SessionManager().also { it.start(); manager = it }
    }
    val dir = File(context.cacheDir, "strorrent/$hash")
    if (!dir.exists()) dir.mkdirs()
    val trackers = stream.sources.filter { it.startsWith("tracker:") }.map { it.removePrefix("tracker:") }
      .ifEmpty { DEFAULT_TRACKERS }
    val magnet = "magnet:?xt=urn:btih:$hash" + trackers.joinToString("") {
      "&tr=" + URLEncoder.encode(it, "UTF-8")
    }
    Log.d(TAG, "adding $magnet")
    session.download(magnet, dir, TorrentFlags.SEQUENTIAL_DOWNLOAD)

    val key = runCatching { Sha1Hash.parseHex(hash) }.getOrNull() ?: return@withContext null
    var playable: String? = null
    for (attempt in 0 until 180) {
      val handle = runCatching { session.find(key) }.getOrNull()
      val info = runCatching { handle?.torrentFile() }.getOrNull()
      if (info != null && info.numFiles() > 0) {
        val count = info.numFiles()
        val idx = stream.fileIdx?.takeIf { it in 0 until count }
          ?: (0 until count).maxByOrNull { runCatching { info.files().fileSize(it) }.getOrDefault(0) }
          ?: 0
        val file = runCatching { File(dir, info.files().filePath(idx)) }.getOrNull()
        if (file != null && file.exists() && file.length() > 256L * 1024L) {
          playable = "file://${file.absolutePath}"
          Log.d(TAG, "playable file ready: $playable")
          break
        }
      }
      if (attempt % 20 == 0) Log.d(TAG, "waiting for pieces: $hash attempt=$attempt")
      delay(500)
    }
    if (playable == null) Log.w(TAG, "no playable file for $hash")
    playable
  }

  fun stop() {
    synchronized(this) {
      manager?.stop()
      manager = null
    }
  }
}
