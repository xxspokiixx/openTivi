package com.greatest.player.core

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.greatest.player.core.player.MpvShaderPrefs
import com.greatest.player.core.player.MpvShaders
import com.greatest.player.core.player.PlaybackEngineId
import com.greatest.player.core.player.PlayerFilters
import com.greatest.player.core.recording.RecordingPlan
import com.greatest.player.core.recording.RecordingPlanPrefs
import com.greatest.player.core.remotebuttons.RemoteButtonPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Fase 4 (T1): per-engine filter resolution and the two SharedPreferences-backed plans. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlayerFiltersTest {

    @Test
    fun `only one upscaler reaches mpv when FSRCNNX and SSim superres are both enabled`() {
        val state = MpvShaderPrefs.State(
            fsrcnnx = "8-0-4-1",
            enabled = setOf(MpvShaderPrefs.State.SSIM_SUPERRES),
        )
        val shaders = PlayerFilters.resolve(state, true, PlaybackEngineId.MPV).shaders
        assertEquals(
            1,
            shaders.count { it.startsWith("FSRCNNX") || it.contains("SSimSuperRes") },
        )
    }

    @Test
    fun `upscaler toggle never stacks FSRCNNX light on SSimSuperRes`() {
        val state = MpvShaderPrefs.State(
            fsrcnnx = MpvShaderPrefs.State.FSRCNNX_NONE,
            enabled = setOf(MpvShaderPrefs.State.SSIM_SUPERRES),
        )
        val shaders = PlayerFilters.resolve(state, true, PlaybackEngineId.MPV).shaders
        assertTrue(shaders.any { it.startsWith("FSRCNNX") })
        assertFalse(shaders.any { it.contains("SSimSuperRes") })
    }


    @Test
    fun `only one upscaler is applied when FSRCNNX and SSim superres are both enabled`() {
        val state = MpvShaderPrefs.State(
            fsrcnnx = "8-0-4-1",
            enabled = setOf(MpvShaderPrefs.State.SSIM_SUPERRES),
        )
        val shaders = MpvShaders.resolve(state)
        assertTrue(shaders.any { it.startsWith("FSRCNNX") })
        assertFalse(shaders.any { it.contains("SSimSuperRes") })
    }


    private lateinit var context: Context
    private lateinit var plans: RecordingPlanPrefs
    private lateinit var buttons: RemoteButtonPrefs

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("greatest", Context.MODE_PRIVATE).edit().clear().commit()
        plans = RecordingPlanPrefs(context)
        buttons = RemoteButtonPrefs(context)
    }

    @Test
    fun `mpv adds the light FSRCNNX upscaler alongside selected shaders`() {
        val state = MpvShaderPrefs.State(enabled = setOf(MpvShaderPrefs.State.CAS))
        val plan = PlayerFilters.resolve(state, true, PlaybackEngineId.MPV)
        assertEquals(listOf("CAS-scaled.glsl", "FSRCNNX_x2_8-0-4-1.glsl"), plan.shaders)
        assertTrue(plan.upscaler)
        assertTrue(plan.supported)
        assertEquals("FX: 2", plan.badge)
    }

    @Test
    fun `mpv with nothing selected and no upscaler reports off`() {
        val plan = PlayerFilters.resolve(MpvShaderPrefs.State(), false, PlaybackEngineId.MPV)
        assertEquals(emptyList<String>(), plan.shaders)
        assertFalse(plan.upscaler)
        assertTrue(plan.supported)
        assertEquals("FX: off", plan.badge)
    }

    @Test
    fun `mpv never duplicates FSRCNNX when one is already selected`() {
        val light = MpvShaderPrefs.State(fsrcnnx = "8-0-4-1")
        assertEquals(
            listOf("FSRCNNX_x2_8-0-4-1.glsl"),
            PlayerFilters.resolve(light, true, PlaybackEngineId.MPV).shaders,
        )
        val strong = MpvShaderPrefs.State(fsrcnnx = "16-0-4-1")
        val plan = PlayerFilters.resolve(strong, true, PlaybackEngineId.MPV)
        assertEquals(listOf("FSRCNNX_x2_16-0-4-1.glsl"), plan.shaders)
        assertEquals(1, plan.shaders.count { it.contains("FSRCNNX") })
    }

    @Test
    fun `exo reports limited badge for mpv-only shaders without applying them`() {
        val state = MpvShaderPrefs.State(
            enabled = setOf(MpvShaderPrefs.State.ADAPTIVE_SHARPEN),
        )
        val plan = PlayerFilters.resolve(state, true, PlaybackEngineId.EXOPLAYER)
        assertEquals(emptyList<String>(), plan.shaders)
        assertTrue(plan.upscaler)
        assertFalse(plan.supported)
        assertEquals("FX: limited", plan.badge)
    }

    @Test
    fun `exo uses Anime4K and off badges honestly`() {
        val on = PlayerFilters.resolve(MpvShaderPrefs.State(), true, PlaybackEngineId.EXOPLAYER)
        assertTrue(on.supported)
        assertEquals("FX: Anime4K", on.badge)
        val off = PlayerFilters.resolve(MpvShaderPrefs.State(), false, PlaybackEngineId.EXOPLAYER)
        assertEquals("FX: off", off.badge)
        assertFalse(off.upscaler)
    }

    @Test
    fun `recording margins move the fire time earlier and the end time later`() {
        val plan = RecordingPlan(1L, "News", "http://x", 10_000_000L, 3_600_000L, 5, 10)
        assertEquals(10_000_000L - 5 * 60_000L, RecordingPlanPrefs.fireAt(plan))
        assertEquals(10_000_000L + 3_600_000L + 10 * 60_000L, RecordingPlanPrefs.endAt(plan))

        plans.add(plan)
        assertEquals(listOf(plan), plans.plans.value)
        plans.remove(plan)
        assertEquals(emptyList<RecordingPlan>(), plans.plans.value)
    }

    @Test
    fun `remote buttons keep defaults reset cleanly and reject unknown keys and actions`() {
        val defaults = RemoteButtonPrefs.defaults()
        assertEquals("Select", defaults["ok"])
        assertEquals("Record", defaults["ok_long"])
        assertEquals("Guide", defaults["dpad_up"])
        assertEquals("Info", defaults["dpad_down"])
        assertEquals("Rewind", defaults["dpad_left"])
        assertEquals("Forward", defaults["dpad_right"])
        assertEquals("Back", defaults["back"])
        assertEquals(defaults, buttons.actions.value)
        assertEquals(
            listOf(
                "ok", "ok_long", "dpad_up", "dpad_up_long", "dpad_down", "dpad_down_long",
                "dpad_left", "dpad_left_long", "dpad_right", "dpad_right_long", "back", "back_long",
            ),
            buttons.orderedKeys(),
        )

        buttons.set("dpad_up", "Info")
        assertEquals("Info", buttons.actions.value["dpad_up"])
        buttons.set("ok", "Teleport")
        assertEquals("Select", buttons.actions.value["ok"])
        buttons.set("dpad_up_long", "Nonsense")
        assertEquals("Guide", buttons.actions.value["dpad_up_long"])
        buttons.set("mystery", "Back")
        assertFalse(buttons.actions.value.containsKey("mystery"))

        buttons.resetDefaults()
        assertEquals(defaults, buttons.actions.value)
    }
}
