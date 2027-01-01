package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.db.ReminderEntity
import com.example.data.prefs.PinInputMethod
import com.example.ui.MainSection
import com.example.ui.PendingPinAction
import com.example.ui.PinDialogMode
import com.example.ui.theme.LocalTvPalette
import com.example.ui.theme.tvDpadActivate
import com.example.ui.theme.tvFocusRing
import com.example.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import com.example.ui.trackTextInput

@Composable
fun TvNavigationRail(
  currentSection: MainSection,
  isSettingsOpen: Boolean,
  isExpanded: Boolean,
  onToggleExpand: () -> Unit,
  onSelectSection: (MainSection) -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTvPalette.current
  Box(modifier = modifier.fillMaxHeight()) {
    val compact = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 480
    Column(
      modifier = Modifier
        .fillMaxHeight()
        .width(if (isExpanded) 216.dp else 64.dp)
        .background(palette.panelBg)
        .then(if (rememberReducedMotion()) Modifier else Modifier.animateContentSize())
        .padding(vertical = if (compact) 6.dp else 12.dp, horizontal = 8.dp),
      verticalArrangement = if (compact) Arrangement.Top else Arrangement.SpaceBetween,
    ) {
    Column(
      modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      // Brand monogram ("tv" / "tivimate") matching runtime observation
      var brandFocused by remember { mutableStateOf(false) }
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .clip(RoundedCornerShape(8.dp))
          .background(if (brandFocused) palette.focusHighlight else Color.Transparent)
          .tvDpadActivate(brandFocused, onToggleExpand)
          .tvFocusRing(brandFocused)
          .onFocusChanged { brandFocused = it.isFocused }
          .focusable()
          .clickable { onToggleExpand() }
          .semantics { role = Role.Button }
          .padding(horizontal = 8.dp, vertical = if (compact) 4.dp else 8.dp)
          .testTag("nav_brand_toggle"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (isExpanded) Arrangement.SpaceBetween else Arrangement.Center,
      ) {
        if (isExpanded) {
          Text(
            text = buildAnnotatedString {
              withStyle(SpanStyle(color = palette.logoBlue, fontWeight = FontWeight.Bold)) { append("open") }
              withStyle(SpanStyle(color = palette.brandLight, fontWeight = FontWeight.SemiBold)) { append("TiVi") }
            },
            fontSize = if (compact) 16.sp else 20.sp,
          )
          Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = stringResource(R.string.nav_collapse),
            tint = if (brandFocused) palette.selectedItemText else palette.textSecondary,
          )
        } else {
          Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = stringResource(R.string.app_name),
            modifier = Modifier.size(if (compact) 26.dp else 32.dp),
            contentScale = ContentScale.Fit,
          )
        }
      }

      Spacer(Modifier.height(6.dp))

      NavRailItem(
        icon = Icons.Default.Search,
        label = stringResource(R.string.nav_search),
        selected = !isSettingsOpen && currentSection == MainSection.SEARCH,
        expanded = isExpanded,
        compact = compact,
        tag ="nav_search",
        onClick = { onSelectSection(MainSection.SEARCH) },
      )
      NavRailItem(
        icon = Icons.Default.LiveTv,
        label = stringResource(R.string.nav_tv),
        selected = !isSettingsOpen && currentSection == MainSection.TV,
        expanded = isExpanded,
        compact = compact,
        tag ="nav_tv",
        onClick = { onSelectSection(MainSection.TV) },
      )
      NavRailItem(
        icon = Icons.Default.PlayArrow,
        label = stringResource(R.string.nav_mihogar),
        selected = !isSettingsOpen && currentSection == MainSection.MIHOGAR,
        expanded = isExpanded,
        compact = compact,
        tag = "nav_mihogar",
        onClick = { onSelectSection(MainSection.MIHOGAR) },
      )
      NavRailItem(
        icon = Icons.Default.Star,
        label = stringResource(R.string.nav_vodxugar),
        selected = !isSettingsOpen && currentSection == MainSection.VODXUGAR,
        expanded = isExpanded,
        compact = compact,
        tag = "nav_vodxugar",
        onClick = { onSelectSection(MainSection.VODXUGAR) },
      )
      NavRailItem(
        icon = Icons.Default.Tv,
        label = stringResource(R.string.nav_seriesxugar),
        selected = !isSettingsOpen && currentSection == MainSection.SERIESXUGAR,
        expanded = isExpanded,
        compact = compact,
        tag = "nav_seriesxugar",
        onClick = { onSelectSection(MainSection.SERIESXUGAR) },
      )
      NavRailItem(
        icon = Icons.Default.Download,
        label = stringResource(R.string.nav_strorrent),
        selected = !isSettingsOpen && currentSection == MainSection.STRORRENT,
        expanded = isExpanded,
        compact = compact,
        tag = "nav_strorrent",
        onClick = { onSelectSection(MainSection.STRORRENT) },
      )
      NavRailItem(
        icon = Icons.Default.Movie,
        label = stringResource(R.string.nav_movies),
        selected = !isSettingsOpen && currentSection == MainSection.MOVIES,
        expanded = isExpanded,
        compact = compact,
        tag ="nav_movies",
        onClick = { onSelectSection(MainSection.MOVIES) },
      )
      NavRailItem(
        icon = Icons.Default.VideoLibrary,
        label = stringResource(R.string.nav_shows),
        selected = !isSettingsOpen && currentSection == MainSection.SHOWS,
        expanded = isExpanded,
        compact = compact,
        tag ="nav_shows",
        onClick = { onSelectSection(MainSection.SHOWS) },
      )
      NavRailItem(
        icon = Icons.Default.Animation,
        label = stringResource(R.string.nav_anime),
        selected = !isSettingsOpen && currentSection == MainSection.ANIME,
        expanded = isExpanded,
        compact = compact,
        tag = "nav_anime",
        onClick = { onSelectSection(MainSection.ANIME) },
      )
      NavRailItem(
        icon = Icons.Default.FiberManualRecord,
        label = stringResource(R.string.nav_recordings),
        selected = !isSettingsOpen && currentSection == MainSection.RECORDINGS,
        expanded = isExpanded,
        compact = compact,
        tag ="nav_recordings",
        onClick = { onSelectSection(MainSection.RECORDINGS) },
      )
      NavRailItem(
        icon = Icons.Default.Bookmark,
        label = stringResource(R.string.nav_my_list),
        selected = !isSettingsOpen && currentSection == MainSection.MY_LIST,
        expanded = isExpanded,
        compact = compact,
        tag ="nav_my_list",
        onClick = { onSelectSection(MainSection.MY_LIST) },
      )
    }

    Column {
      if (!isExpanded) {
        var arrowFocused by remember { mutableStateOf(false) }
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .background(if (arrowFocused) palette.focusHighlight else Color.Transparent)
            .tvDpadActivate(arrowFocused, onToggleExpand)
            .tvFocusRing(arrowFocused)
            .onFocusChanged { arrowFocused = it.isFocused }
            .focusable()
            .clickable { onToggleExpand() }
            .semantics { role = Role.Button }
            .testTag("nav_expand_arrow"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = stringResource(R.string.nav_expand),
            tint = if (arrowFocused) palette.selectedItemText else palette.textSecondary,
          )
        }
      }
      NavRailItem(
        icon = Icons.Default.Settings,
        label = stringResource(R.string.nav_settings),
        selected = isSettingsOpen,
        expanded = isExpanded,
        compact = compact,
        tag ="nav_settings",
        onClick = onOpenSettings,
      )
    }
    }
  }
}

