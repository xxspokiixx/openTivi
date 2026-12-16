package com.example.auto

import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.view.Surface
import androidx.annotation.OptIn
import androidx.car.app.AppManager
import androidx.car.app.CarAppService
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.SurfaceCallback
import androidx.car.app.SurfaceContainer
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.NavigationTemplate
import androidx.car.app.validation.HostValidator
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.example.R
import com.example.data.prefs.PreferencesRepository
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class CarVideoService : CarAppService() {
  override fun createHostValidator(): HostValidator {
    if (PreferencesRepository(applicationContext).current.carHostAllowAny) {
      return HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
    }
    return HostValidator.Builder(applicationContext)
      .addAllowedHosts(androidx.car.app.R.array.hosts_allowlist_sample)
      .build()
  }

  override fun onCreateSession(): Session = CarVideoSession()
}

@OptIn(UnstableApi::class)
class CarVideoSession : Session() {
  override fun onCreateScreen(intent: Intent): Screen = CarVideoScreen(carContext)
}

@OptIn(UnstableApi::class)
class CarVideoScreen(
  carContext: CarContext,
) : Screen(carContext) {
  private val prefsRepo = PreferencesRepository(carContext)
  // The media session owns car audio; this player only renders video on the surface.
  private val player = ExoPlayer.Builder(carContext)
    .setAudioAttributes(
      AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).build(),
      false,
    )
    .build()
    .apply { volume = 0f }
  private var videoUrl: String? = CarPlaybackSource.url.value
  private var loadedUrl: String? = null
  private var surface: Surface? = null
  private var surfaceWidth = 0
  private var surfaceHeight = 0
  private var lastGuarded: Boolean? = null

  init {
    DrivingGuard.start(carContext)
    lifecycle.addObserver(object : LifecycleEventObserver {
      override fun onStateChanged(source: LifecycleOwner, event: Lifecycle.Event) {
        if (event == Lifecycle.Event.ON_DESTROY) player.release()
      }
    })
    carContext.getCarService(AppManager::class.java).setSurfaceCallback(object : SurfaceCallback {
      override fun onSurfaceAvailable(container: SurfaceContainer) {
        surface = container.surface
        surfaceWidth = container.width
        surfaceHeight = container.height
        lastGuarded = null
        applyGuard(currentGuard())
      }

      override fun onSurfaceDestroyed(container: SurfaceContainer) {
        player.clearVideoSurface()
        surface?.release()
        surface = null
        lastGuarded = null
      }
    })
    lifecycleScope.launch {
      DrivingGuard.speedMetersPerSecond.collect { applyGuard(currentGuard()) }
    }
    lifecycleScope.launch {
      CarPlaybackSource.url.collect { url ->
        videoUrl = url
        lastGuarded = null
        applyGuard(currentGuard())
      }
    }
  }

  private fun currentGuard(): Boolean {
    val prefs = prefsRepo.current
    return VideoMotionGuard.isGuarded(
      DrivingGuard.currentSpeedMetersPerSecond(),
      prefs.videoInMotion,
      prefs.videoMotionThresholdKmh,
    )
  }

  private fun applyGuard(guarded: Boolean) {
    if (lastGuarded == guarded) return
    lastGuarded = guarded
    val target = surface
    if (guarded) {
      player.pause()
      player.clearVideoSurface()
      if (target != null) drawGuard(target)
    } else {
      if (target != null) player.setVideoSurface(target)
      if (videoUrl != null) {
        if (loadedUrl != videoUrl) {
          loadedUrl = videoUrl
          player.setMediaItem(MediaItem.Builder().setUri(Uri.parse(videoUrl)).build())
          player.prepare()
        }
        player.playWhenReady = true
      }
    }
  }

  override fun onGetTemplate(): Template = NavigationTemplate.Builder()
    .setActionStrip(
      ActionStrip.Builder()
        .addAction(Action.Builder().setTitle(carContext.getString(R.string.app_name)).build())
        .build(),
    )
    .build()

  private fun drawGuard(target: Surface) {
    val canvas: Canvas = target.lockCanvas(null) ?: return
    try {
      canvas.drawColor(Color.BLACK)
      val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        textSize = maxOf(28f, minOf(surfaceWidth, surfaceHeight) / 16f)
        isFakeBoldText = true
      }
      val lines = carContext.getString(R.string.video_disabled_while_driving).split("\n")
      val step = paint.textSize * 1.35f
      var y = (surfaceHeight - (lines.size - 1) * step) / 2f
      for (line in lines) {
        canvas.drawText(line, surfaceWidth / 2f, y, paint)
        y += step
      }
    } finally {
      target.unlockCanvasAndPost(canvas)
    }
  }
}
