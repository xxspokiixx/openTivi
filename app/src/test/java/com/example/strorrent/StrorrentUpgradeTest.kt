package com.example.strorrent

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.prefs.PlayerEngine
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StrorrentUpgradeTest {

  private fun stream(
    name: String = "Torrentio",
    title: String,
    url: String? = null,
    hash: String? = null,
    addon: StremioAddon = StremioAddon.TORRENTIO,
    health: StreamHealth? = null,
  ) = StremioStream(name, title, hash, null, url, emptyList(), "", addon, health = health)

  @Test
  fun `stream classifier detects quality language and size`() {
    val s = stream(title = "Movie.2024.1080p.WEB-DL.Latino \uD83D\uDCBE 1.4 GB")
    assertEquals("1080p", StreamClassifier.resolution(s))
    assertEquals("es", StreamClassifier.languageTag(s))
    assertEquals((1.4 * 1024 * 1024 * 1024).toLong(), StreamClassifier.sizeBytes("${s.name} ${s.title}"))
    assertFalse(StreamClassifier.isSeasonPack(s))

    val pack = stream(title = "Show.S01.COMPLETE.2160p.HDR")
    assertEquals("2160p", StreamClassifier.resolution(pack))
    assertTrue(StreamClassifier.isSeasonPack(pack))

    val english = stream(name = "Torrentio", title = "Film 720p English")
    assertEquals("720p", StreamClassifier.resolution(english))
    assertEquals("en", StreamClassifier.languageTag(english))
  }

  @Test
  fun `stream filters apply quality language and direct-only`() {
    val directEs = stream(title = "Film 1080p Castellano", url = "https://cdn.example/a.mkv")
    val torrentEn = stream(title = "Film 720p English", hash = "abc")
    val torrent4k = stream(title = "Film 2160p Latino", hash = "def")
    val all = listOf(directEs, torrentEn, torrent4k)

    assertEquals(
      listOf(directEs),
      filterStreams(all, StreamFilter(quality = "1080p", language = "es", directOnly = true)),
    )
    assertTrue(filterStreams(all, StreamFilter(language = "en")).contains(torrentEn))
    assertFalse(filterStreams(all, StreamFilter(language = "es")).contains(torrentEn))
    assertEquals(listOf(directEs), filterStreams(all, StreamFilter(directOnly = true)))
  }

  @Test
  fun `rank boosts healthy and known good streams without changing base order`() {
    val plain = stream(title = "Film 1080p", hash = "h1")
    val healthy = plain.copy(health = StreamHealth(ok = true, status = 200, latencyMs = 80L))
    val ranked = StremioClient.rankStreams(listOf(plain, healthy), lowRam = false)
    assertEquals(healthy, ranked.first())
    assertEquals(plain, ranked.last())
    // With empty health/known-good inputs the historical ordering is unchanged.
    val a = stream(title = "A 720p", hash = "a")
    val b = stream(title = "B 1080p", hash = "b")
    assertEquals(listOf("a", "b"), StremioClient.rankStreams(listOf(b, a), lowRam = true).map { it.infoHash })
  }

  @Test
  fun `stream sources classify direct hls torrent and usenet`() {
    assertEquals(
      StreamSource.DirectUrl("https://cdn.example/a.mp4", hls = false),
      StreamSources.classify(stream(title = "x", url = "https://cdn.example/a.mp4")),
    )
    assertEquals(
      StreamSource.DirectUrl("https://cdn.example/live/master.m3u8?token=1", hls = true),
      StreamSources.classify(stream(title = "x", url = "https://cdn.example/live/master.m3u8?token=1")),
    )
    val torrent = stream(
      title = "x",
      hash = "ABC",
    ).copy(sources = listOf("tracker:udp://t.example:1/announce", "dht:abc"))
    assertEquals(
      StreamSource.Torrent("ABC", null, listOf("udp://t.example:1/announce")),
      StreamSources.classify(torrent),
    )
    assertTrue(StreamSources.classify(stream(title = "x", url = "https://x.example/a.nzb")) is StreamSource.Usenet)
    assertNull(StreamSources.classify(stream(title = "x")))
    assertNotNull(StreamResolverRegistry.resolverFor(StreamSource.Torrent("h", null, emptyList())))
  }

  @Test
  fun `playback planner builds engine chains and classifies issues`() {
    assertEquals(
      listOf(PlayerEngine.MPVRX, PlayerEngine.EXOPLAYER),
      StrorrentPlaybackPlanner.engineChain("auto", isLocalFile = true, mpvSupported = true),
    )
    assertEquals(
      listOf(PlayerEngine.EXOPLAYER),
      StrorrentPlaybackPlanner.engineChain("auto", isLocalFile = true, mpvSupported = false),
    )
    assertEquals(
      listOf(PlayerEngine.EXOPLAYER, PlayerEngine.MPVRX),
      StrorrentPlaybackPlanner.engineChain("exo", isLocalFile = true, mpvSupported = true),
    )
    assertEquals(
      listOf(PlayerEngine.MPVRX, PlayerEngine.EXOPLAYER),
      StrorrentPlaybackPlanner.engineChain("mpv", isLocalFile = false, mpvSupported = true),
    )
    assertEquals(
      listOf(PlayerEngine.JUSTPLAYER, PlayerEngine.EXOPLAYER, PlayerEngine.MPVRX),
      StrorrentPlaybackPlanner.engineChain(
        "auto",
        isLocalFile = false,
        mpvSupported = true,
        globalDefault = PlayerEngine.JUSTPLAYER,
      ),
    )

    assertEquals(PlaybackIssue.Http(403), StrorrentPlaybackPlanner.issueFromErrorMessage("Stream unavailable (HTTP 403)"))
    val decoder = StrorrentPlaybackPlanner.issueFromErrorMessage("Playback error (ERROR_CODE_DECODER_INIT_FAILED)")
    assertTrue(decoder is PlaybackIssue.Engine)
    assertTrue(StrorrentPlaybackPlanner.canFallback(decoder!!, PlayerEngine.EXOPLAYER))
    assertFalse(StrorrentPlaybackPlanner.canFallback(PlaybackIssue.Http(404), PlayerEngine.MPVRX))
    assertFalse(StrorrentPlaybackPlanner.canFallback(decoder, null))
    assertNull(StrorrentPlaybackPlanner.issueFromErrorMessage(""))
    assertEquals("exo", StrorrentPlaybackPlanner.nextEnginePreference("auto"))
    assertEquals("mpv", StrorrentPlaybackPlanner.nextEnginePreference("exo"))
    assertEquals("auto", StrorrentPlaybackPlanner.nextEnginePreference("mpv"))
  }

  @Test
  fun `addon codec roundtrips and normalizes manifest urls`() {
    val custom = StremioAddon(
      id = "custom_1",
      label = "My Addon",
      baseUrl = "https://addons.example/abc",
      transportUrl = "https://addons.example/abc/manifest.json",
      manifestName = "My Addon",
      resources = listOf("stream", "subtitles"),
      types = listOf("movie"),
    )
    val encoded = AddonCodec.encode(listOf(StremioAddon.TORRENTIO, custom))
    assertEquals(listOf(StremioAddon.TORRENTIO, custom), AddonCodec.decode(encoded))
    assertEquals(StremioAddon.BUILTINS, AddonCodec.mergeWithBuiltins(emptyList()))
    val merged = AddonCodec.mergeWithBuiltins(listOf(custom, StremioAddon.TORRENTIO))
    assertEquals(custom, merged.first())
    assertTrue(merged.any { it.id == StremioAddon.SPANISH_STREAMS.id })

    assertEquals("https://addon.example/manifest.json", AddonCodec.normalizeInput("stremio://addon.example/manifest.json"))
    assertEquals("https://addon.example/path/manifest.json", AddonCodec.normalizeInput("addon.example/path"))
    assertEquals("https://addon.example/manifest.json", AddonCodec.normalizeInput("https://addon.example/"))
    assertEquals("https://addon.example/cfg/manifest.json", AddonCodec.normalizeInput("https://addon.example/cfg/manifest.json"))
    assertNull(AddonCodec.normalizeInput(""))
    assertNull(AddonCodec.normalizeInput("bad url with spaces"))
    assertEquals("addon.example", AddonCodec.labelFromUrl("https://www.addon.example/manifest.json"))
  }

  @Test
  fun `search history dedupes case-insensitively and caps size`() {
    val next = SearchHistoryCodec.add(listOf("breaking bad", "dark"), "DARK")
    assertEquals(listOf("DARK", "breaking bad"), next)
    var history = emptyList<String>()
    repeat(20) { history = SearchHistoryCodec.add(history, "term$it") }
    assertEquals(SearchHistoryCodec.MAX, history.size)
    assertEquals("term19", history.first())
    assertEquals(next, SearchHistoryCodec.decode(SearchHistoryCodec.encode(next)))
  }

  @Test
  fun `watch progress resumes, marks finished and prunes`() {
    val entry = WatchProgressCodec.Entry(positionMs = 60_000L, durationMs = 100_000L, updatedAt = 1L)
    assertEquals(60_000L, entry.resumePositionMs())
    assertFalse(entry.finished)
    val finished = WatchProgressCodec.Entry(positionMs = 96_000L, durationMs = 100_000L, updatedAt = 1L)
    assertTrue(finished.finished)
    assertEquals(0L, finished.resumePositionMs())
    val justStarted = WatchProgressCodec.Entry(positionMs = 3_000L, durationMs = 100_000L, updatedAt = 1L)
    assertEquals(0L, justStarted.resumePositionMs())

    var map = WatchProgressCodec.put(emptyMap(), "tt1:1:1", 60_000L, 100_000L, now = 5L)
    map = WatchProgressCodec.put(map, "tt1:1:2", 0L, 0L, now = 6L)
    assertEquals(1, map.size)
    assertEquals(60_000L, WatchProgressCodec.decode(WatchProgressCodec.encode(map))["tt1:1:1"]?.positionMs)
    repeat(WatchProgressCodec.MAX_ENTRIES + 5) { i ->
      map = WatchProgressCodec.put(map, "id$i", 10_000L, 100_000L, now = 100L + i)
    }
    assertEquals(WatchProgressCodec.MAX_ENTRIES, map.size)
    assertFalse(map.containsKey("tt1:1:1"))
  }

  @Test
  fun `srt converter outputs webvtt with dotted timestamps`() {
    val srt = "\uFEFF1\r\n00:00:01,000 --> 00:00:04,500\r\nHola\r\n\r\n2\r\n00:00:05,000 --> 00:00:07,000\r\nMundo\r\n"
    val vtt = SrtConverter.srtToVtt(srt)
    assertTrue(vtt.startsWith("WEBVTT\n\n"))
    assertTrue(vtt.contains("00:00:01.000 --> 00:00:04.500"))
    assertFalse(vtt.contains(","))
    val vttInput = "WEBVTT\n\n00:01.000 --> 00:02.000\nhi\n"
    assertEquals(vttInput, SrtConverter.srtToVtt(vttInput))
  }

  @Test
  fun `subtitle codecs parse addon and opensubtitles payloads`() {
    val addonJson = JSONObject().put(
      "subtitles",
      JSONArray().put(
        JSONObject().put("id", "sub1").put("url", "https://subs.example/a.srt").put("lang", "es-ES"),
      ),
    )
    val addonSubs = SubtitleCodec.parseAddon(addonJson)
    assertEquals(1, addonSubs.size)
    assertEquals("es", addonSubs[0].language)
    assertEquals("sub1", addonSubs[0].id)
    assertEquals(StrorrentSubtitle.PROVIDER_STREMIO, addonSubs[0].provider)

    val osJson = JSONObject().put(
      "data",
      JSONArray().put(
        JSONObject().put(
          "attributes",
          JSONObject()
            .put("language", "es")
            .put("release", "Movie.1080p")
            .put("files", JSONArray().put(JSONObject().put("file_id", 42))),
        ),
      ),
    )
    val osSubs = SubtitleCodec.parseOpenSubtitles(osJson)
    assertEquals(1, osSubs.size)
    assertEquals(42, osSubs[0].fileId)
    assertEquals(StrorrentSubtitle.PROVIDER_OPENSUBTITLES, osSubs[0].provider)
    assertEquals("es", osSubs[0].language)
  }

  @Test
  fun `health helpers classify status and content ranges`() {
    assertTrue(StreamHealthChecker.isDefinitivelyDead(401))
    assertTrue(StreamHealthChecker.isDefinitivelyDead(403))
    assertTrue(StreamHealthChecker.isDefinitivelyDead(404))
    assertFalse(StreamHealthChecker.isDefinitivelyDead(500))
    assertFalse(StreamHealthChecker.isDefinitivelyDead(429))
    assertTrue(StreamHealthChecker.isAliveStatus(206))
    assertFalse(StreamHealthChecker.isAliveStatus(404))
    assertEquals(12_345L, StreamHealthChecker.totalFromContentRange("bytes 0-0/12345"))
    assertNull(StreamHealthChecker.totalFromContentRange("bytes 0-0/*"))
    assertEquals("abc123", StreamHealthKeys.key(stream(title = "x", hash = "ABC123")))
    val urlKey = StreamHealthKeys.key(stream(title = "x", url = "https://cdn.example/v.mp4"))
    assertTrue(urlKey.startsWith("u_"))
    assertEquals(urlKey, StreamHealthKeys.key(stream(title = "other", url = "https://cdn.example/v.mp4")))
  }

  @Test
  fun `torrent eta estimation`() {
    assertEquals(2L, TorrentStreamBridge.estimateEtaSec(1000L, 500L))
    assertEquals(0L, TorrentStreamBridge.estimateEtaSec(0L, 500L))
    assertEquals(0L, TorrentStreamBridge.estimateEtaSec(-5L, 500L))
    assertEquals(-1L, TorrentStreamBridge.estimateEtaSec(1000L, 0L))
  }

  @Test
  fun `next stream prefers same addon id even when label differs`() {
    val preferred = StremioAddon.TORRENTIO.copy(label = "Renamed")
    val other = stream(title = "a", hash = "a", addon = StremioAddon.SPANISH_STREAMS)
    val same = stream(title = "b", hash = "b", addon = StremioAddon.TORRENTIO).copy(bingeGroup = "grp")
    assertEquals(same, com.example.ui.selectNextStream(listOf(other, same), preferred, "grp"))
  }

  @Test
  fun `up next card shows only inside the configured window of a vod episode`() {
    val d = 100_000L
    assertTrue(shouldShowUpNextCard(true, true, d, d - 60_000L, 60, false))
    assertFalse(shouldShowUpNextCard(true, true, d, d - 60_001L, 60, false))
    assertFalse(shouldShowUpNextCard(true, true, d, d, 60, false))
    assertFalse(shouldShowUpNextCard(true, false, d, d - 10_000L, 60, false))
    assertFalse(shouldShowUpNextCard(true, true, d, d - 10_000L, 60, true))
    assertFalse(shouldShowUpNextCard(false, true, d, d - 10_000L, 60, false))
    assertTrue(shouldShowUpNextCard(true, true, d, d - 10_000L, 60, false))
    assertFalse(shouldShowUpNextCard(true, true, d, d - 10_000L, 60, false, guarded = true))
  }

  @Test
  fun `next episode helper follows list order across seasons and stops at finale`() {
    val episodes = listOf(
      StremioEpisode("e1", 1, 1, "One", thumbnail = "https://img/e1.jpg"),
      StremioEpisode("e2", 1, 2, "Two", thumbnail = "https://img/e2.jpg"),
      StremioEpisode("e3", 2, 1, "Three"),
    )
    assertEquals("e2", nextStrorrentEpisode(episodes, 1, 1)?.id)
    assertEquals("https://img/e2.jpg", nextStrorrentEpisode(episodes, 1, 1)?.thumbnail)
    assertEquals("e3", nextStrorrentEpisode(episodes, 1, 2)?.id)
    assertNull(nextStrorrentEpisode(episodes, 2, 1))
    assertNull(nextStrorrentEpisode(emptyList(), 1, 1))
    assertEquals("e1", nextStrorrentEpisode(episodes, 1, 0)?.id)
  }

  @Test
  fun `strorrent prefs persist settings addons history progress and offsets`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val prefs = StrorrentPrefs(app)
    assertEquals(StremioAddon.BUILTINS, prefs.addons())
    prefs.enginePreference = "mpv"
    prefs.seekStepSec = 15
    prefs.nextVideoNotificationSec = 30
    prefs.showEndsAt = false
    prefs.btMaxConnections = 80
    prefs.btDownloadLimitKbps = 2500
    prefs.btPrefixMb = 8
    prefs.btSeekPriority = false
    prefs.lowRamMode = "low"
    prefs.filterQuality = "1080p"
    prefs.filterLanguage = "es"
    prefs.filterDirectOnly = true
    prefs.subtitleLanguage = "en"
    prefs.realdebridKey = "  rd-key  "
    prefs.opensubtitlesApiKey = "os-key"
    prefs.addons().let { prefs.saveAddons(it.drop(1)) }
    prefs.addSearchQuery("dune")
    prefs.saveWatchProgress("tt1:1:1", 60_000L, 100_000L)
    prefs.setSubtitleOffsetMs("tt1:1:1", 750L)

    val reloaded = StrorrentPrefs(app)
    assertEquals("mpv", reloaded.enginePreference)
    assertEquals(15, reloaded.seekStepSec)
    assertEquals(30, reloaded.nextVideoNotificationSec)
    assertFalse(reloaded.showEndsAt)
    assertEquals(80, reloaded.btMaxConnections)
    assertEquals(2500, reloaded.btDownloadLimitKbps)
    assertEquals(8, reloaded.btPrefixMb)
    assertFalse(reloaded.btSeekPriority)
    assertEquals("low", reloaded.lowRamMode)
    assertTrue(reloaded.isLowRam(deviceDefault = false))
    assertEquals("low", reloaded.lowRamMode)
    assertEquals(StreamFilter("1080p", "es", true), reloaded.streamFilter())
    assertEquals("en", reloaded.subtitleLanguage)
    assertEquals("rd-key", reloaded.realdebridKey)
    assertEquals("os-key", reloaded.opensubtitlesApiKey)
    assertTrue(reloaded.addons().size >= StremioAddon.BUILTINS.size)
    assertEquals(listOf("dune"), reloaded.searchHistory())
    assertEquals(60_000L, reloaded.watchProgress("tt1:1:1")?.positionMs)
    assertEquals(750L, reloaded.subtitleOffsetMs("tt1:1:1"))
    assertEquals(0L, reloaded.subtitleOffsetMs("other"))
  }
}
