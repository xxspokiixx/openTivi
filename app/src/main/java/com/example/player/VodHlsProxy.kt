package com.example.player

import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Loopback HTTP proxy for VOD HLS playback. The player reads the playlist and segments through this
 * proxy, which forwards them to the original upstream and, while a sink is attached, appends every
 * segment response to the recording stream.
 *
 * The Titan Ranger SDK serves XuGar VOD through a strictly sequential loopback HLS endpoint where a
 * second concurrent client breaks playback, so recording is done by teeing the player's own reads.
 * Playlists are rewritten so segment URLs (relative or absolute, even on other hosts) come back
 * through the proxy too.
 */
object VodHlsProxy {
  private val client = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(60, TimeUnit.SECONDS)
    .build()

  private val lock = Any()
  private val sinkLock = Any()
  private var server: ServerSocket? = null
  private var executor: ExecutorService? = null
  private var upstreamBase = ""
  private var activeUpstream = ""
  private var proxyPrefix = ""
  private var proxyPort = 0
  private var sink: OutputStream? = null

  /** True if [url] is the proxy URL for the current upstream. */
  fun isProxyUrl(url: String): Boolean = synchronized(lock) {
    server != null && proxyPrefix.isNotEmpty() && url.startsWith(proxyPrefix)
  }

  /** Original upstream URL for a proxied [url]; unchanged when not proxied. */
  fun upstreamFor(url: String): String = synchronized(lock) {
    if (server != null && activeUpstream.isNotEmpty() && url.startsWith(proxyPrefix)) activeUpstream else url
  }

  /** Starts (or reuses) a proxy for [upstreamUrl] and returns the local URL the player should use. */
  fun start(upstreamUrl: String): String {
    synchronized(lock) {
      if (server != null && activeUpstream == upstreamUrl && proxyPrefix.isNotEmpty()) return proxyPrefix
      stopLocked()
      val parsed = upstreamUrl.toHttpUrlOrNull() ?: return upstreamUrl
      val ss = runCatching { ServerSocket(0, 50, InetAddress.getByName("127.0.0.1")) }.getOrNull()
        ?: return upstreamUrl
      val pool = Executors.newCachedThreadPool { r ->
        Thread(r, "vod-hls-proxy").apply { isDaemon = true }
      }
      val base = parsed.newBuilder().encodedPath("/").query(null).fragment(null).build().toString().trimEnd('/')
      val query = parsed.encodedQuery?.let { "?$it" }.orEmpty()
      server = ss
      executor = pool
      upstreamBase = base
      activeUpstream = upstreamUrl
      proxyPort = ss.localPort
      proxyPrefix = "http://127.0.0.1:${ss.localPort}/proxy${parsed.encodedPath}$query"
      Thread({
        while (!ss.isClosed) {
          val socket = runCatching { ss.accept() }.getOrNull() ?: break
          runCatching { pool.execute { handle(socket) } }
        }
      }, "vod-hls-proxy-accept").apply {
        isDaemon = true
        start()
      }
      return proxyPrefix
    }
  }

  /** Attaches (or clears with null) the recording sink that receives segment bytes. */
  fun setRecording(out: OutputStream?) {
    synchronized(sinkLock) { sink = out }
  }

  /** Detaches the sink without closing it; returns the previous sink. */
  fun clearRecording(): OutputStream? {
    synchronized(sinkLock) {
      val old = sink
      sink = null
      return old
    }
  }

  fun stop() {
    synchronized(lock) { stopLocked() }
  }

  private fun stopLocked() {
    runCatching { server?.close() }
    server = null
    runCatching { executor?.shutdownNow() }
    executor = null
    activeUpstream = ""
    proxyPrefix = ""
    proxyPort = 0
    synchronized(sinkLock) {
      val old = sink
      sink = null
      runCatching { old?.close() }
    }
  }