@Composable
private fun NavRailItem(
  icon: ImageVector,
  label: String,
  selected: Boolean,
  expanded: Boolean,
  compact: Boolean,
  tag: String,
  onClick: () -> Unit,
) {
  val palette = LocalTvPalette.current
  var isFocused by remember { mutableStateOf(false) }
  val bg = if (isFocused) palette.focusHighlight else if (selected) palette.selectedItemBg else Color.Transparent
  val fg = if (isFocused || selected) palette.selectedItemText else palette.textSecondary

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(8.dp))
      .background(bg)
      .tvDpadActivate(isFocused, onClick)
      .tvFocusRing(isFocused)
      .onFocusChanged { isFocused = it.isFocused }
      .focusable()
      .clickable { onClick() }
      .padding(horizontal = if (expanded) 12.dp else 0.dp, vertical = if (compact) 4.dp else 10.dp)
      .testTag(tag),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = if (expanded) Arrangement.Start else Arrangement.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = fg,
      modifier = Modifier.size(if (compact) 20.dp else 22.dp),
    )
    if (expanded) {
      Spacer(Modifier.width(12.dp))
      Text(
        text = label,
        color = fg,
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

/** Active settings search term; rows filtered out when it does not match their label. */
val LocalSettingsSearch = androidx.compose.runtime.staticCompositionLocalOf { "" }

@Composable
fun TvSelectableRow(
  title: String,
  subtitle: String? = null,
  valueText: String? = null,
  leadingIcon: ImageVector? = null,
  selected: Boolean = false,
  modifier: Modifier = Modifier,
  tag: String,
  onClick: () -> Unit,
) {
  val query = LocalSettingsSearch.current
  if (query.isNotBlank() &&
    !title.contains(query, ignoreCase = true) &&
    !subtitle.orEmpty().contains(query, ignoreCase = true) &&
    !valueText.orEmpty().contains(query, ignoreCase = true)
  ) return
  val palette = LocalTvPalette.current
  var focused by remember { mutableStateOf(false) }
  val highlighted = selected || focused
  val bg = if (focused) palette.focusHighlight else if (selected) palette.selectedItemBg else Color.Transparent
  val primaryText = if (highlighted) palette.selectedItemText else palette.textPrimary
  val secondaryText = if (highlighted) palette.selectedItemText.copy(alpha = 0.72f) else palette.textSecondary

  Row(
    modifier = modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(6.dp))
      .background(bg)
      .then(if (focused) Modifier.border(3.dp, palette.focusRing, RoundedCornerShape(6.dp)) else Modifier)
      .onPreviewKeyEvent { event ->
        val native = event.nativeKeyEvent
        if (focused && native.keyCode in setOf(
            android.view.KeyEvent.KEYCODE_DPAD_CENTER,
            android.view.KeyEvent.KEYCODE_ENTER,
            android.view.KeyEvent.KEYCODE_NUMPAD_ENTER,
          )
        ) {
          if (native.action == android.view.KeyEvent.ACTION_DOWN && native.repeatCount == 0) onClick()
          // Consume KeyUp too, otherwise clickable() fires onClick a second time.
          true
        } else false
      }
      .onFocusChanged { focused = it.isFocused }
      .focusable()
      .clickable { onClick() }
      .padding(horizontal = 16.dp, vertical = 12.dp)
      .testTag(tag),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (leadingIcon != null) {
      Icon(
        imageVector = leadingIcon,
        contentDescription = null,
        tint = if (highlighted) palette.selectedItemText else palette.textSecondary,
        modifier = Modifier.size(20.dp),
      )
      Spacer(Modifier.width(14.dp))
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        color = primaryText,
        style = MaterialTheme.typography.bodyLarge,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          color = secondaryText,
          style = MaterialTheme.typography.bodySmall,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    if (!valueText.isNullOrBlank()) {
      Spacer(Modifier.width(12.dp))
      Text(
        text = valueText,
        color = if (highlighted) palette.selectedItemText else palette.accentLight,
        style = MaterialTheme.typography.bodyMedium,
      )
    }
  }
}

@Composable
fun TvSwitchRow(
  title: String,
  subtitle: String? = null,
  checked: Boolean,
  modifier: Modifier = Modifier,
  tag: String,
  onCheckedChange: (Boolean) -> Unit,
) {
  val query = LocalSettingsSearch.current
  if (query.isNotBlank() &&
    !title.contains(query, ignoreCase = true) &&
    !subtitle.orEmpty().contains(query, ignoreCase = true)
  ) return
  val palette = LocalTvPalette.current
  var focused by remember { mutableStateOf(false) }
  val bg = if (focused) palette.focusHighlight else Color.Transparent
  val primaryText = if (focused) palette.selectedItemText else palette.textPrimary
  val secondaryText = if (focused) palette.selectedItemText.copy(alpha = 0.72f) else palette.textSecondary

  Row(
    modifier = modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(6.dp))
      .background(bg)
      .then(if (focused) Modifier.border(3.dp, palette.focusRing, RoundedCornerShape(6.dp)) else Modifier)
      .onPreviewKeyEvent { event ->
        val native = event.nativeKeyEvent
        if (focused && native.keyCode in setOf(
            android.view.KeyEvent.KEYCODE_DPAD_CENTER,
            android.view.KeyEvent.KEYCODE_ENTER,
            android.view.KeyEvent.KEYCODE_NUMPAD_ENTER,
          )
        ) {
          if (native.action == android.view.KeyEvent.ACTION_DOWN && native.repeatCount == 0) {
            onCheckedChange(!checked)
          }
          // Consume KeyUp too, otherwise toggleable() toggles back and the switch appears stuck.
          true
        } else false
      }
      .onFocusChanged { focused = it.isFocused }
      .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
      .semantics { stateDescription = if (checked) "On" else "Off" }
      .padding(horizontal = 16.dp, vertical = 10.dp)
      .testTag(tag),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(text = title, color = primaryText, style = MaterialTheme.typography.bodyLarge)
      if (!subtitle.isNullOrBlank()) {
        Text(text = subtitle, color = secondaryText, style = MaterialTheme.typography.bodySmall)
      }
    }
    Spacer(Modifier.width(12.dp))
    Switch(
      checked = checked,
      onCheckedChange = null,
      modifier = Modifier.clearAndSetSemantics {},
      colors = SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = palette.accent,
        uncheckedThumbColor = Color(0xFFBDBDBD),
        uncheckedTrackColor = palette.toggleOff,
      ),
    )
  }
}

