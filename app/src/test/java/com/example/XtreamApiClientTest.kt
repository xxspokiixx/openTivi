package com.example

import com.example.data.network.XtreamApiClient
import com.sun.net.httpserver.HttpServer
import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.InetSocketAddress
import java.nio.charset.StandardCharsets

class XtreamApiClientTest {

  private fun serve(action: String, json: String, block: (String) -> Unit) {
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    server.createContext("/player_api.php") { exchange ->
      val query = exchange.requestURI.rawQuery.orEmpty()
      val body = if (query.contains("action=$action")) json else "[]"
      val bytes = body.toByteArray(StandardCharsets.UTF_8)
      exchange.responseHeaders.set("Content-Type", "application/json")
      exchange.sendResponseHeaders(200, bytes.size.toLong())
      exchange.responseBody.use { it.write(bytes) }
    }
    server.start()
    try {
      block("http://127.0.0.1:${server.address.port}")
    } finally {
      server.stop(0)
    }
  }

  @Test
  fun `vod streams parse numeric rating and added from provider`() {
    val json = """[{"stream_id":605526,"name":"Movie","stream_icon":null,"category_id":"36","container_extension":"mkv","rating":7.5,"added":1795880901}]"""
    serve("get_vod_streams", json) { server ->
      val vods = XtreamApiClient().fetchVodStreams(server, "u", "p", "")
      assertEquals(1, vods.size)
      assertEquals(605526L, vods.first().streamId)
      assertEquals("mkv", vods.first().containerExtension)
    }
  }

  @Test
  fun `vod streams tolerate null names from provider`() {
    val json = """[{"stream_id":1,"name":"Movie","container_extension":"mkv"},{"stream_id":2,"name":null,"container_extension":"mp4"}]"""
    serve("get_vod_streams", json) { server ->
      val vods = XtreamApiClient().fetchVodStreams(server, "u", "p", "")
      assertEquals(2, vods.size)
      assertEquals(null, vods[1].name)
      assertEquals(2L, vods[1].streamId)
    }
  }

  @Test
  fun `series info parses string episode number from provider`() {
    val json = """{"episodes":{"1":[{"id":"612023","episode_num":"1","title":"E1","container_extension":"mkv"}]}}"""
    serve("get_series_info", json) { server ->
      val info = XtreamApiClient().fetchSeriesInfo(server, "u", "p", 2851, "")
      val episode = info?.episodes?.get("1")?.firstOrNull()
      assertEquals("612023", episode?.id)
      assertEquals(1, episode?.episodeNum)
    }
  }
}
