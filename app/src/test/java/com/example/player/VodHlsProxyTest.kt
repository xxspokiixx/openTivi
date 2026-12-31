package com.example.player

import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.SocketException
import kotlin.concurrent.thread
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VodHlsProxyTest {
  private val playlist = "#EXTM3U\n#EXT-X-TARGETDURATION:4\n#EXTINF:4,\n0.ts\n#EXT-X-ENDLIST\n"
  private val segment = ByteArray(9000) { (it % 251).toByte() }

  private fun withUpstream(block: (port: Int) -> Unit) {
    val server = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
    val worker = thread(isDaemon = true) {
      while (!server.isClosed) {
        val socket = try { server.accept() } catch (_: SocketException) { break }
        try {
          val reader = socket.getInputStream().bufferedReader()
          val requestLine = reader.readLine() ?: continue
          while (true) {
            val line = reader.readLine() ?: break
            if (line.isEmpty()) break
          }
          val path = requestLine.split(' ').getOrNull(1).orEmpty()
          val isPlaylist = path.substringBefore('?').endsWith(".m3u8")
          val body = if (isPlaylist) playlist.toByteArray() else segment
          val type = if (isPlaylist) "application/x-mpegURL" else "video/MP2T"
          val head = "HTTP/1.1 200 OK\r\nContent-Type: $type\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n"
          socket.getOutputStream().apply {
            write(head.toByteArray())
            write(body)
            flush()
          }
        } finally {
          runCatching { socket.close() }
        }
      }
    }
    try {
      block(server.localPort)
    } finally {
      runCatching { server.close() }
      worker.interrupt()
    }
  }

  @Test
  fun proxiesPlaylistAndTeesOnlySegmentsWhileRecording() = withUpstream { port ->
    val original = "http://127.0.0.1:$port/vod/0/video.m3u8"
    val proxied = VodHlsProxy.start(original)
    val client = OkHttpClient()
    fun get(url: String): ByteArray =
      client.newCall(Request.Builder().url(url).build()).execute().use { it.body!!.bytes() }

    try {
      assertTrue(VodHlsProxy.isProxyUrl(proxied))
      assertEquals(original, VodHlsProxy.upstreamFor(proxied))
      assertFalse(proxied == original)
      val rewritten = String(get(proxied))
      // Relative segment URI was resolved and pointed back through the proxy.
      val segmentUrl = rewritten.lineSequence().first { it.startsWith("http://127.0.0.1:") && it.contains("/p/") }
      assertTrue(rewritten.contains("#EXT-X-ENDLIST"))

      val sink = ByteArrayOutputStream()
      VodHlsProxy.setRecording(sink)
      assertArrayEquals(segment, get(segmentUrl))
      val deadline = System.currentTimeMillis() + 2_000
      while (sink.size() < segment.size && System.currentTimeMillis() < deadline) Thread.sleep(20)
      assertArrayEquals(segment, sink.toByteArray())

      // Playlists are never appended to the recording.
      String(get(proxied))
      Thread.sleep(100)
      assertEquals(segment.size, sink.size())

      // After detaching, further segments are proxied but not recorded.
      VodHlsProxy.clearRecording()
      assertArrayEquals(segment, get(segmentUrl))
      Thread.sleep(100)
      assertEquals(segment.size, sink.size())
    } finally {
      VodHlsProxy.stop()
    }
  }
}