@Composable
fun TermsOfUseDialog(
  onAccept: () -> Unit,
  onDecline: () -> Unit,
) {
  val palette = LocalTvPalette.current
  Dialog(onDismissRequest = {}) {
    Card(
      modifier = Modifier.widthIn(max = 520.dp),
      colors = CardDefaults.cardColors(containerColor = palette.panelBg),
      shape = RoundedCornerShape(12.dp),
    ) {
      Column(
        modifier = Modifier
          .padding(24.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Icon(Icons.Default.Tv, contentDescription = null, tint = palette.accent)
          Text(
            text = stringResource(R.string.terms_title),
            style = MaterialTheme.typography.titleLarge,
            color = palette.textPrimary,
          )
        }
        HorizontalDivider(color = palette.dividerStrong)
        Text(
          text = stringResource(R.string.terms_body),
          style = MaterialTheme.typography.bodyMedium,
          color = palette.textSecondary,
        )
        Text(
          text = stringResource(R.string.terms_confirm),
          style = MaterialTheme.typography.bodySmall,
          color = palette.textPrimary,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TextButton(
            onClick = onDecline,
            modifier = Modifier.testTag("terms_decline_button"),
          ) {
            Text(stringResource(R.string.decline_and_exit), color = palette.textSecondary)
          }
          Spacer(Modifier.width(8.dp))
          Button(
            onClick = onAccept,
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
            modifier = Modifier.testTag("terms_accept_button"),
          ) {
            Text(stringResource(R.string.accept), color = Color.White)
          }
        }
      }
    }
  }
}

