package com.example.strorrent

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object AddonCodec {
  private const val VERSION = 1

  fun encode(addons: List<StremioAddon>): String {
    val array = JSONArray()
    addons.forEach { addon ->
      array.put(
        JSONObject()
          .put("id", addon.id)
          .put("label", addon.label)
          .put("baseUrl", addon.baseUrl)
          .put("transportUrl", addon.transportUrl)
          .put("builtin", addon.builtin)
          .put("enabled", addon.enabled)
          .put("manifestName", addon.manifestName)
          .put("manifestLogo", addon.manifestLogo)
          .put("resources", JSONArray(addon.resources))
          .put("types", JSONArray(addon.types)),
      )
    }
    return JSONObject().put("v", VERSION).put("addons", array).toString()
  }

  fun decode(json: String?): List<StremioAddon> {
    if (json.isNullOrBlank()) return emptyList()
    return runCatching {
      val array = JSONObject(json).optJSONArray("addons") ?: return emptyList()
      (0 until array.length()).mapNotNull { i ->
        val o = array.optJSONObject(i) ?: return@mapNotNull null
        val id = o.optString("id").trim()
        val baseUrl = o.optString("baseUrl").trim()
        val transportUrl = o.optString("transportUrl").trim()
        if (id.isEmpty() || (baseUrl.isEmpty() && transportUrl.isEmpty())) return@mapNotNull null
        StremioAddon(
          id = id,
          label = o.optString("label").trim().ifEmpty { id },
          baseUrl = baseUrl,
          transportUrl = transportUrl,
          builtin = o.optBoolean("builtin", false),
          enabled = o.optBoolean("enabled", true),
          manifestName = o.optString("manifestName"),
          manifestLogo = o.optString("manifestLogo"),
          resources = readStringList(o.optJSONArray("resources"))
            ?: listOf("catalog", "meta", "stream"),
          types = readStringList(o.optJSONArray("types")) ?: listOf("movie", "series"),
        )
      }
    }.getOrDefault(emptyList())
  }

  private fun readStringList(array: JSONArray?): List<String>? {
    array ?: return null
    val items = (0 until array.length()).map { array.optString(it).trim() }.filter { it.isNotEmpty() }
    return items.takeIf { it.isNotEmpty() }
  }

  /** Stored addons win; built-ins missing from older stored lists are appended. */
  fun mergeWithBuiltins(stored: List<StremioAddon>): List<StremioAddon> {
    if (stored.isEmpty()) return StremioAddon.BUILTINS
    val ids = stored.map { it.id }.toSet()
    return stored + StremioAddon.BUILTINS.filter { it.id !in ids }
  }

  /** Accepts `https://host/manifest.json`, `stremio://host/manifest.json`, `host/path`, or a base URL. */
  fun normalizeInput(raw: String): String? {
    var input = raw.trim()
    if (input.isEmpty() || input.any { it.isWhitespace() }) return null
    if (input.startsWith("stremio://", ignoreCase = true)) {
      input = "https://" + input.substring("stremio://".length)
    }
    if (!input.startsWith("http://", ignoreCase = true) && !input.startsWith("https://", ignoreCase = true)) {
      input = "https://$input"
    }
    input = input.trimEnd('/')
    if (!input.endsWith(".json", ignoreCase = true)) input = "$input/manifest.json"
    val host = runCatching { java.net.URI(input).host }.getOrNull()
    return if (host.isNullOrBlank()) null else input
  }

  fun labelFromUrl(transportUrl: String): String {
    val host = runCatching { java.net.URI(transportUrl).host }.getOrNull().orEmpty()
    return host.removePrefix("www.").ifBlank { "Addon" }
  }
}

object SearchHistoryCodec {
  const val MAX = 12

  fun decode(json: String?): List<String> {
    if (json.isNullOrBlank()) return emptyList()
    return runCatching {
      val array = JSONArray(json)
      (0 until array.length()).map { array.optString(it).trim() }.filter { it.isNotEmpty() }
    }.getOrDefault(emptyList())
  }

