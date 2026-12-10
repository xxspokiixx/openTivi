package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.prefs.PinVerifyResult
import com.example.data.prefs.PreferencesRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PreferencesPinTest {

  @Test
  fun `pin setup, verification, and 5-attempt lockout behave properly`() {
    val ctx = ApplicationProvider.getApplicationContext<Context>()
    val repo = PreferencesRepository(ctx)
    repo.resetAllToDefaults()

    repo.setPin("4321")
    assertTrue(repo.current.parentalEnabled)
    assertEquals(PinVerifyResult.Success, repo.verifyPin("4321", nowMs = 1_000L))

    repeat(4) { i ->
      val res = repo.verifyPin("0000", nowMs = 2_000L)
      assertTrue(res is PinVerifyResult.Invalid)
      assertEquals(4 - i, (res as PinVerifyResult.Invalid).remainingAttempts)
    }

    val fifth = repo.verifyPin("0000", nowMs = 2_000L)
    assertTrue(fifth is PinVerifyResult.LockedOut)

    val duringLockout = repo.verifyPin("4321", nowMs = 5_000L)
    assertTrue(duringLockout is PinVerifyResult.LockedOut)

    val afterLockout = repo.verifyPin("4321", nowMs = 40_000L)
    assertEquals(PinVerifyResult.Success, afterLockout)
  }
}
