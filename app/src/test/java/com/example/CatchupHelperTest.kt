package com.example

import com.example.player.CatchupHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CatchupHelperTest {
  @Test fun `blank catchup source returns null`() {
    assertNull(CatchupHelper.buildUrl(null, 100, 200))
    assertNull(CatchupHelper.buildUrl("  ", 100, 200))
  }

  @Test fun `template placeholders are substituted with unix seconds and duration`() {
    val url = CatchupHelper.buildUrl("http://host/archive/1.m3u8?start=\${start}&end=\${end}&dur=\${duration}", 1000, 1900)
    assertEquals("http://host/archive/1.m3u8?start=1000&end=1900&dur=900", url)
  }

  @Test fun `source without placeholders gets start and end query`() {
    assertEquals("http://host/archive/1.m3u8?start=1000&end=1900", CatchupHelper.buildUrl("http://host/archive/1.m3u8", 1000, 1900))
    assertEquals("http://host/a?x=1&start=1000&end=1900", CatchupHelper.buildUrl("http://host/a?x=1", 1000, 1900))
  }
}
