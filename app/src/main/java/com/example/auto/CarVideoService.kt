package com.example.auto

import android.content.Intent
import android.net.Uri
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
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
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.example.R
import com.example.data.prefs.PreferencesRepository

const val EXTRA_VIDEO_URL = "tiviplayer.car.video_url"

@OptIn(UnstableApi::class)
class CarVideoService : CarAppService() {
  override fun createHostValidator(): HostValidator = HostValidator.ALLOW_ALL_HOSTS_VALIDATOR

  override fun onCreateSession(): Session = CarVideoSession()
}

@OptIn(UnstableApi::class)
class CarVideoSession : Session() {
  override fun onCreateScreen(intent: Intent): Screen = CarVideoScreen(carContext, intent.getStringExtra(EXTRA_VIDEO_URL))
}

@OptIn(UnstableApi::class)
class CarVideoScreen(
  carContext: CarContext,
  private val videoUrl: String?,
) : Screen(carContext) {
  private val prefsRepo = PreferencesRepository(carContext)
  private val player = ExoPlayer.Builder(carContext).build()
  private var surface: Surface? = null

  init {
    lifecycle.addObserver(object : LifecycleEventObserver {
      override fun onStateChanged(source: LifecycleOwner, event: Lifecycle.Event) {
        if (event == Lifecycle.Event.ON_DESTROY) player.release()
      }
    })
    carContext.getCarService(AppManager::class.java).setSurfaceCallback(object : SurfaceCallback {
      override fun onSurfaceAvailable(container: SurfaceContainer) {
        surface = container.surface
        if (DrivingGuard.isGuarded(prefsRepo.current)) {
          player.clearVideoSurface()
          surface?.let { drawGuard(it, container) }
        } else {
          surface?.let { player.setVideoSurface(it) }
          if (videoUrl != null && player.currentMediaItem == null) {
            player.setMediaItem(MediaItem.Builder().setUri(Uri.parse(videoUrl)).build())
            player.prepare()
            player.playWhenReady = true
          }
        }
      }

      override fun onSurfaceDestroyed(container: SurfaceContainer) {
        player.clearVideoSurface()
        surface?.release()
        surface = null
      }
    })
  }

  override fun onGetTemplate(): Template = NavigationTemplate.Builder()
    .setActionStrip(
      ActionStrip.Builder()
        .addAction(Action.Builder().setTitle(carContext.getString(R.string.app_name)).build())
        .build(),
    )
    .build()

  private fun drawGuard(target: Surface, container: SurfaceContainer) {
    val canvas: Canvas = target.lockCanvas(null) ?: return
    try {
      canvas.drawColor(Color.BLACK)
      val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        textSize = maxOf(28f, minOf(container.width, container.height) / 16f)
        isFakeBoldText = true
      }
      val lines = carContext.getString(R.string.video_disabled_while_driving).split("\n")
      val step = paint.textSize * 1.35f
      var y = (container.height - (lines.size - 1) * step) / 2f
      for (line in lines) {
        canvas.drawText(line, container.width / 2f, y, paint)
        y += step
      }
    } finally {
      target.unlockCanvasAndPost(canvas)
    }
  }

}
