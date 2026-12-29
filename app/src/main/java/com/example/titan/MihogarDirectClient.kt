package com.example.titan

import android.content.Context
import android.os.Build
import android.provider.Settings
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Base64
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

data class LiveChannel(
  val code: String,
  val name: String,
  val logo: String,
  val license: String,
  val group: String = "",
)

data class LiveColumn(val id: Int, val name: String)

data class VodEpisode(val id: String, val number: Int, val name: String, val quality: String)

data class PortalAsset(
  val id: String,
  val name: String,
  val alias: String,
  val type: String,
  val category: String,
  val year: String,
  val director: String,
  val cast: String,
  val plot: String,
  val icon: String,
  val backdrop: String,
  val added: String,
)

/** Talks to the Mi Hogar portal directly: device activation plus VOD licensing. */
object MihogarDirectClient {
  private const val TAG = "MihogarDirect"
  private const val HOST = "brkhzs.udigkkrc.com"
  private const val BASE = "https://$HOST/api/portalCore"
  private const val SECRET = "213f24ac-14b7-4c03-a209-383ead1b014f"

  // Bytes produced by the app's custom Base64 decoder for SECRET; the standard decoder differs.
  private val KEY = intArrayOf(
    0xdb, 0x5d, 0xdf, 0xdb, 0x86, 0x9c, 0xff, 0x5e,
    0x1b, 0xef, 0xfe, 0x1c, 0xd3, 0x7f, 0xda, 0xdb,
    0x4f, 0x7f, 0xdf, 0xcd, 0xde, 0x69, 0xdd, 0x5b,
  ).map { it.toByte() }.toByteArray()

  // Falls back to the originally captured tablet if on-device registration fails.
  private val DEVICE = mapOf(
    "loginType" to "2", "appLanguage" to "en", "apkVersion" to "49920",
    "sysVersion" to "2026-10-10 11:51:47_36_16_", "appId" to "com.android.msandroid",
    "hardwareInfo" to "exynos9611", "model" to "SM-P610", "product" to "lineage_gta4xlwifi",
    "cpu" to "arm64-v8a", "B29" to "",
    "reserve1" to "583442714b345572434a4d5769637461545a735936413d3d",
    "deviceToken" to "evwDmQfBQ5e3xVAiAZc9rp:APA91bElDOYEFekAe7HfozieSGOy2Jfv19VvfrPdtZmJKKZoK0IUKAUSfQF9635whRahjVyEWnEzZ1gbCO1wi3pQhXK2iH8OES6GTWAS7zpUUJBRupJvVcw",
    "sn" to "069f6ac0fd8ad79e8d34ad5024f75b5e",
    "drmId" to "clnlGY4qupkrhX7BcCtxKV1OAYIkBIXk98xY8eYqbw8=",
    "sdkVer" to 36, "portalCode" to "masnew",
  )

  @Volatile private var cachedToken: Pair<String, String>? = null
  private var device: MutableMap<String, Any> = HashMap(DEVICE)
  private var appContext: Context? = null

  /** Idempotent init so startup syncs and background refreshes can call it safely. */
  @Synchronized
  fun ensureInit(context: Context) {
    if (appContext == null) init(context)
  }

  /** Registers this device with the portal once and caches the resulting sn locally. */
  fun init(context: Context) {
    appContext = context.applicationContext
    val prefs = appContext!!.getSharedPreferences("mihogar_device", Context.MODE_PRIVATE)
    val sn = prefs.getString("sn", null) ?: registerDevice(prefs)
    device["sn"] = sn
    device["dev_id"] = sn
    device["snToken"] = prefs.getString("snToken", "").orEmpty()
    device["deviceToken"] = ""
    device["drmId"] = ""
    device["androidId"] = Settings.System.getString(appContext!!.contentResolver, Settings.System.ANDROID_ID).orEmpty()
    device["model"] = Build.MODEL
    device["product"] = Build.PRODUCT
    device["brand"] = Build.BRAND
    device["manufacturer"] = Build.MANUFACTURER
    device["hardware"] = Build.HARDWARE
    device["hardwareInfo"] = Build.HARDWARE
    device["cpu"] = Build.SUPPORTED_ABIS.firstOrNull().orEmpty()
    device["cpuAbi"] = device["cpu"]!!
    device["fingerprint"] = Build.FINGERPRINT
    device["device"] = Build.DEVICE
    device["board"] = Build.BOARD
    device["host"] = Build.HOST
    device["display"] = Build.DISPLAY
    Log.i(TAG, "device ready sn=$sn")
  }

