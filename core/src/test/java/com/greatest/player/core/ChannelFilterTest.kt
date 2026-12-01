package com.greatest.player.core

import com.greatest.player.core.data.db.ChannelEntity
import com.greatest.player.core.domain.ChannelFilter
import com.greatest.player.core.domain.ChannelFilter.Criteria
import org.junit.Assert.assertEquals
import org.junit.Test

class ChannelFilterTest {

    private fun channel(id: Long, name: String, group: String? = null, tvgId: String? = null) =
        ChannelEntity(id = id, playlistId = 1L, name = name, url = "u$id", groupName = group, tvgId = tvgId)

    private val channels = listOf(
        channel(1, "ESPN HD", group = "Sports", tvgId = "espn"),
        channel(2, "HBO 4K", group = "Movies", tvgId = "hbo"),
        channel(3, "Nick SD", group = "Kids"),
        channel(4, "Cartoon Network", group = "Kids", tvgId = "cartoon"),
    )

    private val epgNow = mapOf(
        "espn" to "SportsCenter Live",
        "cartoon" to "Tom & Jerry",
    )

    @Test
    fun `empty criteria keeps everything`() {
        val result = ChannelFilter.apply(channels, epgNow, Criteria())
        assertEquals(channels, result)
    }

    @Test
    fun `query matches channel name case-insensitively`() {
        val result = ChannelFilter.apply(channels, epgNow, Criteria(query = "espn"))
        assertEquals(listOf(1L), result.map { it.id })
    }

    @Test
    fun `query matches group name`() {
        val result = ChannelFilter.apply(channels, epgNow, Criteria(query = "kids"))
        assertEquals(listOf(3L, 4L), result.map { it.id })
    }

    @Test
    fun `query matches current programme title`() {
        val result = ChannelFilter.apply(channels, epgNow, Criteria(query = "jerry"))
        assertEquals(listOf(4L), result.map { it.id })
    }

    @Test
    fun `group filter is exact and case-insensitive`() {
        val result = ChannelFilter.apply(channels, epgNow, Criteria(group = "MOVIES"))
        assertEquals(listOf(2L), result.map { it.id })
    }

    @Test
    fun `quality tokens are detected with boundaries`() {
        assertEquals("HD", ChannelFilter.qualityOf("ESPN HD", null))
        assertEquals("FHD", ChannelFilter.qualityOf("espN FHD", "Sports"))
        assertEquals("4K", ChannelFilter.qualityOf("HBO 4K", null))
        assertEquals("4K", ChannelFilter.qualityOf("Discovery UHD", null))
        assertEquals("SD", ChannelFilter.qualityOf("Nick SD", null))
        assertEquals(null, ChannelFilter.qualityOf("Cartoon Network", null))
        // No word boundary: "MyHD" is a brand, not a quality tag.
        assertEquals(null, ChannelFilter.qualityOf("MyHD TV", null))
        // FHD must not be classified as plain HD.
        assertEquals("FHD", ChannelFilter.qualityOf("AE FHD", null))
    }

    @Test
    fun `quality filter selects matching channels`() {
        val result = ChannelFilter.apply(channels, epgNow, Criteria(quality = "4K"))
        assertEquals(listOf(2L), result.map { it.id })
    }

    @Test
    fun `combined criteria intersect`() {
        val result = ChannelFilter.apply(
            channels,
            epgNow,
            Criteria(group = "Kids", query = "tom"),
        )
        assertEquals(listOf(4L), result.map { it.id })
    }
}
