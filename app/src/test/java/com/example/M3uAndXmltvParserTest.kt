package com.example

import com.example.data.parser.M3uParser
import com.example.data.parser.XmltvParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class M3uAndXmltvParserTest {

  @Test
  fun `m3u parser extracts channels, attributes, catchup, and vod items`() {
    val sample = """
      #EXTM3U url-tvg="http://epg.example.com/guide.xml"
      #EXTINF:-1 tvg-id="bbc1.uk" tvg-chno="101" tvg-logo="http://logo/bbc.png" group-title="News" catchup="shift" catchup-days="3",UK: BBC One HD
      http://stream.example.com/live/bbc1.ts
      #EXTINF:-1 group-title="VOD Movies",Sample Movie
      http://stream.example.com/movie/sample.mkv
    """.trimIndent()

    val res = M3uParser.parse(
      inputStream = ByteArrayInputStream(sample.toByteArray()),
      prefixesToRemove = "UK:",
      suffixesToRemove = "HD",
    )

    assertEquals(listOf("http://epg.example.com/guide.xml"), res.headerTvgUrls)
    assertEquals(1, res.channels.size)
    val ch = res.channels.first()
    assertEquals("BBC One", ch.name)
    assertEquals("bbc1.uk", ch.tvgId)
    assertEquals(101, ch.tvgChNo)
    assertEquals("News", ch.groupTitle)
    assertEquals(72, ch.catchupHours)
    assertEquals(1, res.vodItems.size)
    assertEquals("Sample Movie", res.vodItems.first().name)
  }

  @Test
  fun `bundled mihogar catalog parses all channels`() {
    val input = RuntimeEnvironment.getApplication().assets.open("mihogar.m3u")
    val res = M3uParser.parse(input, "", "")
    assertTrue(res.channels.size >= 190)
    assertTrue(res.channels.any { it.groupTitle.equals("Películas", ignoreCase = true) })
    assertTrue(res.channels.any { it.groupTitle.equals("Series", ignoreCase = true) })
    assertTrue(res.channels.all { it.url.startsWith("http://") || it.url.startsWith("https://") })
  }

  @Test
  fun `xmltv parser extracts channels and programmes`() {
    val xml = """
      <?xml version="1.0" encoding="UTF-8"?>
      <tv>
        <channel id="bbc1.uk">
          <display-name>BBC One</display-name>
          <icon src="http://logo/bbc1.png" />
        </channel>
        <programme start="20260401120000 +0000" stop="20260401130000 +0000" channel="bbc1.uk">
          <title>Midday News</title>
          <desc>Daily headlines.</desc>
          <category>News</category>
        </programme>
      </tv>
    """.trimIndent()

    val res = XmltvParser.parse(
      rawInputStream = ByteArrayInputStream(xml.toByteArray()),
      storeDescriptions = true,
    )

    assertEquals(1, res.channels.size)
    assertEquals("bbc1.uk", res.channels.first().xmltvId)
    assertEquals(1, res.programs.size)
    val prog = res.programs.first()
    assertEquals("Midday News", prog.title)
    assertEquals("Daily headlines.", prog.description)
    assertTrue(prog.stopEpochSeconds - prog.startEpochSeconds == 3600L)
  }
}
