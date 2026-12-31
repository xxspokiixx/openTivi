package com.example.ui.theme

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp

enum class FormFactor { TV, PHONE, TABLET }

@Composable
fun rememberReducedMotion(): Boolean {
  val context = LocalContext.current
  val scale = remember(context) {
    runCatching {
      android.provider.Settings.Global.getFloat(
        context.contentResolver,
        android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
      )
    }.getOrDefault(1f)
  }
  return scale == 0f
}

@Composable
fun rememberFormFactor(): FormFactor {
  val config = LocalConfiguration.current
  val context = LocalContext.current
  val isTv = remember(context) {
    val mode = (context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager)?.currentModeType ?: 0
    (mode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_TELEVISION
  }
  return when {
    isTv -> FormFactor.TV
    config.smallestScreenWidthDp < 600 -> FormFactor.PHONE
    else -> FormFactor.TABLET
  }
}

@Composable
fun rememberCatalogColumns(): Int {
  val form = rememberFormFactor()
  val config = LocalConfiguration.current
  return when (form) {
    FormFactor.PHONE -> if (config.screenWidthDp < 600) 3 else 4
    FormFactor.TABLET -> if (config.screenWidthDp < 840) 4 else 5
    FormFactor.TV -> 5
  }
}

/** Canonical TV/phone/tablet focusable item: white 3dp ring, DPAD OK, 48dp target, semantics. */
@Composable
fun FocusableTvBox(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  selected: Boolean = false,
  description: String? = null,
  stateDescription: String? = null,
  tag: String? = null,
  content: @Composable () -> Unit,
) {
  val palette = LocalTvPalette.current
  var focused by remember { mutableStateOf(false) }
  Box(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .tvDpadActivate(focused, onClick)
      .tvFocusRing(focused)
      .then(if (selected) Modifier.border(2.dp, palette.accentLight, RoundedCornerShape(8.dp)) else Modifier)
      .onFocusChanged { focused = it.isFocused }
      .focusable()
      .clickable(onClick = onClick)
      .semantics {
        role = Role.Button
        this.selected = selected
        if (description != null) this.contentDescription = description
        if (stateDescription != null) this.stateDescription = stateDescription
      }
      .then(if (tag != null) Modifier.testTag(tag) else Modifier),
    contentAlignment = Alignment.Center,
  ) { content() }
}

@Composable
fun FocusableTvChip(
  selected: Boolean,
  label: String,
  tag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTvPalette.current
  var focused by remember { mutableStateOf(false) }
  Box(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(16.dp))
      .background(
        when {
          focused -> palette.focusHighlight
          selected -> palette.accent
          else -> palette.panelBg
        },
      )
      .tvDpadActivate(focused, onClick)
      .tvFocusRing(focused, 16.dp)
      .onFocusChanged { focused = it.isFocused }
      .focusable()
      .clickable(onClick = onClick)
      .semantics {
        role = Role.Button
        this.selected = selected
      }
      .padding(horizontal = 12.dp, vertical = 6.dp)
      .testTag(tag),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      label,
      color = when {
        focused -> palette.selectedItemText
        selected -> palette.onAccent
        else -> palette.textPrimary
      },
      style = MaterialTheme.typography.labelMedium,
      maxLines = 1,
    )
  }
}
