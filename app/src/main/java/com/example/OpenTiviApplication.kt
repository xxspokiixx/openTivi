package com.example

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.memory.MemoryCache

class OpenTiviApplication : Application(), ImageLoaderFactory {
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
      .build()
  }
}
