package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalTvPalette
import com.example.ui.theme.tvDpadActivate
import com.example.ui.theme.tvFocusRing

/**
 * Stremio-style skip intro overlay: rounded pill with the skip icon + localized label
 * ("Skip Intro" / "Skip Outro") and a round dismiss button, placed bottom-end above the OSD.
 */
@Composable
fun StremioSkipIntroControl(
  label: String,
  dismissLabel: String,
  onSkip: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTvPalette.current
  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    var skipFocused by remember { mutableStateOf(false) }
    Row(
      modifier = Modifier
        .clip(RoundedCornerShape(24.dp))
        .background(if (skipFocused) palette.accent else Color.Black.copy(alpha = 0.72f))
        .border(
          1.dp,
          Color.White.copy(alpha = if (skipFocused) 0.95f else 0.22f),
          RoundedCornerShape(24.dp),
        )
        .tvDpadActivate(skipFocused, onSkip)
        .tvFocusRing(skipFocused, 24.dp)
        .onFocusChanged { skipFocused = it.isFocused }
        .focusable()
        .clickable(onClick = onSkip)
        .semantics {
          role = Role.Button
          contentDescription = label
        }
        .testTag("skip_intro_button")
        .padding(horizontal = 18.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Default.SkipNext,
        contentDescription = null,
        tint = if (skipFocused) palette.onAccent else Color.White,
        modifier = Modifier.size(22.dp),
      )
      Text(
        text = label,
        color = if (skipFocused) palette.onAccent else Color.White,
        style = MaterialTheme.typography.titleSmall,
        maxLines = 1,
      )
    }
    var closeFocused by remember { mutableStateOf(false) }
    Box(
      modifier = Modifier
        .size(42.dp)
        .clip(RoundedCornerShape(21.dp))
        .background(if (closeFocused) palette.accent else Color.Black.copy(alpha = 0.72f))
        .border(
          1.dp,
          Color.White.copy(alpha = if (closeFocused) 0.95f else 0.22f),
          RoundedCornerShape(21.dp),
        )
        .tvDpadActivate(closeFocused, onDismiss)
        .tvFocusRing(closeFocused, 21.dp)
        .onFocusChanged { closeFocused = it.isFocused }
        .focusable()
        .clickable(onClick = onDismiss)
        .semantics {
          role = Role.Button
          contentDescription = dismissLabel
        }
        .testTag("skip_intro_dismiss"),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Default.Close,
        contentDescription = dismissLabel,
        tint = if (closeFocused) palette.onAccent else Color.White,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}
