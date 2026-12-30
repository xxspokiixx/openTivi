package com.example.strorrent

import android.app.Application
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.ServerSocket
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VodSubtitlesAndAddonsTest {

  @Test
  fun `subtitle codec normalizes opensubtitles v3 languages and builds labels`() {
    val json = JSONObject().put(
      "subtitles",
      JSONArray()
        .put(JSONObject().put("id", "1").put("url", "https://subs.example/a.srt")
          .put("lang", "eng").put("subtitleFileName", "Show.S01E02.720p.srt"))
        .put(JSONObject().put("id", "2").put("url", "https://subs.example/b.srt").put("lang", "spa"))
        .put(JSONObject().put("id", "3").put("url", "https://subs.example/c.srt").put("lang", "spl"))
        .put(JSONObject().put("id", "4").put("url", "https://subs.example/d.srt").put("lang", "por")),
    )
    val parsed = SubtitleCodec.parseAddon(json)
    assertEquals(listOf("en", "es", "es", "por"), parsed.map { it.language })
    assertTrue(parsed[0].label.startsWith("English • Show.S01E02"))
    assertEquals("es", SubtitleLanguages.normalize("es-ES"))
    assertEquals("en", SubtitleLanguages.normalize("ENG"))
  }

  @Test
  fun `builtin addons include the new sources with en es latino configs`() {
    val ids = StremioAddon.BUILTINS.map { it.id }
    assertTrue(ids.containsAll(listOf("comet", "jackettio", "latinobox", "eastframe")))
    assertFalse(StremioAddon.EASTFRAME.supports(StremioAddon.RES_STREAM))
    assertTrue(StremioAddon.EASTFRAME.supports(StremioAddon.RES_CATALOG))

    assertNull(BuiltinAddonConfig.cometStreamBase("  "))
    assertNull(BuiltinAddonConfig.jackettioStreamBase("  "))

    val cometBase = BuiltinAddonConfig.cometStreamBase("rd-key")
    assertNotNull(cometBase)
    val cometJson = JSONObject(
      String(Base64.decode(cometBase!!.substringAfterLast('/'), Base64.DEFAULT), Charsets.UTF_8),
    )
    val cometLangs = cometJson.getJSONObject("languages")
    assertEquals(listOf("la", "es", "en"), cometLangs.getJSONArray("required").strings())
    assertEquals(listOf("la", "es", "en"), cometLangs.getJSONArray("preferred").strings())
    assertEquals("realdebrid", cometJson.getJSONArray("debridServices").getJSONObject(0).getString("service"))
    assertEquals("rd-key", cometJson.getJSONArray("debridServices").getJSONObject(0).getString("apiKey"))
    assertTrue(cometJson.getBoolean("enableTorrent"))

    val jackettioBase = BuiltinAddonConfig.jackettioStreamBase("rd-key")
    val jackettioJson = JSONObject(
      String(Base64.decode(jackettioBase!!.substringAfterLast('/'), Base64.DEFAULT), Charsets.UTF_8),
    )
    assertEquals("realdebrid", jackettioJson.getString("debridId"))
    assertEquals("rd-key", jackettioJson.getString("debridApiKey"))
    assertEquals(listOf("spanish", "english"), jackettioJson.getJSONArray("priotizeLanguages").strings())

    val latinoboxBase = BuiltinAddonConfig.latinoBoxStreamBase()
    assertTrue(latinoboxBase.startsWith("https://latinobox.daleplay.biz/c/"))
    val latinoboxJson = JSONObject(
      String(
        Base64.decode(latinoboxBase.substringAfter("/c/"), Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP),
        Charsets.UTF_8,
      ),
    )
    assertEquals("cascade_latino", latinoboxJson.getString("langMode"))
    assertTrue(latinoboxJson.getString("userKey").isNotBlank())
    assertEquals(4, latinoboxJson.getJSONArray("resolutions").length())
  }

  @Test
  fun `pickImdbId matches by title and year`() {
    val hits = listOf(
      StremioMeta("tt0460681", "Supernatural", "2005", "series", ""),
      StremioMeta("tt1234567", "Supernatural: The Anime Series", "2011", "series", ""),
    )
    assertEquals("tt0460681", StremioClient.pickImdbId(hits, "Supernatural", "2005"))
    assertEquals("tt0460681", StremioClient.pickImdbId(hits, "supernatural", ""))
    assertNull(StremioClient.pickImdbId(hits, "Something Else", "2020"))
    val movies = listOf(
      StremioMeta("tt0914863", "The Boy in the Striped Pajamas", "2008", "movie", ""),
      StremioMeta("tt9999999", "The Boy", "2016", "movie", ""),
    )
    assertNull(StremioClient.pickImdbId(movies, "El Nino con La Pijama de Rayas", ""))
    assertEquals("tt0914863", StremioClient.pickImdbId(movies, "The Boy in the Striped Pajamas", "2008"))
  }

  @Test
  fun `health check keeps streams that answer 403`() = runBlocking {
    val server = ServerSocket(0)
    val acceptor = thread(isDaemon = true) {
      repeat(4) {
        runCatching {
          server.accept().use { socket ->
            socket.getInputStream().read(ByteArray(512))
            socket.getOutputStream().write(
              "HTTP/1.1 403 Forbidden\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray(),
            )
            socket.getOutputStream().flush()
          }
        }
      }
    }
    try {
      val url = "http://127.0.0.1:${server.localPort}/video.m3u8"
      val stream = StremioStream(
        name = "Addon Latam",
        title = "Opcion 1\nSupernatural T1E02\nLatino",
        infoHash = null,
        fileIdx = null,
        url = url,
        sources = emptyList(),
        bingeGroup = "",
        addon = StremioAddon.ENOROZCO,
      )
      val checked = StreamHealthChecker.checkAll(listOf(stream), OkHttpClient(), timeoutMs = 2_000L)
      assertEquals(1, checked.size)
      assertEquals(403, checked[0].health?.status)
      assertFalse(checked[0].health?.ok ?: true)
    } finally {
      runCatching { server.close() }
      acceptor.join(1_000L)
    }
  }

  @Test
  fun `realdebrid oauth prefs store and clear tokens`() {
    val context = ApplicationProvider.getApplicationContext<Application>()
    val prefs = StrorrentPrefs(context)
    try {
      prefs.saveRealDebridOauth("access", "refresh", "cid", "secret", 3600)
      assertEquals("access", prefs.realdebridKey)
      assertEquals("refresh", prefs.realdebridRefreshToken)
      assertEquals("cid", prefs.realdebridOauthClientId)
      assertEquals("secret", prefs.realdebridOauthClientSecret)
      assertTrue(prefs.realdebridTokenExpiresAt > System.currentTimeMillis())
      prefs.clearRealDebridOauth()
      assertEquals("", prefs.realdebridRefreshToken)
      assertEquals("access", prefs.realdebridKey)
    } finally {
      prefs.realdebridKey = ""
      prefs.clearRealDebridOauth()
    }
  }

  private fun JSONArray.strings(): List<String> = (0 until length()).map { optString(it) }
}
