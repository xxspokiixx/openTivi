package com.example.strorrent

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject

/** Builds the configured path for built-in addons that read settings from a base64 URL segment. */
object BuiltinAddonConfig {
  private const val LATINOBOX_USER_KEY = "usr_p2p_cdcadb07d6880000a9a"

  /** Comet: Spanish/Latino + English only; Real-Debrid and/or TorBox keys when set (ElfHosted rejects torrent-only). */
  fun cometStreamBase(debridKey: String, torboxKey: String = ""): String? {
    val rd = debridKey.trim()
    val tb = torboxKey.trim()
    if (rd.isEmpty() && tb.isEmpty()) return null
    val debridServices = JSONArray()
    if (rd.isNotEmpty()) {
      debridServices.put(JSONObject().put("service", "realdebrid").put("apiKey", rd))
    }
    if (tb.isNotEmpty()) {
      debridServices.put(JSONObject().put("service", "torbox").put("apiKey", tb))
    }
    val languages = JSONArray().put("la").put("es").put("en")
    val settings = JSONObject()
      .put("maxResultsPerResolution", 0)
      .put("maxSize", 0)
      .put("cachedOnly", false)
      .put("sortCachedUncachedTogether", false)
      .put("removeTrash", true)
      .put("resultFormat", JSONArray().put("all"))
      .put("debridServices", debridServices)
      .put("enableTorrent", true)
      .put("deduplicateStreams", false)
      .put("scrapeDebridAccountTorrents", false)
      .put("debridStreamProxyPassword", "")
      .put("languages", JSONObject()
        .put("required", languages)
        .put("allowed", JSONArray().put("la").put("es").put("en"))
        .put("exclude", JSONArray())
        .put("preferred", JSONArray().put("la").put("es").put("en")))
      .put("resolutions", JSONObject())
      .put("options", JSONObject()
        .put("remove_ranks_under", -10000000000L)
        .put("allow_english_in_languages", true)
        .put("remove_unknown_languages", false))
    val encoded = Base64.encodeToString(settings.toString().toByteArray(), Base64.NO_WRAP)
    return "${StremioAddon.COMET.baseUrl}/$encoded"
  }

  /** Jackettio: single-debrid config; TorBox takes priority when set, then Real-Debrid. */
  fun jackettioStreamBase(debridKey: String, torboxKey: String = ""): String? {
    val rd = debridKey.trim()
    val tb = torboxKey.trim()
    val (debridId, key) = when {
      tb.isNotEmpty() -> "torbox" to tb
      rd.isNotEmpty() -> "realdebrid" to rd
      else -> return null
    }
    val config = JSONObject()
      .put("qualities", JSONArray().put(0).put(720).put(1080))
      .put("excludeKeywords", JSONArray())
      .put("maxTorrents", 8)
      .put("priotizeLanguages", JSONArray().put("spanish").put("english"))
      .put("priotizePackTorrents", 2)
      .put("forceCacheNextEpisode", false)
      .put("sortCached", JSONArray()
        .put(JSONArray().put("quality").put(true))
        .put(JSONArray().put("size").put(true)))
      .put("sortUncached", JSONArray().put(JSONArray().put("seeders").put(true)))
      .put("hideUncached", false)
      .put("indexerTimeoutSec", 60)
      .put("passkey", "")
      .put("metaLanguage", "")
      .put("enableMediaFlow", false)
      .put("mediaflowProxyUrl", "")
      .put("mediaflowApiPassword", "")
      .put("mediaflowPublicIp", "")
      .put("stremthruUrl", "http://elfhosted-internal.stremthru")
      .put("debridId", debridId)
      .put("debridApiKey", key)
    val encoded = Base64.encodeToString(config.toString().toByteArray(), Base64.NO_WRAP)
    return "${StremioAddon.JACKETTIO.baseUrl}/$encoded"
  }

  /** LatinoBox P2P (Latino first, then Castellano, then English); TorBox key when set. */
  fun latinoBoxStreamBase(torboxKey: String = ""): String {
    val config = JSONObject()
      .put("userKey", LATINOBOX_USER_KEY)
      .put("torboxApiKey", torboxKey.trim())
      .put("alldebridApiKey", "")
      .put("resolutions", JSONArray().put("2160p").put("1080p").put("720p").put("480p"))
      .put("maxSizeGB", 120)
      .put("allowCam", false)
      .put("onlyCached", false)
      .put("langMode", "cascade_latino")
    val encoded = Base64.encodeToString(
      config.toString().toByteArray(),
      Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
    )
    return "${StremioAddon.LATINOBOX.baseUrl}/c/$encoded"
  }
}
