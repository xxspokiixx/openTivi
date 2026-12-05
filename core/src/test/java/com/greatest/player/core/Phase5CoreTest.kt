package com.greatest.player.core

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.greatest.player.core.autostart.AutostartPrefs
import com.greatest.player.core.backup.BackupCodec
import com.greatest.player.core.backup.BackupData
import com.greatest.player.core.backup.BackupPlaylist
import com.greatest.player.core.files.FilePrefs
import com.greatest.player.core.playlists.PlaylistWizard
import com.greatest.player.core.playlists.WizardInput
import com.greatest.player.core.playlists.WizardType
import com.greatest.player.core.smb.SmbConfig
import com.greatest.player.core.smb.SmbPrefs
import com.greatest.player.core.update.UpdateChecker
import com.greatest.player.core.update.UpdateConfig
import com.greatest.player.core.update.UpdatePrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Fase 5 (T1): wizard, backup codec, update version compare and platform prefs. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36]) // Robolectric 4.16 tops out at API 36; compileSdk is 37.
class Phase5CoreTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("greatest", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun `wizard normalize trims fields and drops blank epg`() {
        val clean = PlaylistWizard.normalize(
            WizardInput(
                type = WizardType.M3U,
                url = "  http://host/list.m3u8  ",
                name = "  Sports  ",
                username = "  u  ",
                password = "  p  ",
                epgUrl = "   ",
                localContent = "  #EXTM3U  ",
            )
        )
        assertEquals("http://host/list.m3u8", clean.url)
        assertEquals("Sports", clean.name)
        assertEquals("u", clean.username)
        assertEquals("p", clean.password)
        assertNull(clean.epgUrl)
        assertEquals("#EXTM3U", clean.localContent)
    }

    @Test
    fun `wizard supports only types that can load channels`() {
        assertTrue(PlaylistWizard.isSupportedType(WizardType.M3U))
        assertTrue(PlaylistWizard.isSupportedType(WizardType.XTREAM))
        assertTrue(PlaylistWizard.isSupportedType(WizardType.FLUSSONIC))
        assertFalse(PlaylistWizard.isSupportedType(WizardType.STALKER))
    }

    @Test
    fun `wizard validation requires a fetch target except for pasted content`() {
        assertNotNull(PlaylistWizard.validate(WizardInput(WizardType.M3U, "  ")))
        assertNotNull(PlaylistWizard.validate(WizardInput(WizardType.FLUSSONIC, " ")))
        assertNotNull(PlaylistWizard.validate(WizardInput(WizardType.STALKER, " ")))
        assertNotNull(
            PlaylistWizard.validate(WizardInput(WizardType.XTREAM, "http://h", username = " "))
        )
        assertNull(
            PlaylistWizard.validate(WizardInput(WizardType.M3U, "", localContent = "#EXTM3U"))
        )
        assertNull(PlaylistWizard.validate(WizardInput(WizardType.FLUSSONIC, "http://h")))
        assertNull(PlaylistWizard.validate(WizardInput(WizardType.XTREAM, "http://h", username = "u")))
    }

    @Test
    fun `backup codec roundtrips playlists favorites and prefs`() {
        val data = BackupData(
            playlists = listOf(
                BackupPlaylist("Sports", "http://h/list.m3u8", "m3u"),
                BackupPlaylist("Xtream", "http://h/player_api.php", "xtream"),
            ),
            favorites = listOf("http://h/ch1"),
            prefs = mapOf(
                "greatest" to mapOf("guide_settings" to "s:{}", "auto_check" to "b:true"),
                "sync" to mapOf("url" to "s:http://sync"),
            ),
        )
        assertEquals(data, BackupCodec.decode(BackupCodec.encode(data)))
    }

    @Test
    fun `backup codec rejects wrong version and null lists`() {
        assertNull(BackupCodec.decode("{"))
        assertNull(
            BackupCodec.decode(
                """{"version":2,"playlists":[],"favorites":[],"prefs":{}}"""
            )
        )
        assertNull(
            BackupCodec.decode(
                """{"version":1,"playlists":null,"favorites":[],"prefs":{}}"""
            )
        )
        assertNull(
            BackupCodec.decode(
                """{"version":1,"playlists":[],"favorites":null,"prefs":{}}"""
            )
        )
        assertNull(
            BackupCodec.decode(
                """{"version":1,"playlists":[],"favorites":[],"prefs":null}"""
            )
        )
    }

    @Test
    fun `update version compare handles multi digit segments`() {
        assertTrue(UpdateChecker.isNewer("1.2.10", "1.2.9"))
        assertFalse(UpdateChecker.isNewer("1.2.9", "1.2.10"))
        assertFalse(UpdateChecker.isNewer("1.2.10", "1.2.10"))
        assertTrue(UpdateChecker.isNewer("2.0", "1.9.9"))
        assertFalse(UpdateChecker.isNewer("bad", "1.0"))
    }

    @Test
    fun `file folders persist clean paths and reject blanks`() {
        val prefs = FilePrefs(context)
        prefs.setLogos("  /data/logos  ")
        prefs.setRecordings("/data/recordings")
        prefs.setBackup("/data/backup")

        assertEquals("/data/logos", prefs.folders.value.logos)
        assertEquals("/data/recordings", FilePrefs(context).folders.value.recordings)
        assertEquals("/data/backup", prefs.folders.value.backup)

        assertThrows(IllegalArgumentException::class.java) { prefs.setLogos("  ") }
        assertThrows(IllegalArgumentException::class.java) { prefs.setRecordings("") }
        assertThrows(IllegalArgumentException::class.java) { prefs.setBackup(" ") }
        assertEquals("/data/logos", prefs.folders.value.logos)
    }

    @Test
    fun `smb config validates server and share and clears`() {
        val prefs = SmbPrefs(context)
        prefs.save(
            SmbConfig(
                server = "  nas.local  ",
                share = " Media ",
                username = " u ",
                password = " p ",
                mac = " aa:bb ",
            )
        )
        assertEquals("nas.local", prefs.config.value.server)
        assertEquals("Media", prefs.config.value.share)
        assertEquals("u", SmbPrefs(context).config.value.username)

        assertThrows(IllegalArgumentException::class.java) {
            prefs.save(SmbConfig(server = " ", share = "Media"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            prefs.save(SmbConfig(server = "nas.local", share = ""))
        }
        assertEquals("nas.local", prefs.config.value.server)

        prefs.clear()
        assertEquals("", prefs.config.value.server)
        assertEquals("", prefs.config.value.password)
    }

    @Test
    fun `update and autostart prefs persist and normalize`() {
        val update = UpdatePrefs(context)
        assertFalse(update.config.value.autoCheck)
        update.save(UpdateConfig(updateUrl = "  http://host/version.json  ", autoCheck = true))
        assertEquals("http://host/version.json", UpdatePrefs(context).config.value.updateUrl)
        assertTrue(update.config.value.autoCheck)

        val autostart = AutostartPrefs(context)
        assertFalse(autostart.enabled.value)
        autostart.set(true)
        assertTrue(autostart.enabled.value)
        assertTrue(AutostartPrefs(context).enabled.value)
        autostart.set(false)
        assertFalse(autostart.enabled.value)
    }
}
