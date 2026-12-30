package com.example.data.repo

import com.example.data.db.ChannelEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EpgNameMatcherTest {

  @Test
  fun `matches full and core channel names`() {
    val index = EpgNameIndex(
      listOf(
        "ESPN2" to "SP | ESPN 2",
        "ATVSUR" to "PE | ATV SUR *HQ",
        "24H" to "CL | 24 HORAS *HD",
        "CAPITAL" to "CO | CANAL CAPITAL *HD",
        "ESTRELLAS" to "MX | CANAL DE LAS ESTRELLAS *HD",
        "ALF" to "24 HORAS | ALF",
      ),
      setOf("ESPN2", "ATVSUR", "24H", "CAPITAL", "ESTRELLAS", "ALF"),
    )
    assertEquals("ESPN2", index.match("ESPN 2 HD"))
    assertEquals("ATVSUR", index.match("H ATV SUR HD"))
    assertEquals("24H", index.match("24 Horas (Chile)"))
    assertEquals("CAPITAL", index.match("Capital TV HD HD"))
    assertEquals("ESTRELLAS", index.match("Las Estrellas HD (Nacional)(Opc.3)"))
    assertEquals("ALF", index.match("24 HORAS | ALF"))
  }

  @Test
  fun `rejects numeric and overly generic matches`() {
    val index = EpgNameIndex(
      listOf(
        "ESPN2" to "SP | ESPN 2",
        "ESPN2SUR" to "ESPN 2 SUR",
        "RAISPORT1" to "Rai Sport 1",
        "SUR" to "ES | CANAL SUR",
        "LA1" to "LA 1 4K",
      ),
      setOf("ESPN2", "ESPN2SUR", "RAISPORT1", "SUR", "LA1"),
    )
    assertNull(index.match("ESPN 3 HD"))
    assertNull(index.match("Canal Sur 2"))
    assertNull(index.match("Rai 1"))
    assertNull(index.match("TV 1 (Bulgaria)"))
    assertEquals("LA1", index.match("La 1"))
  }

  @Test
  fun `matches epgshare dotted names with region suffix`() {
    val index = EpgNameIndex(
      listOf(
        "Canal.ESPN.(Argentina).ar" to "Canal.ESPN.(Argentina).ar",
        "Canal.Bandamax.mx" to "Canal.Bandamax.mx",
        "Win.Sports.co" to "Win.Sports.co",
        "Canal.A&E.co" to "Canal.A&E.co",
        "Canal.ESPN.(Mexico).mx" to "Canal.ESPN.(Mexico).mx",
      ),
      setOf(
        "Canal.ESPN.(Argentina).ar", "Canal.Bandamax.mx", "Win.Sports.co",
        "Canal.A&E.co", "Canal.ESPN.(Mexico).mx",
      ),
    )
    assertEquals("Canal.ESPN.(Argentina).ar", index.match("ESPN HD"))
    assertEquals("Canal.Bandamax.mx", index.match("BANDAMAX HD"))
    assertEquals("Win.Sports.co", index.match("WIN Sports HD"))
    assertEquals("Canal.A&E.co", index.match("A&E HD"))
  }

  @Test
  fun `prefers active ids and keeps explicit channel epg ids`() {
    val index = EpgNameIndex(
      listOf("OLD" to "Nickelodeon", "NEW" to "NICKELODEON *HD"),
      setOf("NEW"),
    )
    assertEquals("NEW", index.match("Nickelodeon HD"))
    val channels = listOf(
      ChannelEntity(id = 10, playlistId = 1, groupId = 1, name = "Nickelodeon HD", url = "x"),
      ChannelEntity(id = 11, playlistId = 1, groupId = 1, name = "Nickelodeon HD", url = "x", tvgId = "manual"),
      ChannelEntity(id = 12, playlistId = 1, groupId = 1, name = "Nickelodeon HD", url = "x", userTvgId = "user"),
    )
    val map = buildEpgMatchMap(channels, index)
    assertEquals(mapOf(10L to "NEW"), map)
    assertEquals("manual", epgKeyFor(channels[1], map))
    assertEquals("user", epgKeyFor(channels[2], map))
    assertEquals("NEW", epgKeyFor(channels[0], map))
  }
}
