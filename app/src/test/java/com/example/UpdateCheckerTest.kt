package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.network.AppVersion
import com.example.data.network.UpdateChecker
import com.example.data.network.chooseApkAsset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UpdateCheckerTest {

  @Test
  fun `detects newer releases and ignores the v prefix`() {
    assertTrue(AppVersion.isNewer("v0.1.2", "0.1.1"))
    assertTrue(AppVersion.isNewer("v1.0", "0.1.2"))
    assertFalse(AppVersion.isNewer("0.1.1", "v0.1.1"))
    assertFalse(AppVersion.isNewer("0.1.0", "0.1.1"))
  }

  @Test
  fun `picks the release apk matching the device ABI and falls back to universal`() {
    val arm64 = "app-arm64-v8a-debug.apk" to "https://example.test/arm64"
    val v7a = "app-armeabi-v7a-debug.apk" to "https://example.test/v7a"
    val universal = "app-debug.apk" to "https://example.test/universal"
    val notes = "checksums.txt" to "https://example.test/checksums"

    assertEquals("https://example.test/v7a", chooseApkAsset(listOf(notes, arm64, universal, v7a), listOf("armeabi-v7a")))
    assertEquals("https://example.test/arm64", chooseApkAsset(listOf(notes, v7a, universal, arm64), listOf("arm64-v8a", "armeabi-v7a")))
    assertEquals("https://example.test/universal", chooseApkAsset(listOf(notes, universal), listOf("armeabi-v7a")))
    // Older releases only have one APK with no ABI suffix.
    assertEquals("https://example.test/only", chooseApkAsset(listOf("app-debug.apk" to "https://example.test/only"), listOf("armeabi-v7a")))
    assertNull(chooseApkAsset(listOf(notes), listOf("armeabi-v7a")))
    assertNull(chooseApkAsset(emptyList(), listOf("armeabi-v7a")))
  }

  @Test
  fun `deletes downloaded apks in app files and cache but keeps other files`() {
    val ctx = ApplicationProvider.getApplicationContext<Context>()
    val dirs = listOfNotNull(ctx.cacheDir, ctx.filesDir, ctx.getExternalFilesDir(null))
    val apks = dirs.map { File(it, "openTivi-update.apk").apply { writeText("apk") } } +
      File(ctx.filesDir, "old-update.APK").apply { writeText("apk") } +
      File(ctx.filesDir, "backups").apply { mkdirs() }.let { File(it, "nested.apk").apply { writeText("apk") } }
    val keep = File(ctx.filesDir, "mihogar.m3u").apply { writeText("playlist") }

    assertEquals(apks.size, UpdateChecker.deleteStaleApks(ctx))

    apks.forEach { assertFalse(it.exists()) }
    assertTrue(keep.exists())
    assertEquals("playlist", keep.readText())
  }
}
