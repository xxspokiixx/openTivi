package com.example.strorrent

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class StreamHealth(
  val ok: Boolean,
  val status: Int,
  val latencyMs: Long,
  val contentLength: Long? = null,
  val contentType: String = "",
)

/** Persistence for "last known working" stream keys. */
interface HealthRecordStore {
  fun isKnownGood(key: String): Boolean
  fun isKnownBad(key: String): Boolean
  fun markGood(key: String)
  fun markBad(key: String)
}

object NoopHealthStore : HealthRecordStore {
  override fun isKnownGood(key: String): Boolean = false
  override fun isKnownBad(key: String): Boolean = false
  override fun markGood(key: String) = Unit
  override fun markBad(key: String) = Unit
}

object StreamHealthKeys {
  fun sha1(text: String): String {
    val bytes = MessageDigest.getInstance("SHA-1").digest(text.toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }
  }

  /** Stable key for ranking/health memory: infoHash when present, else a short URL hash. */
  fun key(stream: StremioStream): String {
    val hash = stream.infoHash?.trim().orEmpty()
    if (hash.isNotEmpty()) return hash.lowercase()
    val url = stream.url?.trim().orEmpty()
    return if (url.isEmpty()) "" else "u_${sha1(url).take(20)}"
  }
}

class PrefsHealthRecordStore(context: Context) : HealthRecordStore {
  private val prefs = context.applicationContext
    .getSharedPreferences("strorrent_health", Context.MODE_PRIVATE)
  private val ttlMs = 14L * 24 * 3600 * 1000

  private fun fresh(key: String, prefix: String): Boolean {
    if (key.isBlank()) return false
    val ts = prefs.getLong(prefix + key, 0L)
    return ts > 0L && System.currentTimeMillis() - ts < ttlMs
  }

  override fun isKnownGood(key: String): Boolean = fresh(key, "good_")
  override fun isKnownBad(key: String): Boolean = fresh(key, "bad_")
  override fun markGood(key: String) {
    if (key.isBlank()) return
    prefs.edit().putLong("good_$key", System.currentTimeMillis()).remove("bad_$key").apply()
  }

  override fun markBad(key: String) {
    if (key.isBlank()) return
    prefs.edit().putLong("bad_$key", System.currentTimeMillis()).remove("good_$key").apply()
  }
}

object StreamHealthChecker {
  private val CONTENT_RANGE = Regex("bytes\\s+0-0/(\\d+)", RegexOption.IGNORE_CASE)

  fun isAliveStatus(status: Int): Boolean = status in 200..399

  /** 401/403/404 are definitive: the link is dead for this session and the UI hides it. */
  fun isDefinitivelyDead(status: Int): Boolean = status == 401 || status == 403 || status == 404

  fun totalFromContentRange(header: String?): Long? {
    if (header.isNullOrBlank()) return null
    return CONTENT_RANGE.find(header)?.groupValues?.getOrNull(1)?.toLongOrNull()
  }

  private data class Probe(val status: Int, val length: Long?, val contentType: String, val latencyMs: Long)

  private fun probe(client: OkHttpClient, url: String, range: String?): Probe? = runCatching {
    val startNs = System.nanoTime()
    val builder = Request.Builder().url(url).header("User-Agent", "openTivi/1.0")
    if (range == null) builder.head() else builder.header("Range", range).get()
    client.newCall(builder.build()).execute().use { response ->
      val length = totalFromContentRange(response.header("Content-Range"))
        ?: response.header("Content-Length")?.toLongOrNull()
      Probe(
        status = response.code,
        length = length,
        contentType = response.header("Content-Type").orEmpty(),
        latencyMs = (System.nanoTime() - startNs) / 1_000_000L,
      )
    }
  }.getOrNull()

  /** HEAD first; servers that reject HEAD (403/405/501) are retried with a 1-byte Range GET. */
  suspend fun check(baseClient: OkHttpClient, url: String, timeoutMs: Long = 4_000L): StreamHealth? =
    withContext(Dispatchers.IO) {
      val client = baseClient.newBuilder()
        .callTimeout(timeoutMs, TimeUnit.MILLISECONDS)
        .connectTimeout(timeoutMs, TimeUnit.MILLISECONDS)
        .readTimeout(timeoutMs, TimeUnit.MILLISECONDS)
        .build()
      val head = probe(client, url, range = null)
      val chosen = when {
        head == null -> probe(client, url, range = "bytes=0-0")
        head.status == 403 || head.status == 405 || head.status == 501 ->
          probe(client, url, range = "bytes=0-0") ?: head
        else -> head
      } ?: return@withContext null
      StreamHealth(
        ok = isAliveStatus(chosen.status),
        status = chosen.status,
        latencyMs = chosen.latencyMs,
        contentLength = chosen.length,
        contentType = chosen.contentType,
      )
    }

  /**
   * Concurrent health check for direct URLs. Drops 401/403/404 (and persisted bad keys) and
   * attaches latency/size for the rest. Inconclusive network errors keep the stream.
   */
  suspend fun checkAll(
    streams: List<StremioStream>,
    client: OkHttpClient,
    timeoutMs: Long = 4_000L,
    concurrency: Int = 4,
    store: HealthRecordStore? = null,
  ): List<StremioStream> = coroutineScope {
    val semaphore = Semaphore(concurrency)
    streams.map { stream ->
      async(Dispatchers.IO) {
        val url = stream.url
        if (url.isNullOrBlank()) return@async stream
        val key = StreamHealthKeys.key(stream)
        if (store?.isKnownBad(key) == true) return@async null
        val health = semaphore.withPermit { check(client, url, timeoutMs) } ?: return@async stream
        when {
          isDefinitivelyDead(health.status) -> {
            store?.markBad(key)
            null
          }
          health.ok -> {
            store?.markGood(key)
            stream.copy(health = health)
          }
          else -> stream.copy(health = health)
        }
      }
    }.awaitAll().filterNotNull()
  }
}
