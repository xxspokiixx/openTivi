package com.example.auto

import android.Manifest
import android.content.Context
import android.content.res.Configuration
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.prefs.AppPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object DrivingGuard : LocationListener {
  private const val SPEED_MAX_AGE_MS = 5_000L
  private val _speedMetersPerSecond = MutableStateFlow(Float.NaN)
  val speedMetersPerSecond: StateFlow<Float> = _speedMetersPerSecond.asStateFlow()

  private val _lastSpeedTimeMs = MutableStateFlow(0L)
  private val _locationPermissionGranted = MutableStateFlow(false)
  val locationPermissionGranted = _locationPermissionGranted.asStateFlow()
  private var locationManager: LocationManager? = null
  private var tvDevice = false
  private var appContext: Context? = null
  private var firstFastRealtimeMs = 0L

  fun start(context: Context) {
    appContext = context.applicationContext
    tvDevice = isTv(context)
    if (tvDevice) {
      Log.w("DrivingGuard", "TV device: video-in-motion guard disabled")
      return
    }
    val manager = locationManager ?: run {
      val hasFinePermission = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION,
      ) == PackageManager.PERMISSION_GRANTED
      val hasCoarsePermission = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION,
      ) == PackageManager.PERMISSION_GRANTED
      if (!hasFinePermission && !hasCoarsePermission) {
        Log.w("DrivingGuard", "Location permission not granted; speed source unavailable")
        return
      }
      context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
    }
    if (locationManager != null) return
    locationManager = manager
    _locationPermissionGranted.value = true
    val available = runCatching { manager.allProviders }.getOrDefault(emptyList())
    if (hasFinePermission(context) && LocationManager.GPS_PROVIDER in available) {
      try {
        manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1_000L, 0f, this)
      } catch (e: Exception) {
        Log.w("DrivingGuard", "GPS speed source unavailable", e)
      }
    }
    if (LocationManager.NETWORK_PROVIDER in available) {
      try {
        manager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 1_000L, 0f, this)
      } catch (e: Exception) {
        Log.w("DrivingGuard", "Network speed source unavailable", e)
      }
    }
  }

  private fun hasFinePermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

  private fun isTv(context: Context): Boolean =
    (context.resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK) ==
      Configuration.UI_MODE_TYPE_TELEVISION ||
      context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEVISION)

  fun stop() {
    locationManager?.removeUpdates(this)
    locationManager = null
    _locationPermissionGranted.value = false
    _lastSpeedTimeMs.value = 0L
    _speedMetersPerSecond.value = Float.NaN
    firstFastRealtimeMs = 0L
  }

  fun currentSpeedMetersPerSecond(): Float = if (
    _lastSpeedTimeMs.value == 0L ||
    SystemClock.elapsedRealtime() - _lastSpeedTimeMs.value > SPEED_MAX_AGE_MS
  ) {
    Float.NaN
  } else {
    _speedMetersPerSecond.value
  }

  fun isGuarded(prefs: AppPreferences): Boolean {
    if (tvDevice || (appContext?.let(::isTv) == true)) return false
    val speed = currentSpeedMetersPerSecond()
    val guarded = VideoMotionGuard.isGuarded(speed, prefs.videoInMotion, prefs.videoMotionThresholdKmh)
    // Require sustained motion: a single GPS jitter or stale fix must not block playback.
    val now = SystemClock.elapsedRealtime()
    if (!guarded) {
      firstFastRealtimeMs = 0L
      return false
    }
    if (firstFastRealtimeMs == 0L) firstFastRealtimeMs = now
    return now - firstFastRealtimeMs >= 2_000L
  }

  override fun onLocationChanged(location: Location) {
    // Only live fixes: cached last-known locations may carry an old speed while parked.
    if (!location.hasSpeed() || System.currentTimeMillis() - location.time > SPEED_MAX_AGE_MS) return
    _speedMetersPerSecond.value = location.getSpeed()
    _lastSpeedTimeMs.value = SystemClock.elapsedRealtime()
  }

  override fun onProviderDisabled(provider: String) = Unit
  override fun onProviderEnabled(provider: String) = Unit
  @Deprecated("Deprecated in Java")
  override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
}