  fun snValue(): String = device["sn"]?.toString().orEmpty()

  fun userIdValue(): String? = cachedToken?.first

  private fun registerDevice(prefs: android.content.SharedPreferences): String = try {
    val body = HashMap(device).apply {
      put("androidId", Settings.System.getString(appContext!!.contentResolver, Settings.System.ANDROID_ID).orEmpty())
      put("wifiMac", "02:00:00:00:00:00")
      put("etheMac", "")
      put("serialNumber", UUID.randomUUID().toString().replace("-", ""))
      put("diskInfo", ""); put("ramSize", ""); put("romSize", "")
      put("gatewayMac", "02:00:00:00:00:00"); put("cpuId", "")
      put("display", Build.DISPLAY); put("brand", Build.BRAND); put("verId", "")
      put("cpuAbi", Build.SUPPORTED_ABIS.firstOrNull().orEmpty())
      put("hardware", Build.HARDWARE); put("manufacturer", Build.MANUFACTURER)
      put("fingerprint", Build.FINGERPRINT); put("host", Build.HOST)
      put("device", Build.DEVICE); put("board", Build.BOARD); put("tags", "")
    }
    body.remove("sn")
    body.remove("dev_id")
    body.remove("snToken")
    val result = post("/v3/snToken", body)
    val token = result.optString("snToken")
    val sn = java.security.MessageDigest.getInstance("MD5")
      .digest((token + "ntFT65w6itH!lHCPw7D=@qnsFC5adD28").toByteArray(Charsets.UTF_8))
      .joinToString("") { "%02x".format(it) }
    prefs.edit().putString("sn", sn).putString("snToken", token).apply()
    sn
  } catch (t: Throwable) {
    Log.e(TAG, "device registration failed", t)
    DEVICE["sn"]?.toString().orEmpty()
  }

  private fun cipher(mode: Int): Cipher =
    Cipher.getInstance("DESede/ECB/PKCS5Padding").apply { init(mode, SecretKeySpec(KEY, "DESede")) }

  private fun encrypt(json: String): String {
    val padded = cipher(Cipher.ENCRYPT_MODE).doFinal(json.toByteArray(Charsets.UTF_8))
    val b64 = Base64.getEncoder().encodeToString(padded)
    val hex = StringBuilder(b64.length * 2)
    for (ch in b64) hex.append(ch.code.toString(16))
    return hex.toString()
  }

  private fun decrypt(data: String): String {
    val b64 = String(data.chunked(2).map { it.toInt(16).toChar() }.toCharArray())
    val plain = cipher(Cipher.DECRYPT_MODE).doFinal(Base64.getDecoder().decode(b64))
    return String(plain, Charsets.UTF_8).trimEnd('\u0000')
  }

  /** The portal sometimes appends a second object; keep the first balanced one. */
  private fun firstObject(text: String): JSONObject {
    var depth = 0
    var inString = false
    var escaped = false
    for (i in text.indices) {
      val c = text[i]
      if (inString) {
        if (escaped) escaped = false
        else if (c == '\\') escaped = true
        else if (c == '"') inString = false
        continue
      }
      when (c) {
        '"' -> inString = true
        '{' -> depth++
        '}' -> if (--depth == 0) return JSONObject(text.substring(0, i + 1))
      }
    }
    return JSONObject(text)
  }

  private fun post(path: String, values: Map<String, Any>): JSONObject {
    var lastError: Throwable? = null
    repeat(2) { attempt ->
      try {
        return postOnce(path, values)
      } catch (t: Throwable) {
        lastError = t
        if (attempt == 1) Log.e(TAG, "POST $path failed", t)
      }
    }
    return JSONObject().put("error", lastError?.message ?: lastError.toString())
  }

