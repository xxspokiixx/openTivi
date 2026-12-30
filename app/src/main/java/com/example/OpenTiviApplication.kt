package com.example

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.memory.MemoryCache

class OpenTiviApplication : Application(), ImageLoaderFactory {
  override fun attachBaseContext(base: Context) {
    super.attachBaseContext(base)
    // Warm the main SharedPreferences file before the first Compose read on the main thread.
    runCatching { base.getSharedPreferences("ar.tvplayer.tv_preferences", Context.MODE_PRIVATE).all }
  }

  override fun onCreate() {
    super.onCreate()
    // MediaCodec warm-up off the main thread; a failure flips force_sw_decoder for playback.
    Thread({ com.example.player.CodecWarmup.warm(this) }, "codec-warmup").apply {
      isDaemon = true
      start()
    }
  }

  override fun newImageLoader(): ImageLoader {
    val manager = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val info = ActivityManager.MemoryInfo().also { manager?.getMemoryInfo(it) }
    val lowRam = manager?.isLowRamDevice == true || info.totalMem < 2L * 1024 * 1024 * 1024
    return ImageLoader.Builder(this)
      .memoryCache {
        MemoryCache.Builder(this)
          .maxSizeBytes(if (lowRam) 8 * 1024 * 1024 else 24 * 1024 * 1024)
          .build()
      }
      // Halve decoded poster/logo bitmap RAM on low-memory devices (Hisense, old Fire TV).
      .allowRgb565(lowRam)
      .build()
  }
}