  fun encode(items: List<String>): String = JSONArray(items).toString()

  fun add(existing: List<String>, query: String, max: Int = MAX): List<String> {
    val q = query.trim()
    if (q.isEmpty()) return existing
    return (listOf(q) + existing.filterNot { it.equals(q, ignoreCase = true) }).take(max)
  }
}

object WatchProgressCodec {
  const val MAX_ENTRIES = 300

  data class Entry(val positionMs: Long, val durationMs: Long, val updatedAt: Long) {
    val fraction: Double
      get() = if (durationMs > 0L) (positionMs.toDouble() / durationMs).coerceIn(0.0, 1.0) else 0.0
    val finished: Boolean
      get() = durationMs > 0L && positionMs >= durationMs * 0.93
    /** 0 when finished or barely started so playback restarts instead of resuming at the credits. */
    fun resumePositionMs(): Long = if (finished || positionMs < 5_000L) 0L else positionMs
  }

  fun decode(json: String?): Map<String, Entry> {
    if (json.isNullOrBlank()) return emptyMap()
    return runCatching {
      val root = JSONObject(json)
      val keys = root.keys()
      val out = mutableMapOf<String, Entry>()
      while (keys.hasNext()) {
        val key = keys.next()
        val o = root.optJSONObject(key) ?: continue
        out[key] = Entry(
          positionMs = o.optLong("p", 0L),
          durationMs = o.optLong("d", 0L),
          updatedAt = o.optLong("t", 0L),
        )
      }
      out
    }.getOrDefault(emptyMap())
  }

  fun encode(entries: Map<String, Entry>): String {
    val root = JSONObject()
    entries.forEach { (key, e) ->
      root.put(key, JSONObject().put("p", e.positionMs).put("d", e.durationMs).put("t", e.updatedAt))
    }
    return root.toString()
  }

  fun put(
    entries: Map<String, Entry>,
    videoId: String,
    positionMs: Long,
    durationMs: Long,
    now: Long = System.currentTimeMillis(),
  ): Map<String, Entry> {
    if (videoId.isBlank()) return entries
    if (durationMs <= 0L && positionMs <= 0L) return entries
    val merged = entries.toMutableMap()
    merged[videoId] = Entry(positionMs.coerceAtLeast(0L), durationMs.coerceAtLeast(0L), now)
    if (merged.size <= MAX_ENTRIES) return merged
    val keep = merged.entries.sortedByDescending { it.value.updatedAt }.take(MAX_ENTRIES)
    return keep.associate { it.key to it.value }
  }
}

/** Typed SharedPreferences wrapper for the Strorrent section (same `strorrent` file the Settings key uses). */
class StrorrentPrefs(context: Context) {
  private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  var realdebridKey: String
    get() = prefs.getString("realdebrid_key", "").orEmpty()
    set(value) = prefs.edit().putString("realdebrid_key", value.trim()).apply()

  /** TorBox API key (manual or from the device login; it does not expire). */
  var torboxKey: String
    get() = prefs.getString("torbox_key", "").orEmpty()
    set(value) = prefs.edit().putString("torbox_key", value.trim()).apply()

  /** Last TorBox login failure reason (diagnostics; empty when none). */
  var torboxLastError: String
    get() = prefs.getString("torbox_last_error", "").orEmpty()
    set(value) = prefs.edit().putString("torbox_last_error", value.take(300)).apply()

  fun saveTorboxPending(login: TorBoxDeviceLogin) {
    prefs.edit()
      .putString("torbox_pending_device", login.deviceCode)
      .putString("torbox_pending_code", login.userCode)
      .putString("torbox_pending_url", login.verificationUrl)
      .putInt("torbox_pending_interval", login.intervalSec)
      .putLong("torbox_pending_expires", login.expiresAtMillis)
      .apply()
  }