@Composable
fun PinPromptDialog(
  title: String,
  mode: PinDialogMode,
  inputMethod: PinInputMethod,
  pendingAction: PendingPinAction,
  errorMessage: String?,
  onSubmit: (String, PinDialogMode, PendingPinAction) -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalTvPalette.current
  var digits by remember { mutableStateOf(listOf(0, 0, 0, 0)) }
  var typedPin by remember { mutableStateOf("") }

  Dialog(onDismissRequest = onDismiss) {
    Card(
      modifier = Modifier.widthIn(max = 420.dp),
      colors = CardDefaults.cardColors(containerColor = palette.panelBg),
      shape = RoundedCornerShape(12.dp),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)

        if (inputMethod == PinInputMethod.PICKER) {
          Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            digits.forEachIndexed { idx, value ->
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                OutlinedButton(
                  onClick = {
                    val copy = digits.toMutableList()
                    copy[idx] = (value + 1) % 10
                    digits = copy
                  },
                  modifier = Modifier.testTag("pin_up_$idx"),
                ) {
                  Text("+", color = palette.textPrimary)
                }
                Text(
                  text = value.toString(),
                  style = MaterialTheme.typography.headlineMedium,
                  color = palette.accentLight,
                  modifier = Modifier.padding(vertical = 8.dp),
                )
                OutlinedButton(
                  onClick = {
                    val copy = digits.toMutableList()
                    copy[idx] = (value + 9) % 10
                    digits = copy
                  },
                  modifier = Modifier.testTag("pin_down_$idx"),
                ) {
                  Text("-", color = palette.textPrimary)
                }
              }
            }
          }
        } else {
          OutlinedTextField(
            value = typedPin,
            onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) typedPin = it },
            label = { Text(stringResource(R.string.enter_pin)) },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("pin_text_input").trackTextInput(),
          )
        }

        if (!errorMessage.isNullOrBlank()) {
          Text(errorMessage, color = palette.danger, style = MaterialTheme.typography.bodySmall)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(onClick = onDismiss, modifier = Modifier.testTag("pin_cancel_button")) {
            Text(stringResource(R.string.cancel), color = palette.textSecondary)
          }
          Spacer(Modifier.width(8.dp))
          Button(
            onClick = {
              val pin = if (inputMethod == PinInputMethod.PICKER) digits.joinToString("") else typedPin
              onSubmit(pin, mode, pendingAction)
            },
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
            modifier = Modifier.testTag("pin_confirm_button"),
          ) {
            Text(stringResource(R.string.ok), color = Color.White)
          }
        }
      }
    }
  }
}

