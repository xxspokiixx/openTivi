package com.example

import com.example.data.network.XtreamApiClient
import com.example.data.network.xtreamDurationMinutes
import com.example.data.network.xtreamYear
import com.sun.net.httpserver.HttpServer
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetSocketAddress
import java.nio.charset.StandardCharsets

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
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

  @Test
  fun `vod info parses synopsis metadata and duration`() {
    val json = """{"info":{"plot":"Una sinopsis","name":"English Title","o_name":"Original Title","genre":"Action","cast":"A, B","director":"Dir","releasedate":"2024-05-01","duration_secs":5880,"rating":"7.8","youtube_trailer":"yt","movie_image":"img"},"movie_data":{}}"""
    serve("get_vod_info", json) { server ->
      val info = XtreamApiClient().fetchVodInfo(server, "u", "p", 605526, "")
      assertEquals("Una sinopsis", info?.plot)
      assertEquals("English Title", info?.title)
      assertEquals("Original Title", info?.originalTitle)
      assertEquals("A, B", info?.cast)
      assertEquals("2024", info?.year)
      assertEquals(98, info?.durationMinutes)
      assertEquals(7.8, info?.rating ?: 0.0, 0.001)
      assertEquals("yt", info?.trailerUrl)
      assertEquals("img", info?.image)
    }
  }

  @Test
  fun `series info parses series metadata and episode synopsis`() {
    val json = """{"info":{"plot":"Serie plot","genre":"Drama","cast":"C","releaseDate":"2020-01-02","rating":"8.1","cover":"cov"},"episodes":{"2":[{"id":"10","episode_num":"1","title":"Ep","container_extension":"mkv","info":{"plot":"Ep plot","duration_secs":2700}}]}}"""
    serve("get_series_info", json) { server ->
      val info = XtreamApiClient().fetchSeriesInfo(server, "u", "p", 10, "")
      assertEquals("Serie plot", info?.info?.plot)
      assertEquals("2020", xtreamYear(info?.info?.releaseDate))
      val episode = info?.episodes?.get("2")?.firstOrNull()
      assertEquals("Ep plot", episode?.info?.plot)
      assertEquals(45, xtreamDurationMinutes(episode?.info?.durationSecs, episode?.info?.duration))
    }
  }

  @Test
  fun `duration and year helpers accept common provider formats`() {
    assertEquals(92, xtreamDurationMinutes(null, "01:32:00"))
    assertEquals(6, xtreamDurationMinutes(null, "05:30"))
    assertEquals(90, xtreamDurationMinutes(null, "90 min"))
    assertEquals(0, xtreamDurationMinutes(null, ""))
    assertEquals("2024", xtreamYear("2024-05-01"))
  }
}
