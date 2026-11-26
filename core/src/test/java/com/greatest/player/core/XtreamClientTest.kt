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
    fun `missing credentials yields null`() {
        assertNull(
            XtreamClient.epgUrlFromApiBase("http://mypanel.tv:8080/player_api.php?username=u")
        )
        assertNull(XtreamClient.epgUrlFromApiBase("not a url"))
        assertNull(XtreamClient.epgUrlFromApiBase("http://mypanel.tv:8080/m3u.php"))
    }
}