  private fun handle(socket: Socket) {
    try {
      socket.soTimeout = 30_000
      val input = BufferedInputStream(socket.getInputStream())
      val out = socket.getOutputStream()
      val requestLine = readLine(input) ?: return
      while (true) {
        val header = readLine(input) ?: break
        if (header.isEmpty()) break
      }
      val parts = requestLine.split(' ')
      if (parts.size < 2) {
        writeSimple(out, "400 Bad Request")
        return
      }
      val method = parts[0]
      val target = parts[1]
      val isGet = method.equals("GET", ignoreCase = true)
      val isHead = method.equals("HEAD", ignoreCase = true)
      if (!isGet && !isHead) {
        writeSimple(out, "405 Method Not Allowed")
        return
      }
      val upstreamUrl = resolveUpstreamUrl(target) ?: run {
        writeSimple(out, "404 Not Found")
        return
      }
      val req = Request.Builder().url(upstreamUrl).apply { if (isHead) head() }.build()
      client.newCall(req).execute().use { resp ->
        val contentType = resp.header("Content-Type") ?: "application/octet-stream"
        if (!resp.isSuccessful) {
          val errorBytes = runCatching { resp.body?.bytes() }.getOrNull() ?: ByteArray(0)
          val head = "HTTP/1.1 ${resp.code} ${resp.message.ifBlank { "Error" }}\r\n" +
            "Content-Type: $contentType\r\nContent-Length: ${errorBytes.size}\r\nConnection: close\r\n\r\n"
          out.write(head.toByteArray(Charsets.US_ASCII))
          if (isGet) out.write(errorBytes)
          out.flush()
          return@use
        }
        val body = resp.body
        val upstreamPath = upstreamUrl.substringBefore('?').substringBefore('#')
        val isPlaylist = contentType.contains("mpegurl", ignoreCase = true) ||
          upstreamPath.endsWith(".m3u8", ignoreCase = true)
        if (isPlaylist && isGet && body != null) {
          val original = body.string()
          val rewritten = rewritePlaylist(original, upstreamUrl, "http://127.0.0.1:$proxyPort/p/")
          val bytes = rewritten.toByteArray(Charsets.UTF_8)
          val head = "HTTP/1.1 ${resp.code} ${resp.message.ifBlank { "OK" }}\r\n" +
            "Content-Type: $contentType\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
          out.write(head.toByteArray(Charsets.US_ASCII))
          out.write(bytes)
          out.flush()
          return@use
        }
        val contentLength = body?.contentLength() ?: -1L
        val head = "HTTP/1.1 ${resp.code} ${resp.message.ifBlank { "OK" }}\r\n" +
          "Content-Type: $contentType\r\n" +
          (if (contentLength >= 0) "Content-Length: $contentLength\r\n" else "") +
          "Connection: close\r\n\r\n"
        out.write(head.toByteArray(Charsets.US_ASCII))
        if (isGet && body != null) {
          // Buffer the whole segment before appending so the recording never starts or ends
          // mid-packet, and concurrent segment responses never interleave in the sink.
          val activeSink = if (isPlaylist) null else synchronized(sinkLock) { sink }
          val recordBuffer = if (activeSink != null) ByteArrayOutputStream() else null
          val stream = body.byteStream()
          val buffer = ByteArray(32 * 1024)
          while (true) {
            val read = stream.read(buffer)
            if (read == -1) break
            out.write(buffer, 0, read)
            recordBuffer?.write(buffer, 0, read)
          }
          if (recordBuffer != null && activeSink != null) {
            synchronized(sinkLock) {
              if (sink === activeSink) runCatching { activeSink.write(recordBuffer.toByteArray()) }
            }
          }
        }
        out.flush()
      }
    } catch (_: Throwable) {
      // Player disconnects or upstream hiccups end this connection only.
    } finally {
      runCatching { socket.close() }
    }
  }

  /** Maps `/proxy/<path>` (relative to the playback URL) and `/p/<hex url>` to the upstream URL. */
  private fun resolveUpstreamUrl(target: String): String? {
    val path = target.substringBefore('?')
    if (path.startsWith("/p/")) {
      val decoded = hexDecode(path.substring(3)) ?: return null
      return if (decoded.startsWith("http://") || decoded.startsWith("https://")) decoded else null
    }
    if (target.startsWith("/proxy/")) {
      val base = synchronized(lock) { upstreamBase }
      if (base.isEmpty()) return null
      return base + target.substring("/proxy".length)
    }
    return null
  }

  /** Rewrites every playlist URI (segment, key, map, playlist) to an absolute proxied URL. */
  internal fun rewritePlaylist(text: String, playlistUrl: String, proxyBase: String): String {
    val base = playlistUrl.toHttpUrlOrNull() ?: return text
    fun proxied(uri: String): String {
      val resolved = base.resolve(uri.trim())?.toString() ?: return uri
      return proxyBase + hexEncode(resolved)
    }
    val uriAttribute = Regex("URI=\"([^\"]+)\"")
    return text.split('\n').joinToString("\n") { raw ->
      val line = raw.trimEnd('\r')
      when {
        line.startsWith("#") -> uriAttribute.replace(line) { m -> "URI=\"${proxied(m.groupValues[1])}\"" }
        line.isBlank() -> line
        else -> proxied(line)
      }
    }
  }

  private fun hexEncode(text: String): String = buildString(text.length * 2) {
    for (byte in text.toByteArray(Charsets.UTF_8)) {
      val v = byte.toInt() and 0xFF
      append(HEX[v ushr 4])
      append(HEX[v and 0x0F])
    }
  }

  private fun hexDecode(hex: String): String? {
    if (hex.isEmpty() || hex.length % 2 != 0) return null
    val bytes = ByteArray(hex.length / 2)
    for (i in bytes.indices) {
      val hi = hexDigit(hex[i * 2]) ?: return null
      val lo = hexDigit(hex[i * 2 + 1]) ?: return null
      bytes[i] = ((hi shl 4) or lo).toByte()
    }
    return String(bytes, Charsets.UTF_8)
  }

  private val HEX = "0123456789abcdef".toCharArray()

  private fun hexDigit(c: Char): Int? = when (c) {
    in '0'..'9' -> c - '0'
    in 'a'..'f' -> c - 'a' + 10
    in 'A'..'F' -> c - 'A' + 10
    else -> null
  }

  private fun readLine(input: InputStream): String? {
    val buffer = StringBuilder()
    while (true) {
      val b = input.read()
      if (b == -1) return if (buffer.isEmpty()) null else buffer.toString()
      if (b == '\n'.code) return buffer.toString().trimEnd('\r')
      if (buffer.length < 4096) buffer.append(b.toChar())
    }
  }

  private fun writeSimple(out: OutputStream, status: String) {
    runCatching {
      out.write("HTTP/1.1 $status\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray(Charsets.US_ASCII))
      out.flush()
    }
  }
}
