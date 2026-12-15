package com.example.auto

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.prefs.AppPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object DrivingGuard : LocationListener {
  private val _speedMetersPerSecond = MutableStateFlow(Float.NaN)
  val speedMetersPerSecond: StateFlow<Float> = _speedMetersPerSecond.asStateFlow()

  private val _locationPermissionGranted = MutableStateFlow(false)
  val locationPermissionGranted = _locationPermissionGranted.asStateFlow()
  private var locationManager: LocationManager? = null

  fun start(context: Context) {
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
    if (hasFinePermission(context)) {
      try {
        manager.getLastKnownLocation(LocationManager.GPS_PROVIDER)?.let(::onLocationChanged)
        manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1_000L, 0f, this)
      } catch (e: SecurityException) {
        Log.w("DrivingGuard", "GPS speed source unavailable", e)
      }
    }
    try {
      manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)?.let(::onLocationChanged)
      manager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 1_000L, 0f, this)
    } catch (e: SecurityException) {
      Log.w("DrivingGuard", "Network speed source unavailable", e)
    }
  }

  private fun hasFinePermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

  fun stop() {
    locationManager?.removeUpdates(this)
    locationManager = null
    _locationPermissionGranted.value = false
    _speedMetersPerSecond.value = Float.NaN
  }

  fun isGuarded(prefs: AppPreferences): Boolean = VideoMotionGuard.isGuarded(
    _speedMetersPerSecond.value,
    prefs.videoInMotion,
    prefs.videoMotionThresholdKmh,
  )

  override fun onLocationChanged(location: Location) {
    if (location.hasSpeed()) _speedMetersPerSecond.value = location.getSpeed()
  }

  override fun onProviderDisabled(provider: String) = Unit
  override fun onProviderEnabled(provider: String) = Unit
  @Deprecated("Deprecated in Java")
  override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
}
