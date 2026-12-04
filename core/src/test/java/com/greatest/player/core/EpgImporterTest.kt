package com.greatest.player.core

import com.greatest.player.core.domain.ProgrammeDraft
import com.greatest.player.core.epg.EpgImporter
import com.greatest.player.core.guide.GuideSettings
import org.junit.Assert.assertEquals
import org.junit.Test

class EpgImporterTest {

    private val now = System.currentTimeMillis()

    @Test
    fun `offset shifts start and stop`() {
        val drafts = listOf(ProgrammeDraft("ch1", now, now + 3_600_000L, "Show"))
        val result = EpgImporter.prepare(drafts, GuideSettings(offsetMinutes = 30), 7L)
        assertEquals(1, result.size)
        assertEquals(now + 30 * 60_000L, result[0].start)
        assertEquals(now + 3_600_000L + 30 * 60_000L, result[0].stop)
        assertEquals("Show", result[0].title)
    }

    @Test
    fun `programmes older than retention are dropped`() {
        val old = ProgrammeDraft("ch1", now - 10 * 86_400_000L, now - 9 * 86_400_000L, "Old")
        val recent = ProgrammeDraft("ch1", now, now + 60_000L, "Recent")
        val result = EpgImporter.prepare(
            listOf(old, recent),
            GuideSettings(pastDays = 7),
            7L,
        )
        assertEquals(listOf("Recent"), result.map { it.title })
    }

    @Test
    fun `missing stop falls back to start`() {
        val result = EpgImporter.prepare(
            listOf(ProgrammeDraft("ch1", now, null, "No stop")),
            GuideSettings(),
            7L,
        )
        assertEquals(result[0].start, result[0].stop)
    }
}
