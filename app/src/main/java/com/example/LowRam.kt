package com.example

import android.app.ActivityManager
import android.content.Context

/** Weak 32-bit TVs (e.g. Hisense SmartTV_4K_FFM) cannot afford the full EPG window or catalog. */
fun isLowRamDevice(context: Context): Boolean {
  val manager = context.getSystemService(ActivityManager::class.java) ?: return false
  val memInfo = ActivityManager.MemoryInfo().also { manager.getMemoryInfo(it) }
  return manager.isLowRamDevice || (memInfo.totalMem > 0L && memInfo.totalMem < 2L * 1024 * 1024 * 1024)
}
