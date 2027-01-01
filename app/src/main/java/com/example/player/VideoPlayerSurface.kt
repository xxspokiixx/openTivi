package com.example.player

import android.view.SurfaceView
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.prefs.AppPreferences
import com.example.data.prefs.DisplayMode
import com.example.data.prefs.PlayerEngine
import com.example.ui.theme.LocalTvPalette

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerSurface(
  player: Player?,
  displayMode: DisplayMode,
  isBuffering: Boolean,
  errorMessage: String?,
  showBlackScreen: Boolean,
  clockText: String?,
  showClockOverlay: Boolean,
  modifier: Modifier = Modifier,
  engine: PlayerEngine = PlayerEngine.EXOPLAYER,
  mpvController: MpvRxController? = null,
  prefs: AppPreferences = AppPreferences(),
  onErrorBack: (() -> Unit)? = null,
  zOrderMediaOverlay: Boolean = false,
  showNoSignal: Boolean = false,
) {
  val palette = LocalTvPalette.current
  val aspectModifier = when (displayMode) {
    DisplayMode.RATIO_16_9 -> Modifier.aspectRatio(16f / 9f)
    DisplayMode.RATIO_4_3 -> Modifier.aspectRatio(4f / 3f)
    else -> Modifier.fillMaxSize()
  }

  Box(
    modifier = modifier.background(palette.videoBlack),
    contentAlignment = Alignment.Center,
  ) {
    if (engine == PlayerEngine.MPVRX && mpvController != null) {
      AndroidView(
        factory = { ctx ->
          SurfaceView(ctx).apply {
            keepScreenOn = true
            isFocusable = false
            isFocusableInTouchMode = false
            layoutParams = ViewGroup.LayoutParams(
              ViewGroup.LayoutParams.MATCH_PARENT,
              ViewGroup.LayoutParams.MATCH_PARENT,
            )
            // Multiview tiles need native surface z-ordering above sibling surface views.
            if (zOrderMediaOverlay) setZOrderMediaOverlay(true)
            mpvController.attachSurfaceView(this, prefs)
          }
        },
        update = {
          mpvController.updatePrefs(prefs)
        },
        modifier = aspectModifier,
      )
    } else if (player != null) {
      AndroidView(
        factory = { ctx ->
          PlayerView(ctx).apply {
            useController = false
            keepScreenOn = true
            isFocusable = false
            setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS)
            setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
            layoutParams = ViewGroup.LayoutParams(
              ViewGroup.LayoutParams.MATCH_PARENT,
              ViewGroup.LayoutParams.MATCH_PARENT,
            )
            this.player = player
            if (zOrderMediaOverlay) {
              (videoSurfaceView as? SurfaceView)?.setZOrderMediaOverlay(true)
            }
          }
        },
        update = { view ->
          if (view.player !== player) {
            view.player = player
          }
          view.resizeMode = when (displayMode) {
            DisplayMode.FULL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
            DisplayMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
          }
        },
        modifier = aspectModifier,
      )
    }

    if (showNoSignal) {
      Image(
        painter = painterResource(R.drawable.no_signal_4k),
        contentDescription = stringResource(R.string.no_signal),
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }

    if (!showNoSignal && showBlackScreen && isBuffering) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(palette.videoBlack),
      )
    }

    if (!showNoSignal && isBuffering) {
      Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CircularProgressIndicator(
          color = palette.accent,
          strokeWidth = 3.dp,
        )
        Text(stringResource(R.string.connecting), color = palette.textSecondary, style = MaterialTheme.typography.labelMedium)
      }
    }

    if (!showNoSignal && !errorMessage.isNullOrBlank()) {
      Box(
        modifier = Modifier
          .background(Color.Black.copy(alpha = 0.82f), RoundedCornerShape(8.dp))
          .padding(horizontal = 16.dp, vertical = 10.dp),
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(stringResource(R.string.playback_problem), color = Color.White, style = MaterialTheme.typography.titleSmall)
          Text(
            text = errorMessage,
            color = palette.danger,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.semantics {
              liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite
            },
          )
          Text(stringResource(R.string.try_another_stream), color = palette.textSecondary, style = MaterialTheme.typography.labelSmall)
          if (onErrorBack != null) {
            androidx.compose.material3.TextButton(onClick = onErrorBack) {
              Text(stringResource(R.string.back), color = Color.White)
            }
          }
        }
      }
    }

    if (showClockOverlay && !clockText.isNullOrBlank()) {
      Box(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(14.dp)
          .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
          .padding(horizontal = 10.dp, vertical = 4.dp),
      ) {
        Text(
          text = clockText,
          color = palette.textPrimary,
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}
