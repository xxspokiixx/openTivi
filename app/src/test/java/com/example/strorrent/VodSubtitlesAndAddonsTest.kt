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
    assertNull(BuiltinAddonConfig.cometStreamBase("  ", "  "))
    assertNull(BuiltinAddonConfig.jackettioStreamBase("  ", "  "))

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
    assertEquals("", latinoboxJson.getString("torboxApiKey"))

    val torboxCometJson = JSONObject(
      String(
        Base64.decode(BuiltinAddonConfig.cometStreamBase("", "tb-key")!!.substringAfterLast('/'), Base64.DEFAULT),
        Charsets.UTF_8,
      ),
    )
    val tbOnlyServices = torboxCometJson.getJSONArray("debridServices")
    assertEquals(1, tbOnlyServices.length())
    assertEquals("torbox", tbOnlyServices.getJSONObject(0).getString("service"))
    assertEquals("tb-key", tbOnlyServices.getJSONObject(0).getString("apiKey"))

    val bothCometJson = JSONObject(
      String(
        Base64.decode(BuiltinAddonConfig.cometStreamBase("rd-key", "tb-key")!!.substringAfterLast('/'), Base64.DEFAULT),
        Charsets.UTF_8,
      ),
    )
    val bothServices = bothCometJson.getJSONArray("debridServices")
    assertEquals(2, bothServices.length())
    assertEquals("realdebrid", bothServices.getJSONObject(0).getString("service"))
    assertEquals("torbox", bothServices.getJSONObject(1).getString("service"))
    assertEquals("tb-key", bothServices.getJSONObject(1).getString("apiKey"))

    val torboxJackettioJson = JSONObject(
      String(
        Base64.decode(BuiltinAddonConfig.jackettioStreamBase("rd-key", "tb-key")!!.substringAfterLast('/'), Base64.DEFAULT),
        Charsets.UTF_8,
      ),
    )
    assertEquals("torbox", torboxJackettioJson.getString("debridId"))
    assertEquals("tb-key", torboxJackettioJson.getString("debridApiKey"))
    val tbOnlyJackettioJson = JSONObject(
      String(
        Base64.decode(BuiltinAddonConfig.jackettioStreamBase("", " tb-key ")!!.substringAfterLast('/'), Base64.DEFAULT),
        Charsets.UTF_8,
      ),
    )
    assertEquals("torbox", tbOnlyJackettioJson.getString("debridId"))
    assertEquals("tb-key", tbOnlyJackettioJson.getString("debridApiKey"))

    val torboxLatinoBase = BuiltinAddonConfig.latinoBoxStreamBase(" tb-key ")
    val torboxLatinoJson = JSONObject(
      String(
        Base64.decode(torboxLatinoBase.substringAfter("/c/"), Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP),
        Charsets.UTF_8,
      ),
    )
    assertEquals("tb-key", torboxLatinoJson.getString("torboxApiKey"))
    assertEquals("cascade_latino", torboxLatinoJson.getString("langMode"))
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

  @Test
  fun `parse streams drops torrentio debrid error placeholders`() {
    val streams = JSONArray()
      .put(JSONObject().put("name", "Torrentio\nTB error").put("title", "Invalid TorBox ApiKey/Token!")
        .put("url", "https://torrentio.strem.fun/videos/failed_access_v3.mp4"))
      .put(JSONObject().put("name", "Torrentio\nRD error").put("title", "Invalid RealDebrid ApiKey/Token!")
        .put("url", "https://torrentio.strem.fun/videos/failed_access_v3.mp4"))
      .put(JSONObject().put("name", "[❌] torbox").put("title", "[TB] Movie")
        .put("description", "torbox: Invalid API key.\nPlease check your configuration."))
      .put(JSONObject().put("name", "Torrentio\n1080p").put("title", "Movie 2024 1080p")
        .put("infoHash", "abc123"))
    val parsed = StremioClient.parseStreams(streams, StremioAddon.REAL_DEBRID)
    assertEquals(1, parsed.size)
    assertEquals("Torrentio\n1080p", parsed[0].name)
  }

  @Test
  fun `torrentio debrid url carries realdebrid and torbox keys`() {
    assertEquals(
      "https://torrentio.strem.fun/limit=3|realdebrid=rd-key|torbox=tb-key",
      StremioClient.streamBaseFor(StremioAddon.REAL_DEBRID, "rd-key", "tb-key"),
    )
    assertEquals(
      "https://torrentio.strem.fun/limit=3|torbox=tb-key",
      StremioClient.streamBaseFor(StremioAddon.REAL_DEBRID, "", "tb-key"),
    )
    assertNull(StremioClient.streamBaseFor(StremioAddon.REAL_DEBRID, "", ""))
    assertNull(StremioClient.streamBaseFor(StremioAddon.COMET, "", ""))
    assertTrue(
      StremioClient.streamBaseFor(StremioAddon.LATINOBOX, "", "tb-key")!!
        .startsWith("https://latinobox.daleplay.biz/c/"),
    )
  }

  @Test
  fun `torbox prefs store trimmed key`() {
    val context = ApplicationProvider.getApplicationContext<Application>()
    val prefs = StrorrentPrefs(context)
    try {
      prefs.torboxKey = "  tb-secret  "
      assertEquals("tb-secret", prefs.torboxKey)
      assertEquals("tb-secret", StrorrentPrefs(context).torboxKey)
      val pending = TorBoxDeviceLogin("dev-1", "123456", "https://tor.box/link", 5, 600, 99_000L)
      prefs.saveTorboxPending(pending)
      val restored = prefs.torboxPending()
      assertNotNull(restored)
      assertEquals("dev-1", restored!!.deviceCode)
      assertEquals("123456", restored.userCode)
      assertEquals(99_000L, restored.expiresAtMillis)
      prefs.clearTorboxPending()
      assertNull(prefs.torboxPending())
    } finally {
      prefs.torboxKey = ""
      prefs.clearTorboxPending()
    }
  }

  @Test
  fun `torbox device flow responses parse login, polling and account`() {
    val start = TorBoxAuth.parseDeviceLogin(
      """{"success":true,"error":null,"detail":"ok","data":{"device_code":"dev-123","code":"654321","interval":5,"expires_in":600,"verification_url":"https://torbox.app/oauth/device?app=openTivi","verification_url_complete":"https://torbox.app/oauth/device?app=openTivi&code=654321","friendly_verification_url":"https://tor.box/link"}}""",
    )
    assertNotNull(start)
    assertEquals("dev-123", start!!.deviceCode)
    assertEquals("654321", start.userCode)
    assertEquals("https://tor.box/link", start.verificationUrl)
    assertEquals(5, start.intervalSec)
    assertEquals(600, start.expiresInSec)
    assertNull(TorBoxAuth.parseDeviceLogin("""{"success":false,"error":"BAD","detail":"no"}"""))

    val pending = TorBoxAuth.parseTokenResponse(
      400,
      """{"success":false,"error":"DEVICE_CODE_NOT_USED","detail":"wait","data":null}""",
    )
    assertTrue(pending.pending)
    assertNull(pending.apiKey)
    val approved = TorBoxAuth.parseTokenResponse(
      200,
      """{"success":true,"error":null,"detail":"ok","data":{"access_token":"api-key-1","token_type":"Bearer"}}""",
    )
    assertEquals("api-key-1", approved.apiKey)
    assertFalse(approved.pending)
    val expired = TorBoxAuth.parseTokenResponse(
      400,
      """{"success":false,"error":"ITEM_NOT_FOUND","detail":"expired","data":null}""",
    )
    assertFalse(expired.pending)
    assertTrue(expired.error.isNotBlank())
    assertTrue(TorBoxAuth.parseTokenResponse(429, "").pending)
    // Transient/unrecognized failures keep polling; plan restrictions stop with the server detail.
    assertTrue(TorBoxAuth.parseTokenResponse(400, """{"success":false,"error":"SOMETHING_ELSE","detail":"try later"}""").pending)
    assertTrue(TorBoxAuth.parseTokenResponse(502, "bad gateway").pending)
    val restricted = TorBoxAuth.parseTokenResponse(
      403,
      """{"success":false,"error":"PLAN_RESTRICTED_FEATURE","detail":"Device login requires a paid plan"}""",
    )
    assertFalse(restricted.pending)
    assertEquals("Device login requires a paid plan", restricted.error)

    val account = TorBoxAuth.parseAccount(
      """{"success":true,"data":{"email":"me@example.com","plan":2,"is_subscribed":true}}""",
    )
    assertNotNull(account)
    assertEquals("me@example.com", account!!.email)
    assertTrue(account.subscribed)
    assertEquals(2, account.plan)
  }

  private fun JSONArray.strings(): List<String> = (0 until length()).map { optString(it) }
}
