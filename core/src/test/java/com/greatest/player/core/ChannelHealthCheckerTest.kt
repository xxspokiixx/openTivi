package com.greatest.player.core

import com.greatest.player.core.data.db.ChannelEntity
import com.greatest.player.core.health.ChannelHealthChecker
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit

class ChannelHealthCheckerTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun channel(id: Long, path: String) = ChannelEntity(
        id = id,
        playlistId = 1L,
        name = "ch$id",
        url = server.url(path).toString(),
    )

    @Test
    fun `ok records latency and dead for http errors`() = runBlocking {
        // Dispatch by path: concurrent probes reach the server in any order.
        server.dispatcher = object : okhttp3.mockwebserver.Dispatcher() {
            override fun dispatch(request: okhttp3.mockwebserver.RecordedRequest): MockResponse =
                if (request.path == "/ok") {
                    MockResponse().setHeadersDelay(100, TimeUnit.MILLISECONDS)
                } else {
                    MockResponse().setResponseCode(500)
                }
        }

        val results = ChannelHealthChecker(OkHttpClient())
            .probe(listOf(channel(1, "/ok"), channel(2, "/dead")))
            .associateBy { it.channelId }

        assertEquals(ChannelHealthChecker.STATUS_OK, results[1L]!!.status)
        assertTrue(results[1L]!!.latencyMs!! >= 100)
        assertEquals(ChannelHealthChecker.STATUS_DEAD, results[2L]!!.status)
        assertEquals("HEAD", server.takeRequest().method)
    }

    @Test
    fun `falls back to GET when HEAD is not allowed`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(405))
        server.enqueue(MockResponse())

        val results = ChannelHealthChecker(OkHttpClient())
            .probe(listOf(channel(1, "/stream")))

        assertEquals(ChannelHealthChecker.STATUS_OK, results.single().status)
        assertEquals("HEAD", server.takeRequest().method)
        assertEquals("GET", server.takeRequest().method)
    }

    @Test
    fun `timeout maps to timeout status`() = runBlocking {
        server.enqueue(MockResponse().setHeadersDelay(2, TimeUnit.SECONDS))

        val client = OkHttpClient.Builder().build()
        val results = ChannelHealthChecker(client, 5_000, 200, 2_500)
            .probe(listOf(channel(1, "/slow")))

        assertEquals(ChannelHealthChecker.STATUS_TIMEOUT, results.single().status)
    }

    @Test
    fun `status mapping`() {
        assertEquals(ChannelHealthChecker.STATUS_OK, ChannelHealthChecker.statusFor(200))
        assertEquals(ChannelHealthChecker.STATUS_OK, ChannelHealthChecker.statusFor(302))
        assertEquals(ChannelHealthChecker.STATUS_DEAD, ChannelHealthChecker.statusFor(404))
        assertEquals(ChannelHealthChecker.STATUS_DEAD, ChannelHealthChecker.statusFor(401))
        assertEquals(ChannelHealthChecker.STATUS_RETRY_GET, ChannelHealthChecker.statusFor(405))
        assertEquals(ChannelHealthChecker.STATUS_RETRY_GET, ChannelHealthChecker.statusFor(501))
    }
}
