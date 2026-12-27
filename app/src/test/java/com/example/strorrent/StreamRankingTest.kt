package com.example.strorrent

import org.junit.Assert.assertEquals
import org.junit.Test

class StreamRankingTest {
  private fun stream(name: String, title: String, url: String? = null, hash: String? = null) =
    StremioStream(name, title, hash, null, url, emptyList(), "", StremioAddon.SPANISH_STREAMS)

  @Test
  fun `low RAM ranks direct 1080p single episode above 4K Dolby Vision season pack`() {
    val heavy = stream(
      "Spanish Streams",
      "The.Rings.Of.Power.S01.COMPLETE.2160p.Dolby.Vision.x265.MP4",
      hash = "heavy",
    )
    val light = stream("Spanish Streams", "The.Rings.Of.Power.S01E01.1080p.WEB", hash = "light")
    val direct = stream("Real-Debrid", "Rings of Power S01E01 720p", url = "https://direct/video", hash = "direct")

    val ranked = StremioClient.rankStreams(listOf(heavy, light, direct), lowRam = true)
    assertEquals(listOf("direct", "light", "heavy"), ranked.map { it.infoHash })
  }

  @Test
  fun `normal device still prefers lighter single episode over 4K pack`() {
    val heavy = stream("Torrentio", "Show.S01.COMPLETE.2160p.4K.HDR", hash = "heavy")
    val light = stream("Torrentio", "Show.S01E01.720p", hash = "light")
    val ranked = StremioClient.rankStreams(listOf(heavy, light), lowRam = false)
    assertEquals(listOf("light", "heavy"), ranked.map { it.infoHash })
  }
}
