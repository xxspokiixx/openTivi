package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.prefs.PreferencesRepository
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PreferencesCarPrefsTest {
  @Test
  fun `car video preferences load and persist`() {
    val ctx = ApplicationProvider.getApplicationContext<Context>()
    val repo = PreferencesRepository(ctx)
    repo.resetAllToDefaults()

    assertFalse(repo.current.videoInMotion)
    assertTrue(repo.current.carHostAllowAny)

    repo.setBoolean("videoInMotion", true)
    repo.setBoolean("carHostAllowAny", false)
    assertTrue(repo.current.videoInMotion)
    assertFalse(repo.current.carHostAllowAny)
  }
}
