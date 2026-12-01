package com.greatest.player.core

import com.greatest.player.core.domain.DeepLinks
import com.greatest.player.core.domain.DeepLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeepLinksTest {

    @Test
    fun `play link extracts url and name`() {
        val link = DeepLinks.parse("player://play?url=http%3A%2F%2Fs.tv%2Flive.m3u8&name=ESPN")
        assertEquals(DeepLink.Play(url = "http://s.tv/live.m3u8", name = "ESPN"), link)
    }

    @Test
    fun `play link without name`() {
        val link = DeepLinks.parse("player://play?url=http%3A%2F%2Fs.tv%2Flive.m3u8")
        assertEquals(DeepLink.Play(url = "http://s.tv/live.m3u8", name = null), link)
    }

    @Test
    fun `add link extracts url and name`() {
        val link = DeepLinks.parse("player://add?url=http%3A%2F%2Fs.tv%2Flist.m3u&name=Main")
        assertEquals(DeepLink.Add(url = "http://s.tv/list.m3u", name = "Main"), link)
    }

    @Test
    fun `wrong scheme, host or missing url is rejected`() {
        assertNull(DeepLinks.parse("http://play?url=x"))
        assertNull(DeepLinks.parse("player://unknown?url=x"))
        assertNull(DeepLinks.parse("player://play"))
        assertNull(DeepLinks.parse("player://play?url="))
        assertNull(DeepLinks.parse(null))
    }
}
