package com.greatest.player.core

import com.greatest.player.core.data.network.XtreamClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class XtreamClientTest {

    @Test
    fun `rebuilds guide url from stored api base`() {
        assertEquals(
            "http://mypanel.tv:8080/xmltv.php?username=u&password=p",
            XtreamClient.epgUrlFromApiBase(
                "http://mypanel.tv:8080/player_api.php?username=u&password=p"
            ),
        )
    }

    @Test
    fun `recovers credentials and host from stored api base`() {
        assertEquals(
            Triple("http://mypanel.tv:8080", "u", "p"),
            XtreamClient.credentialsFromApiBase(
                "http://mypanel.tv:8080/player_api.php?username=u&password=p"
            ),
        )
        assertNull(
            XtreamClient.credentialsFromApiBase("http://mypanel.tv:8080/m3u.php")
        )
    }

    @Test
    fun `detects api base urls`() {
        assertEquals(true, XtreamClient.isApiBase("http://h:8080/player_api.php?username=u&password=p"))
        assertEquals(false, XtreamClient.isApiBase("http://h:8080/get.php?username=u"))
    }

    @Test
    fun `missing credentials yields null`() {
        assertNull(
            XtreamClient.epgUrlFromApiBase("http://mypanel.tv:8080/player_api.php?username=u")
        )
        assertNull(XtreamClient.epgUrlFromApiBase("not a url"))
        assertNull(XtreamClient.epgUrlFromApiBase("http://mypanel.tv:8080/m3u.php"))
    }
}