  fun torboxPending(): TorBoxDeviceLogin? {
    val device = prefs.getString("torbox_pending_device", "").orEmpty()
    if (device.isBlank()) return null
    val expiresAt = prefs.getLong("torbox_pending_expires", 0L)
    val remainingSec = ((expiresAt - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L).toInt()
    return TorBoxDeviceLogin(
      deviceCode = device,
      userCode = prefs.getString("torbox_pending_code", "").orEmpty(),
      verificationUrl = prefs.getString("torbox_pending_url", "").orEmpty().ifBlank { "https://tor.box/link" },
      intervalSec = prefs.getInt("torbox_pending_interval", 5).coerceAtLeast(2),
      expiresInSec = remainingSec,
      expiresAtMillis = expiresAt,
    )
  }

  fun clearTorboxPending() {
    prefs.edit()
      .remove("torbox_pending_device")
      .remove("torbox_pending_code")
      .remove("torbox_pending_url")
      .remove("torbox_pending_interval")
      .remove("torbox_pending_expires")
      .apply()
  }

  val realdebridRefreshToken: String
    get() = prefs.getString("realdebrid_refresh_token", "").orEmpty()

  val realdebridOauthClientId: String
    get() = prefs.getString("realdebrid_client_id", "").orEmpty()

  val realdebridOauthClientSecret: String
    get() = prefs.getString("realdebrid_client_secret", "").orEmpty()

  val realdebridTokenExpiresAt: Long
    get() = prefs.getLong("realdebrid_expires_at", 0L)

  /** Stores the OAuth device-flow tokens; the access token is used as the Real-Debrid API key. */
  fun saveRealDebridOauth(
    accessToken: String,
    refreshToken: String,
    clientId: String,
    clientSecret: String,
    expiresInSec: Long,
  ) {
    prefs.edit()
      .putString("realdebrid_key", accessToken.trim())
      .putString("realdebrid_refresh_token", refreshToken.trim())
      .putString("realdebrid_client_id", clientId.trim())
      .putString("realdebrid_client_secret", clientSecret.trim())
      .putLong("realdebrid_expires_at", System.currentTimeMillis() + expiresInSec.coerceAtLeast(0L) * 1000L)
      .apply()
  }

  fun clearRealDebridOauth() {
    prefs.edit()
      .remove("realdebrid_refresh_token")
      .remove("realdebrid_client_id")
      .remove("realdebrid_client_secret")
      .remove("realdebrid_expires_at")
      .apply()
  }

  var opensubtitlesApiKey: String
    get() = prefs.getString("opensubtitles_api_key", "").orEmpty()
    set(value) = prefs.edit().putString("opensubtitles_api_key", value.trim()).apply()

  var lowRamMode: String
    get() = prefs.getString("low_ram_mode", "auto").orEmpty().ifBlank { "auto" }
    set(value) = prefs.edit().putString("low_ram_mode", value).apply()

  var btMaxConnections: Int
    get() = prefs.getInt("bt_max_connections", 0)
    set(value) = prefs.edit().putInt("bt_max_connections", value.coerceAtLeast(0)).apply()

  var btDownloadLimitKbps: Int
    get() = prefs.getInt("bt_download_limit_kbps", 0)
    set(value) = prefs.edit().putInt("bt_download_limit_kbps", value.coerceAtLeast(0)).apply()

  var btPrefixMb: Int
    get() = prefs.getInt("bt_prefix_mb", 0)
    set(value) = prefs.edit().putInt("bt_prefix_mb", value.coerceAtLeast(0)).apply()

  var btSeekPriority: Boolean
    get() = prefs.getBoolean("bt_seek_priority", true)
    set(value) = prefs.edit().putBoolean("bt_seek_priority", value).apply()

  var enginePreference: String
    get() = prefs.getString("engine_preference", "auto").orEmpty().ifBlank { "auto" }
    set(value) = prefs.edit().putString("engine_preference", value).apply()

  var subtitleLanguage: String
    get() = prefs.getString("subtitle_language", "es").orEmpty().ifBlank { "es" }
    set(value) = prefs.edit().putString("subtitle_language", value).apply()

  var seekStepSec: Int
    get() = prefs.getInt("seek_step_sec", 30).coerceIn(5, 120)
    set(value) = prefs.edit().putInt("seek_step_sec", value.coerceIn(5, 120)).apply()

  var nextVideoNotificationSec: Int
    get() = prefs.getInt("next_video_notification_sec", 20).coerceIn(5, 120)
    set(value) = prefs.edit().putInt("next_video_notification_sec", value.coerceIn(5, 120)).apply()

  var showEndsAt: Boolean
    get() = prefs.getBoolean("show_ends_at", true)
    set(value) = prefs.edit().putBoolean("show_ends_at", value).apply()

  var filterQuality: String
    get() = prefs.getString("filter_quality", "").orEmpty()
    set(value) = prefs.edit().putString("filter_quality", value).apply()

  var filterLanguage: String
    get() = prefs.getString("filter_language", "").orEmpty()
    set(value) = prefs.edit().putString("filter_language", value).apply()

  var filterDirectOnly: Boolean
    get() = prefs.getBoolean("filter_direct_only", false)
    set(value) = prefs.edit().putBoolean("filter_direct_only", value).apply()

  fun streamFilter(): StreamFilter = StreamFilter(filterQuality, filterLanguage, filterDirectOnly)

  fun isLowRam(deviceDefault: Boolean): Boolean = when (lowRamMode) {
    "low" -> true
    "normal" -> false
    else -> deviceDefault
  }

  fun addons(): List<StremioAddon> =
    AddonCodec.mergeWithBuiltins(AddonCodec.decode(prefs.getString("addons_json", null)))

  fun saveAddons(addons: List<StremioAddon>) {
    prefs.edit().putString("addons_json", AddonCodec.encode(addons)).apply()
  }

  fun searchHistory(): List<String> = SearchHistoryCodec.decode(prefs.getString("search_history", null))

  fun addSearchQuery(query: String) {
    val next = SearchHistoryCodec.add(searchHistory(), query)
    prefs.edit().putString("search_history", SearchHistoryCodec.encode(next)).apply()
  }

  fun clearSearchHistory() = prefs.edit().remove("search_history").apply()

  fun watchProgress(videoId: String): WatchProgressCodec.Entry? =
    watchProgressMap()[videoId]

  fun watchProgressMap(): Map<String, WatchProgressCodec.Entry> =
    WatchProgressCodec.decode(prefs.getString("watch_progress_json", null))

  fun saveWatchProgress(videoId: String, positionMs: Long, durationMs: Long) {
    val current = WatchProgressCodec.decode(prefs.getString("watch_progress_json", null))
    val next = WatchProgressCodec.put(current, videoId, positionMs, durationMs)
    prefs.edit().putString("watch_progress_json", WatchProgressCodec.encode(next)).apply()
  }

  fun subtitleOffsetMs(videoId: String): Long {
    if (videoId.isBlank()) return 0L
    val json = prefs.getString("subtitle_offsets_json", null) ?: return 0L
    return runCatching { JSONObject(json).optLong(videoId, 0L) }.getOrDefault(0L)
  }

  fun setSubtitleOffsetMs(videoId: String, offsetMs: Long) {
    if (videoId.isBlank()) return
    val raw = prefs.getString("subtitle_offsets_json", null)
    val obj = runCatching { if (raw.isNullOrBlank()) JSONObject() else JSONObject(raw) }.getOrDefault(JSONObject())
    obj.put(videoId, offsetMs)
    prefs.edit().putString("subtitle_offsets_json", obj.toString()).apply()
  }

  companion object {
    const val PREFS_NAME = "strorrent"
  }
}
