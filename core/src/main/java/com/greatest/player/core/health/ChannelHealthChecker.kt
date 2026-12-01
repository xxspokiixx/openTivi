package com.greatest.player.core.health

import com.greatest.player.core.data.db.ChannelEntity
import com.greatest.player.core.data.db.ChannelHealthEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Probes channels with batched HEAD requests (S1 v0.2). Some IPTV panels reject HEAD,
 * so 405/501 falls back to GET. One result per channel, never throws.
 */
@Singleton
class ChannelHealthChecker(
    private val client: OkHttpClient,
    private val connectTimeoutMs: Long,
    private val readTimeoutMs: Long,
    private val callTimeoutMs: Long,
) {
    // Shorter timeouts than the shared client: a probe should fail fast.
    @Inject
    constructor(client: OkHttpClient) : this(client, 5_000, 5_000, 8_000)

    private val probeClient by lazy {
        client.newBuilder()
            .connectTimeout(connectTimeoutMs, TimeUnit.MILLISECONDS)
            .readTimeout(readTimeoutMs, TimeUnit.MILLISECONDS)
            .callTimeout(callTimeoutMs, TimeUnit.MILLISECONDS)
            .build()
    }

    suspend fun probe(channels: List<ChannelEntity>): List<ChannelHealthEntity> =
        coroutineScope {
            val semaphore = Semaphore(8)
            channels.map { channel ->
                async { semaphore.withPermit { probeOne(channel) } }
            }.awaitAll()
        }

    private suspend fun probeOne(channel: ChannelEntity): ChannelHealthEntity {
        val checkedAt = System.currentTimeMillis()
        return withContext(Dispatchers.IO) {
            runCatching {
                val (code, latency) = execute("HEAD", channel.url)
                when (statusFor(code)) {
                    STATUS_OK -> ok(channel.id, latency, checkedAt)
                    STATUS_RETRY_GET -> {
                        val (getCode, getLatency) = execute("GET", channel.url)
                        if (statusFor(getCode) == STATUS_OK) {
                            ok(channel.id, getLatency, checkedAt)
                        } else {
                            dead(channel.id, getLatency, checkedAt)
                        }
                    }
                    else -> dead(channel.id, latency, checkedAt)
                }
            }.getOrElse { e -> failed(channel.id, e, checkedAt) }
        }
    }

    /** Executes one probe request; returns HTTP code and elapsed milliseconds. */
    private fun execute(method: String, url: String): Pair<Int, Int> {
        val request = Request.Builder().url(url).method(method, null).build()
        val start = System.nanoTime()
        probeClient.newCall(request).execute().use { response ->
            val latencyMs = ((System.nanoTime() - start) / 1_000_000L).toInt()
            return response.code to latencyMs
        }
    }

    private fun failed(channelId: Long, e: Throwable, checkedAt: Long) =
        ChannelHealthEntity(
            channelId = channelId,
            status = if (e is SocketTimeoutException) STATUS_TIMEOUT else STATUS_ERROR,
            latencyMs = null,
            checkedAt = checkedAt,
        )

    private fun ok(id: Long, latency: Int, at: Long) =
        ChannelHealthEntity(id, STATUS_OK, latency, at)

    private fun dead(id: Long, latency: Int, at: Long) =
        ChannelHealthEntity(id, STATUS_DEAD, latency, at)

    companion object {
        const val STATUS_OK = "ok"
        const val STATUS_DEAD = "dead"
        const val STATUS_TIMEOUT = "timeout"
        const val STATUS_ERROR = "error"
        internal const val STATUS_RETRY_GET = "retry_get"

        internal fun statusFor(code: Int): String = when (code) {
            in 200..399 -> STATUS_OK
            405, 501 -> STATUS_RETRY_GET
            else -> STATUS_DEAD
        }
    }
}
