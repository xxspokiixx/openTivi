package com.greatest.player.core

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.greatest.player.core.epg.EpgSourcePrefs
import com.greatest.player.core.guide.GuidePrefs
import com.greatest.player.core.guide.GuideSettings
import com.greatest.player.core.parental.ParentalPrefs
import com.greatest.player.core.reminders.Reminder
import com.greatest.player.core.reminders.ReminderStore
import com.greatest.player.core.search.SearchHistoryPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Fase 3 (T1): prefs, stores and PIN lockout live in SharedPreferences("greatest"). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36]) // Robolectric 4.16 tops out at API 36; compileSdk is 37.
class Phase3PrefsTest {

    private lateinit var context: Context
    private lateinit var epg: EpgSourcePrefs
    private lateinit var guide: GuidePrefs
    private lateinit var search: SearchHistoryPrefs
    private lateinit var store: ReminderStore
    private lateinit var parental: ParentalPrefs

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("greatest", Context.MODE_PRIVATE).edit().clear().commit()
        guide = GuidePrefs(context)
        epg = EpgSourcePrefs(context)
        search = SearchHistoryPrefs(context)
        store = ReminderStore(context)
        parental = ParentalPrefs(context, guide)
    }

    @Test
    fun `search history trims blank entries and dedupes case insensitively`() {
        search.add("  Casa  ")
        search.add("casa")
        search.add("  ")
        assertEquals(listOf("casa"), search.queries.value)
        assertEquals("casa", SearchHistoryPrefs.normalize("  casa  "))
    }

    @Test
    fun `search history keeps newest first and caps at ten`() {
        repeat(12) { search.add("q$it") }
        val queries = search.queries.value
        assertEquals(10, queries.size)
        assertEquals("q11", queries.first())
        assertEquals("q2", queries.last())

        search.add("Q11")
        assertEquals(10, search.queries.value.size)
        assertEquals("Q11", search.queries.value.first())
        assertEquals(1, search.queries.value.count { it.equals("q11", ignoreCase = true) })
    }

    @Test
    fun `search history clears`() {
        search.add("one")
        search.clear()
        assertEquals(emptyList<String>(), search.queries.value)
    }

    @Test
    fun `epg sources are sorted by descending priority`() {
        epg.add("Low", "http://low", 1L, 5)
        epg.add("High", "http://high", null, 10)
        epg.add("Mid", "http://mid", 1L, 7)
        assertEquals(
            listOf("High", "Mid", "Low"),
            epg.sources.value.map { it.name },
        )
    }

    @Test
    fun `epg source rejects blank name blank url and duplicate url`() {
        assertThrows(IllegalArgumentException::class.java) { epg.add(" ", "http://x", null, 1) }
        assertThrows(IllegalArgumentException::class.java) { epg.add("X", "  ", null, 1) }
        assertEquals(emptyList<Any>(), epg.sources.value)

        epg.add("First", "http://same", 1L, 1)
        assertThrows(IllegalArgumentException::class.java) {
            epg.add("Second", "http://same", 2L, 2)
        }
        assertEquals(1, epg.sources.value.size)
    }

    @Test
    fun `epg source toggles enabled and clears assigned playlist`() {
        epg.add("A", "http://a", 1L, 3)
        epg.add("B", "http://b", 2L, 2)
        val a = epg.sources.value.first { it.name == "A" }
        epg.setEnabled(a.id, false)
        assertFalse(epg.sources.value.first { it.id == a.id }.enabled)

        epg.clearForPlaylist(1L)
        assertEquals(listOf("B"), epg.sources.value.map { it.name })
        epg.remove(epg.sources.value.single().id)
        assertEquals(emptyList<Any>(), epg.sources.value)
    }

    @Test
    fun `guide settings are clamped to their supported ranges`() {
        guide.update(
            GuideSettings(
                updateIntervalHours = 0,
                offsetMinutes = -1_000,
                pastDays = 99,
            )
        )
        var s = guide.settings.value
        assertEquals(1, s.updateIntervalHours)
        assertEquals(-720, s.offsetMinutes)
        assertEquals(30, s.pastDays)

        guide.update(GuideSettings(updateIntervalHours = 200, offsetMinutes = 1_000, pastDays = -1))
        s = guide.settings.value
        assertEquals(168, s.updateIntervalHours)
        assertEquals(720, s.offsetMinutes)
        assertEquals(0, s.pastDays)
    }

    @Test
    fun `guide defaults and pin requirement`() {
        assertEquals(12, guide.settings.value.updateIntervalHours)
        assertEquals(7, guide.settings.value.pastDays)
        assertTrue(guide.settings.value.partialScan)

        guide.update(GuideSettings(pinRequiredFor = setOf("record")))
        assertTrue(guide.requiresPin("record"))
        assertFalse(guide.requiresPin("channels"))
    }

    @Test
    fun `reminders are listed by effective fire time not start time`() {
        val late = Reminder("r2", 1L, "tvg-2", "Late", 2_000_000L, 5, "Ch 2")
        val early = Reminder("r1", 1L, "tvg-1", "Early", 1_000_000L, 30, "Ch 1")
        val middle = Reminder("r3", 1L, "tvg-3", "Middle", 1_500_000L, 10, "Ch 3")

        assertEquals(
            listOf("r1", "r3", "r2"),
            ReminderStore.sorted(listOf(late, early, middle)).map { it.id },
        )

        store.add(late)
        store.add(early)
        store.add(middle)
        assertEquals(listOf("r1", "r3", "r2"), store.list().map { it.id })
        assertEquals(listOf("r1", "r3", "r2"), store.reminders.value.map { it.id })
        store.remove("r3")
        assertEquals(listOf("r1", "r2"), store.list().map { it.id })
    }

    @Test
    fun `five failed attempts lock out for thirty seconds`() {
        parental.setPin("1234")
        repeat(4) { assertFalse(parental.recordFailure()) }
        assertEquals(4, parental.failedAttempts.value)
        assertTrue(parental.recordFailure())
        assertEquals(5, parental.failedAttempts.value)
        assertTrue(parental.lockedUntil.value > System.currentTimeMillis())
        assertTrue(parental.isLockedOut())

        assertFalse(parental.recordFailure())
        assertEquals(5, parental.failedAttempts.value)
        assertFalse(parental.verify("9999"))
        assertEquals(5, parental.failedAttempts.value)

        parental.resetFailures()
        assertEquals(0, parental.failedAttempts.value)
        assertFalse(parental.isLockedOut())
    }

    @Test
    fun `expired lockout starts a fresh failure count`() {
        parental.setPin("1234")
        repeat(5) { parental.recordFailure() }
        assertTrue(parental.isLockedOut())

        context.getSharedPreferences("greatest", Context.MODE_PRIVATE).edit()
            .putLong("parental_locked_until", System.currentTimeMillis() - 1_000L)
            .apply()
        val reloaded = ParentalPrefs(context, guide)
        assertFalse(reloaded.isLockedOut())
        assertFalse(reloaded.recordFailure())
        assertEquals(1, reloaded.failedAttempts.value)
    }

    @Test
    fun `verify counts failures and resets attempts on success`() {
        parental.setPin("1234")
        assertFalse(parental.verify("9999"))
        assertEquals(1, parental.failedAttempts.value)

        repeat(4) { parental.recordFailure() }
        assertTrue(parental.verify("1234"))
        assertEquals(0, parental.failedAttempts.value)
        assertTrue(parental.sessionUnlocked.value)
    }

    @Test
    fun `parental requires pin delegates to guide settings`() {
        guide.update(GuideSettings(pinRequiredFor = setOf("record")))
        assertTrue(parental.requiresPin("record"))
        assertTrue(parental.requirePinFor("record"))
        assertFalse(parental.requiresPin("channels"))
    }

    @Test
    fun `existing parental state behavior is preserved`() {
        parental.setPin("1234")
        assertTrue(parental.state.value.hasPin)
        parental.toggleLockedGroup("Kids")
        assertFalse(parental.allows("Kids"))
        assertTrue(parental.allows("News"))
        assertTrue(parental.verify("1234"))
        assertTrue(parental.allows("Kids"))
        parental.lockSession()
        assertFalse(parental.allows("Kids"))

        parental.setPin(null)
        assertFalse(parental.state.value.hasPin)
        assertTrue(parental.state.value.lockedGroups.isEmpty())
        assertFalse(parental.sessionUnlocked.value)
        assertNotEquals("", com.greatest.player.core.parental.PinHash.hash("0000"))
    }
}