  private fun postOnce(path: String, values: Map<String, Any>): JSONObject = try {
    val json = JSONObject().apply { values.forEach { (k, v) -> put(k, v) } }.toString()
    Log.d(TAG, "REQ $path $json")
    val conn = URL(BASE + path).openConnection() as HttpURLConnection
    conn.requestMethod = "POST"
    conn.doOutput = true
    conn.connectTimeout = 10000
    conn.readTimeout = 25000
    val trace = UUID.randomUUID().toString()
    val meta = java.security.MessageDigest.getInstance("MD5")
      .digest((trace + SECRET).toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    listOf(
      "Content-Type" to "application/json;charset=utf-8",
      "User-Agent" to "okhttp/3.12.12",
      "apk" to "com.android.msandroid",
      "apkVer" to "49920",
      "spkgVer" to "2026-10-10 11:51:47_36_16_",
      "X-Request-Trace" to trace,
      "X-Client-Meta" to meta,
    ).forEach { (k, v) -> conn.setRequestProperty(k, v) }
    val body = encrypt(json).toByteArray(Charsets.UTF_8)
    conn.setFixedLengthStreamingMode(body.size)
    conn.outputStream.use { it.write(body) }
    val response = conn.inputStream.bufferedReader().use { it.readText() }
    conn.disconnect()
    val envelope = JSONObject(response)
    val data = envelope.optString("data")
    if (data.isBlank()) envelope else firstObject(decrypt(data))
  } catch (t: Throwable) {
    throw t
  }

  private fun activate(): JSONObject {
    val active = HashMap<String, Any>(device).apply {
      put("authCode", ""); put("authVersion", ""); put("channel", "default")
      put("macAddr", "02:00:00:00:00:00"); put("matadata", "")
      put("openNum", 1); put("signdata", ""); put("snToken", device["snToken"]?.toString().orEmpty())
    }
    return post("/v8/active", active)
  }

  private fun isExpiredToken(result: JSONObject): Boolean {
    val text = result.toString()
    return result.optString("returnCode") == "aaa100080" ||
      (text.contains("snToken", true) && (text.contains("失效", true) || text.contains("expired", true)))
  }

  private fun refreshDeviceToken() {
    val prefs = appContext?.getSharedPreferences("mihogar_device", Context.MODE_PRIVATE) ?: return
    cachedToken = null
    val sn = registerDevice(prefs)
    device["sn"] = sn
    device["dev_id"] = sn
    device["snToken"] = prefs.getString("snToken", "").orEmpty()
    Log.i(TAG, "device re-registered sn=$sn")
  }

  @Synchronized fun session(): Pair<String, String>? {
    cachedToken?.let { return it }
    var result = activate()
    // The portal rotates snToken; re-register once and retry instead of leaving XuGar dead.
    if (isExpiredToken(result)) {
      refreshDeviceToken()
      result = activate()
    }
    val user = result.optString("userId")
    val token = result.optString("userToken")
    if (user.isBlank() || token.isBlank()) {
      Log.e(TAG, "activation failed: $result")
      return null
    }
    cachedToken = user to token
    return cachedToken
  }

  private fun columnContents(user: String, token: String, columnId: Int?): JSONArray? {
    val request = HashMap<String, Any>(device).apply {
      put("userId", user); put("userToken", token)
      if (columnId != null) put("columnId", columnId)
      put("specialFlag", if (columnId == null) "" else "0")
      put("pageNum", 1); put("pageSize", 100); put("numDisplay", 0); put("isAv1", "")
    }
    return post("/v3/getColumnContents", request).optJSONArray("childColumnList")
  }

  /** Mirrors the portal's all_Column_key: live root and its child columns are dynamic. */
  private fun liveColumns(user: String, token: String): List<LiveColumn> {
    val fallback = listOf(LiveColumn(76182, "ChannelList"))
    val root = columnContents(user, token, null) ?: return fallback
    val liveRoot = (0 until root.length()).mapNotNull { root.optJSONObject(it) }
      .firstOrNull { it.optString("code").equals("masnew_live", true) }
      ?.optInt("id", 76175) ?: 76175
    val children = columnContents(user, token, liveRoot) ?: return fallback
    return (0 until children.length()).mapNotNull { i ->
      val c = children.optJSONObject(i) ?: return@mapNotNull null
      val id = c.optInt("id", -1)
      if (id <= 0) return@mapNotNull null
      val name = c.optString("name").ifBlank { c.optString("alias") }.ifBlank { "ChannelList" }
      LiveColumn(id, name)
    }.ifEmpty { fallback }
  }

  private fun cachedLiveChannels(): List<LiveChannel> = runCatching {
    val text = appContext?.openFileInput("mihogar_live_cache.json")?.bufferedReader()?.use { it.readText() }.orEmpty()
    val arr = JSONArray(text)
    (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let { c ->
      LiveChannel(
        c.optString("code"),
        c.optString("name"),
        c.optString("logo"),
        c.optString("license"),
        c.optString("group").ifBlank { "ChannelList" },
      )
    } }
  }.getOrElse { emptyList() }

  private fun saveLiveCache(channels: List<LiveChannel>) {
    runCatching {
      val arr = JSONArray()
      channels.forEach {
        arr.put(
          JSONObject()
            .put("code", it.code).put("name", it.name).put("logo", it.logo)
            .put("license", it.license).put("group", it.group),
        )
      }
      appContext?.openFileOutput("mihogar_live_cache.json", Context.MODE_PRIVATE)?.use {
        it.write(arr.toString().toByteArray(Charsets.UTF_8))
      }
    }
  }

  /**
   * Provider live channels from every dynamic live column. Deduplicated inside each column only:
   * a channel listed in several columns (e.g. ChannelList and Deportes) belongs to each category.
   */
  fun liveChannels(): List<LiveChannel> {
    val (user, token) = session() ?: return cachedLiveChannels()
    val columns = runCatching { liveColumns(user, token) }.getOrDefault(listOf(LiveColumn(76182, "ChannelList")))
    val out = mutableListOf<LiveChannel>()
    val pool = Executors.newFixedThreadPool(4)
    try {
      val futures = columns.map { column ->
        pool.submit<List<LiveChannel>> {
          val pageOut = mutableListOf<LiveChannel>()
          val localSeen = HashSet<String>()
          for (page in 1..10) {
            val request = HashMap<String, Any>(device).apply {
              put("userId", user); put("userToken", token)
              put("columnId", column.id); put("dataVersion", "")
              put("expireTimeStr", ""); put("pageSize", 3000); put("pageNum", page)
            }
            val list = post("/v6/getLiveData", request).optJSONArray("channelList") ?: break
            var added = 0
            for (i in 0 until list.length()) {
              val c = list.getJSONObject(i)
              val code = c.optString("channelCode")
              val name = c.optString("alias").ifBlank { c.optString("name") }
              val license = c.optJSONArray("liveAddressList")?.optJSONObject(0)?.optString("license").orEmpty()
              if (code.isBlank() || name.isBlank() || license.isBlank() || !localSeen.add(code)) continue
              pageOut += LiveChannel(code, name, c.optString("posterUrl"), license, column.name)
              added++
            }
            if (added == 0) break
          }
          pageOut
        }
      }
      futures.forEach { future ->
        runCatching { future.get(30, TimeUnit.SECONDS) }.getOrNull()?.let { pageOut ->
          out += pageOut
        }
      }
    } finally {
      pool.shutdownNow()
    }
    if (out.isEmpty()) return cachedLiveChannels()
    saveLiveCache(out)
    return out
  }

  /** Fresh CDN entries for the native SDK, derived from the same session as the license. */
  fun entries(assetEntries: String): String? {
    val (user, token) = session() ?: return null
    val request = HashMap<String, Any>(device).apply {
      put("appParams", ""); put("appVer", "49920"); put("encMediaSupported", 1)
      put("hasPay", "0"); put("lang", "es")
      put("liveCodeList", org.json.JSONArray().put("masnew_live"))
      put("pipFlag", "0"); put("type", "merge")
      put("userId", user); put("userIdentity", "1"); put("userToken", token)
    }
    val result = post("/v14/getSlbInfo", request)
    val cdns = result.optJSONArray("cdn_list") ?: return null
    val fresh = HashMap<String, String>()
    for (i in 0 until cdns.length()) {
      val cdn = cdns.getJSONObject(i)
      val urls = cdn.optJSONArray("url_list") ?: continue
      if (urls.length() == 0) continue
      fresh[cdn.optString("cdn_id_mark")] = urls.getJSONObject(0).optString("url")
    }
    // Keep the SDK's known-good entry shape; only swap in auths issued for this session.
    val entries = org.json.JSONArray(assetEntries)
    for (i in 0 until entries.length()) {
      val entry = entries.getJSONObject(i)
      val auth = fresh[entry.optString("name")]
      if (!auth.isNullOrBlank()) entry.put("auths", org.json.JSONArray().put(auth))
    }
    return entries.toString()
  }

  /** Fresh VOD entries from a portal column code, using the same feed Mi Hogar TV uses. */
  fun nextColumnAssets(columnCode: String, page: Int = 1, size: Int = 1000): List<PortalAsset> {
    val (user, token) = session() ?: return emptyList()
    val request = HashMap<String, Any>(device).apply {
      put("userId", user); put("userToken", token)
      put("portalCode", device["portalCode"]?.toString().orEmpty().ifBlank { "masnew" })
      put("columnCode", columnCode); put("version", "")
      put("pageNum", page); put("pageSize", size)
    }
    val result = post("/getNextColumns", request)
    val root = result.optJSONObject("data") ?: result
    val recommends = root.optJSONArray("recommendList") ?: run {
      Log.w(TAG, "nextColumns $columnCode no recommendList: ${result.toString().take(200)}")
      return emptyList()
    }
    val out = mutableListOf<PortalAsset>()
    for (i in 0 until recommends.length()) {
      val assets = recommends.optJSONObject(i)?.optJSONArray("assetList") ?: continue
      for (j in 0 until assets.length()) {
        val a = assets.getJSONObject(j)
        val id = a.optString("contentId")
        val name = a.optString("name").ifBlank { a.optString("alias") }
        if (id.isBlank() || name.isBlank()) continue
        val posters = a.optJSONArray("posterList")
        var icon = ""
        var backdrop = ""
        if (posters != null) for (p in 0 until posters.length()) {
          val poster = posters.optJSONObject(p) ?: continue
          val url = poster.optString("fileUrl")
          when (poster.optString("fileType")) {
            "icon" -> if (icon.isBlank()) icon = url
            "poster", "stage" -> if (backdrop.isBlank()) backdrop = url
          }
        }
        out += PortalAsset(
          id = id,
          name = name,
          alias = a.optString("alias"),
          type = a.optString("programType"),
          category = a.optString("tags").split(",").firstOrNull().orEmpty().ifBlank { "Otros" },
          year = a.optString("updateTime").take(4),
          director = a.optString("director"),
          cast = a.optString("actorDisplay"),
          plot = a.optString("description"),
          icon = icon,
          backdrop = backdrop,
          added = a.optString("updateTime").ifBlank { a.optString("shelveTime") },
        )
      }
    }
    Log.i(TAG, "nextColumns $columnCode assets=${out.size}")
    return out
  }

  /** Episodes of a season; mirrors GetItemDataBean so the portal accepts the request. */
  fun episodes(seriesContentId: String): List<VodEpisode> {
    val (user, token) = session() ?: return emptyList()
    for (type in listOf("0", "1", "")) {
      val request = HashMap<String, Any>(device).apply {
        put("contentId", seriesContentId); put("type", type)
        put("sortType", ""); put("language", "es"); put("macAddr", "02:00:00:00:00:00")
        put("portalCode", device["portalCode"]?.toString().orEmpty().ifBlank { "masnew" })
        put("userId", user); put("userToken", token)
      }
      val result = post("/v4/getItemData", request)
      val list = result.optJSONObject("assetData")?.optJSONArray("simpleProgramList") ?: continue
      return (0 until list.length()).map { i ->
        val e = list.getJSONObject(i)
        VodEpisode(
          id = e.optString("contentId"),
          number = e.optInt("seriesNumber"),
          name = e.optString("name"),
          quality = e.optString("quality"),
        )
      }
    }
    return emptyList()
  }

  /** Returns the license/media pair for a VOD content id, without any helper app. */
  fun license(contentId: String, seriesContentId: String = ""): Pair<String, String>? {
    val (user, token) = session() ?: return null
    val request = HashMap<String, Any>(device).apply {
      put("authType", ""); put("columnId", 76177); put("contentId", contentId)
      put("episodeNumberList", org.json.JSONArray()); put("seriesContentId", seriesContentId)
      put("startTime", 0); put("type", "1"); put("userId", user); put("userToken", token)
    }
    val result = post("/v10/startPlayVOD", request)
    if (result.has("error")) return null
    return try {
      val movie = result.getJSONArray("episodeList").getJSONObject(0)
        .getJSONArray("totalMovieList").getJSONObject(0).getJSONArray("movieList").getJSONObject(0)
      movie.getJSONArray("licenseList").getJSONObject(0).getString("license") to movie.getString("contentId")
    } catch (t: Throwable) {
      Log.e(TAG, "license parse failed: ${result.toString().take(400)}", t)
      null
    }
  }
}