@Composable
fun ReminderOverlayPopup(
  reminder: ReminderEntity,
  timeoutSec: Int,
  onWatch: () -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalTvPalette.current
  var remaining by remember(reminder.id) { mutableIntStateOf(timeoutSec.coerceAtLeast(5)) }
  LaunchedEffect(reminder.id) {
    while (remaining > 0) {
      delay(1_000L)
      remaining -= 1
    }
    onDismiss()
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .padding(24.dp),
    contentAlignment = Alignment.TopEnd,
  ) {
    Card(
      modifier = Modifier.widthIn(max = 380.dp),
      colors = CardDefaults.cardColors(containerColor = palette.panelHeaderBg),
      elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "${reminder.channelNumber}. ${reminder.channelName}",
          color = palette.accentLight,
          style = MaterialTheme.typography.labelLarge,
        )
        Text(
          text = reminder.programTitle,
          color = palette.textPrimary,
          style = MaterialTheme.typography.titleMedium,
        )
        if (reminder.programDesc.isNotBlank()) {
          Text(
            text = reminder.programDesc,
            color = palette.textSecondary,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("${remaining}s", color = palette.textSecondary, style = MaterialTheme.typography.labelSmall)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("reminder_dismiss_button")) {
              Text(stringResource(R.string.close), color = palette.textSecondary)
            }
            Button(
              onClick = onWatch,
              colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
              modifier = Modifier.testTag("reminder_watch_button"),
            ) {
              Text(stringResource(R.string.watch), color = Color.White)
            }
          }
        }
      }
    }
  }
}
