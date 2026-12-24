package com.example

import com.example.strorrent.StremioAddon
import com.example.strorrent.StremioClient
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.json.JSONArray
import org.json.JSONObject
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StremioStreamParsingTest {

  @Test
  fun `drops RealDebrid error rows and dedupes by infoHash within an addon`() {
    val arr = JSONArray()
      .put(JSONObject().put("name", "Torrentio\nRD error").put("title", "Invalid RealDebrid ApiKey/Token!")
        .put("url", "https://example.invalid/failed_access_v3.mp4"))
      .put(JSONObject().put("name", "Torrentio").put("title", "Dune 720p").put("infoHash", "abc123"))
      .put(JSONObject().put("name", "Torrentio").put("title", "Dune 1080p").put("infoHash", "abc123"))
      .put(JSONObject().put("name", "Addon Latam").put("title", "Duna Latino").put("url", "https://example.invalid/v.mp4"))

    val parsed = StremioClient.parseStreams(arr, StremioAddon.REAL_DEBRID)
    assertEquals(2, parsed.size)
    assertEquals("abc123", parsed[0].infoHash)
    assertEquals(StremioAddon.REAL_DEBRID, parsed[1].addon)
  }
}
