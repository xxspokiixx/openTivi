package com.example.player

import com.example.data.db.ChannelEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ChannelVariantFinderTest {
  private fun channel(
    id: Long,
    playlistId: Long,
    name: String,
    position: Int = 0,
    visible: Boolean = true,
    blocked: Boolean = false,
    external: Boolean = false,
  ) = ChannelEntity(
    id = id,
    playlistId = playlistId,
    groupId = 1L,
    name = name,
    url = "http://example.test/$id.ts",
    positionInPlaylist = position,
    isVisible = visible,
    isBlocked = blocked,
    useExternalPlayer = external,
  )

  @Test
  fun `name key strips quality and feed tags but keeps channel identity`() {
    val fhd = ChannelVariantFinder.nameKey("HBO + *FHD | DUAL AUDIO | MX")
    assertEquals("hbo+", fhd.base)
    assertEquals(setOf("fhd"), fhd.qualities)

    val hd = ChannelVariantFinder.nameKey("HBO + *HD | DUAL-AUDIO")
    assertEquals("hbo+", hd.base)
    assertEquals(setOf("hd"), hd.qualities)

    val hq = ChannelVariantFinder.nameKey("HBO + *HQ")
    assertEquals("hbo+", hq.base)
    assertEquals(setOf("hq"), hq.qualities)

    val h265 = ChannelVariantFinder.nameKey("HBO + *FHD • H265")
    assertEquals("hbo+", h265.base)
    assertEquals(setOf("fhd", "h265"), h265.qualities)

    val seq = ChannelVariantFinder.nameKey("HBO 2 *FHD")
    assertEquals("hbo 2", seq.base)
    assertEquals(setOf("fhd"), seq.qualities)

    val family = ChannelVariantFinder.nameKey("HBO FAMILY FHD")
    assertEquals("hbo family", family.base)
    assertEquals(setOf("fhd"), family.qualities)
  }

  @Test
  fun `provider picks different quality variant and never mixes sources or playlists`() {
    val current = channel(1, 2, "HBO + *HD | DUAL AUDIO | MX", position = 1)
    val sameQuality = channel(2, 2, "HBO + *HD | DUAL-AUDIO", position = 2)
    val fhd = channel(3, 2, "HBO + *FHD | DUAL AUDIO | MX", position = 3)
    val hq = channel(4, 2, "HBO + *HQ", position = 4)
    val otherBase = channel(5, 2, "HBO 2 *FHD", position = 5)
    val xugar = channel(6, 1, "HBO + FHD", position = 1)
    val otherProvider = channel(7, 3, "HBO + *FHD", position = 2)
    val blocked = channel(8, 2, "HBO + *LQ", position = 6, blocked = true)
    val hidden = channel(9, 2, "HBO + *4K", position = 7, visible = false)
    val external = channel(10, 2, "HBO + *HEVC", position = 8, external = true)
    val channels = listOf(current, sameQuality, fhd, hq, otherBase, xugar, otherProvider, blocked, hidden, external)

    val first = ChannelVariantFinder.findNextVariant(current, channels, setOf(1L), setOf(1L))
    assertNotNull(first)
    assertEquals(fhd.id, first!!.id)

    val second = ChannelVariantFinder.findNextVariant(current, channels, setOf(1L), setOf(1L, fhd.id))
    assertNotNull(second)
    assertEquals(hq.id, second!!.id)

    assertNull(ChannelVariantFinder.findNextVariant(current, channels, setOf(1L), setOf(1L, fhd.id, hq.id, sameQuality.id)))
  }

  @Test
  fun `xugar matches only xugar channels with a different quality`() {
    val current = channel(20, 1, "HBO FAMILY HD", position = 1)
    val fhd = channel(21, 1, "HBO FAMILY FHD", position = 2)
    val provider = channel(22, 2, "HBO FAMILY *FHD | DUAL AUDIO | MX", position = 1)
    val other = channel(23, 1, "HBO FAMILY HD", position = 3)
    val channels = listOf(current, fhd, provider, other)

    val match = ChannelVariantFinder.findNextVariant(current, channels, setOf(1L), setOf(20L))
    assertNotNull(match)
    assertEquals(fhd.id, match!!.id)
  }

  @Test
  fun `same quality duplicates are not resolution variants`() {
    val current = channel(30, 2, "AXN *HD | DUAL-AUDIO", position = 1)
    val duplicate = channel(31, 2, "AXN MX *HD", position = 2)
    val hq = channel(32, 2, "AXN *HQ", position = 3)
    val channels = listOf(duplicate, current, hq)
    val match = ChannelVariantFinder.findNextVariant(current, channels, emptySet(), setOf(30L))
    assertEquals(hq.id, match?.id)
  }
}
