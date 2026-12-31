package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.LocalTvPalette
import com.example.ui.theme.tvDpadActivate
import com.example.ui.theme.tvFocusRing

/**
 * Stremio-style "up next" popup shown near the end of a Strorrent episode: blurred episode
 * thumbnail as background, show name, next episode label (S#E# • title) and Play / Close actions.
 */
@Composable
fun StrorrentUpNextCard(
  showName: String,
  episodeLabel: String,
  imageUrl: String,
  onPlay: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTvPalette.current
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = palette.panelBg,
    shadowElevation = 8.dp,
    modifier = modifier
      .width(300.dp)
      .height(150.dp)
      .testTag("strorrent_up_next_card"),
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      if (imageUrl.isNotBlank()) {
        AsyncImage(
          model = imageUrl,
          contentDescription = episodeLabel,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.horizontalGradient(
              listOf(Color.Black.copy(alpha = 0.88f), Color.Black.copy(alpha = 0.42f)),
            ),
          ),
      )
      Column(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text(
            text = showName,
            color = Color.White,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = episodeLabel,
            color = Color.White.copy(alpha = 0.82f),
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          UpNextActionButton(
            icon = Icons.Default.PlayArrow,
            label = stringResource(R.string.strorrent_up_next_play),
            tag = "strorrent_up_next_play",
            primary = true,
            onClick = onPlay,
          )
          UpNextActionButton(
            icon = Icons.Default.Close,
            label = stringResource(R.string.strorrent_up_next_close),
            tag = "strorrent_up_next_close",
            primary = false,
            onClick = onDismiss,
          )
        }
      }
    }
  }
}

@Composable
private fun UpNextActionButton(
  icon: ImageVector,
  label: String,
  tag: String,
  primary: Boolean,
  onClick: () -> Unit,
) {
  val palette = LocalTvPalette.current
  var focused by remember { mutableStateOf(false) }
  Box(
    modifier = Modifier
      .size(42.dp)
      .clip(RoundedCornerShape(21.dp))
      .background(
        when {
          focused -> palette.accent
          primary -> palette.accent
          else -> Color.Black.copy(alpha = 0.65f)
        },
      )
      .tvDpadActivate(focused, onClick)
      .tvFocusRing(focused, 21.dp)
      .onFocusChanged { focused = it.isFocused }
      .focusable()
      .clickable(onClick = onClick)
      .semantics {
        role = Role.Button
        contentDescription = label
      }
      .testTag(tag),
    contentAlignment = Alignment.Center,
  ) {
    Icon(icon, contentDescription = label, tint = if (focused || primary) palette.onAccent else Color.White, modifier = Modifier.size(22.dp))
  }
}
