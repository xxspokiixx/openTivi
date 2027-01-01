package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.zIndex
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.imageLoader
import com.example.BuildConfig
import com.example.R
import com.example.auto.VideoMotionGuard
import com.example.data.prefs.BufferSizeOption
import com.example.data.prefs.ChannelSortOrder
import com.example.data.prefs.DecoderMode
import com.example.data.prefs.PinInputMethod
import com.example.data.prefs.PreferencesRepository
import com.example.data.prefs.RemoteAction
import com.example.data.prefs.RemoteBindings
import com.example.data.prefs.RemoteContext
import com.example.data.prefs.RemoteKey
import com.example.data.prefs.RemoteKeys
import com.example.data.prefs.PinUnlockDuration
import com.example.data.prefs.PlayerEngine
import com.example.ui.ActiveOverlay
import com.example.ui.PendingPinAction
import com.example.ui.PinDialogMode
import com.example.ui.SettingsCategory
import com.example.ui.TvPlayerScreenState
import com.example.ui.TvPlayerViewModel
import com.example.ui.components.LocalSettingsSearch
import com.example.ui.components.MpvRxFiltersDialog
import com.example.ui.components.TermsOfUseDialog
import com.example.ui.components.ThemeColorPickerDialog
import com.example.ui.components.TvSelectableRow
import com.example.ui.components.TvSwitchRow
import kotlinx.coroutines.delay
import com.example.ui.theme.FormFactor
import com.example.ui.theme.LocalTvPalette
import com.example.ui.theme.rememberFormFactor
import com.example.ui.theme.tvFontSizeScale
import com.example.ui.trackTextInput
import kotlin.math.roundToInt

/** TV-friendly slider: D-pad Up/Down moves focus; Left/Right only adjust after OK enters edit mode. */
@Composable
internal fun TvSliderRow(
  label: String,
  valueText: String,
  value: Float,
  onValueChange: (Float) -> Unit,
  onCommit: () -> Unit,
  valueRange: ClosedFloatingPointRange<Float>,
  step: Float,
  steps: Int,
  tag: String,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTvPalette.current
  var focused by remember { mutableStateOf(false) }
  var editing by remember { mutableStateOf(false) }
  val okKeys = setOf(
    android.view.KeyEvent.KEYCODE_DPAD_CENTER,
    android.view.KeyEvent.KEYCODE_ENTER,
    android.view.KeyEvent.KEYCODE_NUMPAD_ENTER,
  )
  Column(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(6.dp))
      .background(if (focused) palette.focusHighlight else Color.Transparent)
      .then(
        if (focused || editing) {
          Modifier.border(
            3.dp,
            if (editing) palette.accent else palette.focusRing,
            RoundedCornerShape(6.dp),
          )
        } else Modifier,
      )
      .onPreviewKeyEvent { event ->
        val native = event.nativeKeyEvent
        val code = native.keyCode
        when {
          code in okKeys -> {
            if (focused) {
              if (native.action == android.view.KeyEvent.ACTION_DOWN && native.repeatCount == 0) {
                if (editing) {
                  editing = false
                  onCommit()
                } else {
                  editing = true
                }
              }
              true
            } else false
          }
          editing && code == android.view.KeyEvent.KEYCODE_DPAD_LEFT -> {
            if (native.action == android.view.KeyEvent.ACTION_DOWN) {
              onValueChange((value - step).coerceIn(valueRange.start, valueRange.endInclusive))
            }
            true
          }
          editing && code == android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> {
            if (native.action == android.view.KeyEvent.ACTION_DOWN) {
              onValueChange((value + step).coerceIn(valueRange.start, valueRange.endInclusive))
            }
            true
          }
          else -> false
        }
      }
      .onFocusChanged { state ->
        if (state.isFocused) {
          focused = true
        } else {
          if (focused) {
            focused = false
            if (editing) {
              editing = false
              onCommit()
            }
          }
        }
      }
      .focusable()
      .padding(horizontal = 16.dp, vertical = 8.dp)
      .testTag(tag),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
      Text(
        text = label,
        color = if (focused) palette.selectedItemText else palette.textPrimary,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.weight(1f),
      )
      Text(
        text = if (editing) "◀ $valueText ▶" else valueText,
        color = if (focused) palette.selectedItemText else palette.accentLight,
        style = MaterialTheme.typography.bodyMedium,
      )
    }
    Slider(
      value = value,
      onValueChange = onValueChange,
      onValueChangeFinished = onCommit,
      valueRange = valueRange,
      steps = steps,
      colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent),
      modifier = Modifier.fillMaxWidth().focusProperties { canFocus = false },
    )
  }
}

@Composable
fun SettingsDrawerOverlay(
  uiState: TvPlayerScreenState,
  viewModel: TvPlayerViewModel,
  onBackupData: () -> Unit,
  onRestoreData: () -> Unit,
  onPickRecordingsFolder: () -> Unit,
  onCheckForUpdates: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTvPalette.current
  val wideSettings = rememberFormFactor() != FormFactor.PHONE
  var settingsSearch by rememberSaveable { mutableStateOf("") }
  val category = uiState.session.settingsCategory
  // On TV/tablet the left rail already lists the categories, so ROOT shows the first category
  // content instead of repeating the same options in the right pane.
  val activeCategory = if (wideSettings && category == SettingsCategory.ROOT && settingsSearch.isBlank()) {
    SettingsCategory.GENERAL
  } else category
  val prefs = uiState.prefs
  val prefsRepo = viewModel.prefsRepo
  val context = LocalContext.current

  var showThemePicker by remember { mutableStateOf(false) }
  var showTermsViewer by remember { mutableStateOf(false) }
  var showMpvFilters by remember { mutableStateOf(false) }
  var showVideoInMotionDisclaimer by remember { mutableStateOf(false) }
  var showThresholdPicker by remember { mutableStateOf(false) }
  var showOverscanCalibration by remember { mutableStateOf(false) }
  var editStringDialog by remember { mutableStateOf<Triple<String, String, String>?>(null) } // key, label, current
  var showResetWatchTimeConfirm by remember { mutableStateOf(false) }
  var bindingContext by remember { mutableStateOf(RemoteContext.PLAYER) }
  var captureTarget by remember { mutableStateOf<Pair<RemoteKey, RemoteAction>?>(null) }
  var captureConflict by remember { mutableStateOf(false) }
  var captureUseScanCode by remember { mutableStateOf(false) }
  val debridPrefs = remember { context.getSharedPreferences("strorrent", android.content.Context.MODE_PRIVATE) }
  var debridKey by remember { mutableStateOf(debridPrefs.getString("realdebrid_key", "").orEmpty()) }
  val paneFocus = remember { FocusRequester() }
  val firstRowFocus = remember { FocusRequester() }
  val focusManager = LocalFocusManager.current
  LaunchedEffect(activeCategory) {
    delay(200)
    focusManager.clearFocus()
    runCatching { paneFocus.requestFocus() }
    delay(100)
    runCatching { firstRowFocus.requestFocus() }
  }
  var restoreSettingsFocus by remember { mutableStateOf(false) }
  LaunchedEffect(captureTarget) {
    if (captureTarget != null) {
      restoreSettingsFocus = true
    } else if (restoreSettingsFocus) {
      restoreSettingsFocus = false
      delay(120L)
      focusManager.clearFocus()
      runCatching { paneFocus.requestFocus() }
      runCatching { firstRowFocus.requestFocus() }
    }
  }

  BackHandler {
    if (category == SettingsCategory.ROOT || wideSettings) {
      viewModel.closeOverlay()
    } else {
      viewModel.navigateSettingsCategory(SettingsCategory.ROOT)
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color.Black.copy(alpha = 0.52f))
      .onPreviewKeyEvent { ev ->
        // Backspace on the remote acts as Back in settings unless a text field owns it.
        if (ev.type == KeyEventType.KeyDown &&
          ev.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_DEL &&
          captureTarget == null && !com.example.ui.TextInputTracker.isActive
        ) {
          viewModel.closeOverlay()
          true
        } else false
      }
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
      ) { viewModel.closeOverlay() },
    contentAlignment = Alignment.CenterEnd,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = if (wideSettings) 820.dp else 440.dp)
        .fillMaxWidth(0.9f)
        .fillMaxHeight()
        .background(palette.panelBg)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
        ) {},
    ) {
      // Header bar matching #333639 from runtime evidence
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(palette.panelHeaderBg)
          .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = {
            if (category == SettingsCategory.ROOT || wideSettings) viewModel.closeOverlay()
            else viewModel.navigateSettingsCategory(SettingsCategory.ROOT)
          },
          modifier = Modifier.testTag("settings_back_button").focusRequester(paneFocus),
        ) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back), tint = palette.textPrimary)
        }
        Spacer(Modifier.width(4.dp))
        Text(
          text = settingsCategoryTitle(activeCategory),
          style = MaterialTheme.typography.titleLarge,
          color = palette.textPrimary,
        )
      }
      HorizontalDivider(color = palette.dividerStrong)

      Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
        if (wideSettings) {
          LazyColumn(
            modifier = Modifier
              .width(200.dp)
              .fillMaxHeight()
              .background(palette.windowBg),
          ) {
            items(SettingsCategory.entries.filter { it != SettingsCategory.ROOT }, key = { it.name }) { cat ->
              TvSelectableRow(
                settingsCategoryTitle(cat),
                selected = activeCategory == cat,
                tag = "settings_nav_${cat.name}",
              ) { viewModel.navigateSettingsCategory(cat) }
            }
          }
          VerticalDivider(color = palette.dividerStrong)
        }
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
          OutlinedTextField(
            value = settingsSearch,
            onValueChange = { settingsSearch = it },
            placeholder = { Text(stringResource(R.string.search_settings)) },
            singleLine = true,
            trailingIcon = {
              if (settingsSearch.isNotEmpty()) {
                IconButton(onClick = { settingsSearch = "" }) {
                  Icon(Icons.Default.Close, contentDescription = stringResource(R.string.clear_search))
                }
              }
            },
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp)
              .testTag("settings_search").trackTextInput(),
          )
          CompositionLocalProvider(LocalSettingsSearch provides settingsSearch) {
            LazyColumn(modifier = Modifier.weight(1f).padding(vertical = 8.dp)) {
              val scope = this
              val cats = if (settingsSearch.isBlank()) listOf(activeCategory)
                else SettingsCategory.entries.filter { it != SettingsCategory.ROOT }
              for (cat in cats) {
                if (settingsSearch.isNotBlank()) {
                  scope.item(key = "cat_${cat.name}") {
                    Text(
                      settingsCategoryTitle(cat),
                      color = palette.accentLight,
                      style = MaterialTheme.typography.labelLarge,
                      modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                  }
                }
                when (cat) {
          SettingsCategory.ROOT -> {
            scope.item {
              TvSelectableRow(stringResource(R.string.settings_general), leadingIcon = Icons.Default.Settings, tag = "set_general", modifier = if (cat == activeCategory) Modifier.focusRequester(firstRowFocus) else Modifier) {
                viewModel.navigateSettingsCategory(SettingsCategory.GENERAL)
              }
              TvSelectableRow(stringResource(R.string.settings_playlists), valueText = "${uiState.playlists.size}", leadingIcon = Icons.AutoMirrored.Filled.PlaylistPlay, tag = "set_playlists") {
                viewModel.navigateSettingsCategory(SettingsCategory.PLAYLISTS)
              }
              TvSelectableRow(stringResource(R.string.settings_epg), valueText = "${uiState.epgSources.size}", leadingIcon = Icons.Default.CalendarMonth, tag = "set_epg") {
                viewModel.navigateSettingsCategory(SettingsCategory.EPG)
              }
              TvSelectableRow(stringResource(R.string.settings_appearance), leadingIcon = Icons.Default.Palette, tag = "set_appearance") {
                viewModel.navigateSettingsCategory(SettingsCategory.APPEARANCE)
              }
              TvSelectableRow(stringResource(R.string.settings_playback), leadingIcon = Icons.Default.PlayCircleOutline, tag = "set_playback") {
                viewModel.navigateSettingsCategory(SettingsCategory.PLAYBACK)
              }
              TvSelectableRow(stringResource(R.string.settings_remote_control), leadingIcon = Icons.Default.Gamepad, tag = "set_remote") {
                viewModel.navigateSettingsCategory(SettingsCategory.REMOTE_CONTROL)
              }
              TvSelectableRow(stringResource(R.string.settings_parental_controls), valueText = stringResource(if (prefs.parentalEnabled) R.string.state_on else R.string.state_off), leadingIcon = Icons.Default.Lock, tag = "set_parental") {
                viewModel.navigateSettingsCategory(SettingsCategory.PARENTAL_CONTROLS)
              }
              TvSelectableRow(stringResource(R.string.settings_other), leadingIcon = Icons.Default.Tune, tag = "set_other") {
                viewModel.navigateSettingsCategory(SettingsCategory.OTHER)
              }
              TvSelectableRow(stringResource(R.string.settings_about), leadingIcon = Icons.Default.Info, tag = "set_about") {
                viewModel.navigateSettingsCategory(SettingsCategory.ABOUT)
              }
            }
          }

          SettingsCategory.GENERAL -> {
            scope.item {
              TvSwitchRow(stringResource(R.string.turn_on_last_channel), checked = prefs.turnOnLastChannel, tag = "gen_last_ch", modifier = if (cat == activeCategory) Modifier.focusRequester(firstRowFocus) else Modifier) {
                prefsRepo.setBoolean("turnOnLastChannel", it)
              }
              TvSwitchRow(stringResource(R.string.switch_to_pip_on_home), checked = prefs.switchToPipOnHome, tag = "gen_pip") {
                prefsRepo.setBoolean("switchToPipOnHome", it)
              }
              TvSwitchRow(stringResource(R.string.confirm_exit_back), checked = prefs.confirmExitBySecondBack, tag = "gen_confirm_exit") {
                prefsRepo.setBoolean("confirmExitBySecondBack", it)
              }
              TvSelectableRow(
                title = stringResource(R.string.user_agent),
                valueText = prefs.userAgent.ifBlank { stringResource(R.string.not_set) },
                tag = "gen_ua",
              ) { editStringDialog = Triple("userAgent", context.getString(R.string.user_agent), prefs.userAgent) }
              TvSelectableRow(
                title = stringResource(R.string.udp_proxy),
                valueText = prefs.udpProxy.ifBlank { stringResource(R.string.not_set) },
                tag = "gen_udp",
              ) { editStringDialog = Triple("udpProxy", context.getString(R.string.udp_proxy), prefs.udpProxy) }
            }
          }

          SettingsCategory.PLAYLISTS -> {
            scope.item {
              TvSelectableRow(stringResource(R.string.add_playlist), leadingIcon = Icons.Default.Add, tag = "pl_add", modifier = if (cat == activeCategory) Modifier.focusRequester(firstRowFocus) else Modifier) {
                viewModel.openOverlay(ActiveOverlay.AddPlaylistWizard)
              }
              TvSelectableRow(
                stringResource(R.string.update_all_playlists),
                valueText = "${uiState.playlists.sumOf { it.channelCount }} ch • ${uiState.playlists.sumOf { it.movieCount }} movies • ${uiState.playlists.sumOf { it.seriesCount }} series",
                leadingIcon = Icons.Default.Refresh,
                tag = "pl_update_all",
              ) {
                viewModel.updateAllPlaylists()
              }
              HorizontalDivider(color = palette.dividerStrong, modifier = Modifier.padding(vertical = 6.dp))
            }
            if (settingsSearch.isBlank()) scope.items(uiState.playlists, key = { "pl_${it.id}" }) { pl ->
              Card(
                colors = CardDefaults.cardColors(containerColor = palette.panelHeaderBg),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(pl.name, color = palette.textPrimary, style = MaterialTheme.typography.titleSmall)
                    Text("${pl.playlistType} • ${pl.channelCount} ch • ${pl.movieCount} movies • ${pl.seriesCount} series", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
                  }
                  Row {
                    IconButton(onClick = { viewModel.updatePlaylist(pl) }, modifier = Modifier.testTag("pl_upd_${pl.id}")) {
                      Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.update_playlist), tint = palette.accentLight)
                    }
                    IconButton(onClick = { viewModel.deletePlaylist(pl.id) }, modifier = Modifier.testTag("pl_del_${pl.id}")) {
                      Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete_playlist), tint = palette.danger)
                    }
                  }
                }
              }
            }
          }

          SettingsCategory.EPG -> {
            scope.item {
              TvSelectableRow(stringResource(R.string.add_epg_source), leadingIcon = Icons.Default.Add, tag = "epg_add", modifier = if (cat == activeCategory) Modifier.focusRequester(firstRowFocus) else Modifier) {
                viewModel.openOverlay(ActiveOverlay.AddEpgSource)
              }
              TvSelectableRow(stringResource(R.string.update_epg), leadingIcon = Icons.Default.Refresh, tag = "epg_update") {
                viewModel.updateAllEpg()
              }
              TvSelectableRow(stringResource(R.string.clear_epg), leadingIcon = Icons.Default.Delete, tag = "epg_clear") {
                viewModel.clearAllEpg()
              }
              TvSelectableRow(
                title = stringResource(R.string.update_interval_hours),
                valueText = if (prefs.epgUpdateIntervalHours == 0) stringResource(R.string.none) else "${prefs.epgUpdateIntervalHours}h",
                tag = "epg_interval",
              ) {
                val options = listOf(0, 2, 4, 8, 12, 24)
                val next = options[(options.indexOf(prefs.epgUpdateIntervalHours) + 1) % options.size]
                viewModel.setEpgUpdateInterval(next)
              }
              TvSwitchRow(stringResource(R.string.store_program_descriptions), checked = prefs.shouldStoreProgramDescriptions, tag = "epg_desc") {
                prefsRepo.setBoolean("shouldStoreProgramDescriptions", it)
              }
              TvSwitchRow(stringResource(R.string.update_on_app_start), checked = prefs.shouldUpdateTvGuideOnAppStart, tag = "epg_start") {
                prefsRepo.setBoolean("shouldUpdateTvGuideOnAppStart", it)
              }
              HorizontalDivider(color = palette.dividerStrong, modifier = Modifier.padding(vertical = 6.dp))
            }
            if (settingsSearch.isBlank()) scope.items(uiState.epgSources, key = { "epg_${it.id}" }) { src ->
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(src.name, color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium)
                  Text(src.url, color = palette.textSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                }
                IconButton(onClick = { viewModel.deleteEpgSource(src.id) }) {
                  Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete), tint = palette.danger)
                }
              }
            }
          }

          SettingsCategory.APPEARANCE -> {
            scope.item {
              val languages = listOf("system" to R.string.language_system, "es" to R.string.language_es, "en" to R.string.language_en)
              val langIndex = languages.indexOfFirst { it.first == prefs.language }.coerceAtLeast(0)
              val activity = LocalContext.current as? android.app.Activity
              TvSelectableRow(
                stringResource(R.string.language_label),
                subtitle = stringResource(languages[langIndex].second),
                tag = "app_language",
                modifier = if (cat == activeCategory) Modifier.focusRequester(firstRowFocus) else Modifier,
              ) {
                prefsRepo.setString("language", languages[(langIndex + 1) % languages.size].first)
                activity?.recreate()
              }
              TvSelectableRow(stringResource(R.string.color_theme), valueText = "${prefs.colorBackgroundId}/${prefs.colorAccentId}", tag = "app_theme") {
                showThemePicker = true
              }
              val fontPct = (tvFontSizeScale(prefs.fontSize, prefs.fontScalePct) * 100).roundToInt()
              var fontDraft by remember(prefs.fontScalePct) { mutableStateOf(fontPct.toFloat()) }
              TvSliderRow(
                label = stringResource(R.string.font_size),
                valueText = "${fontDraft.roundToInt()}%",
                value = fontDraft,
                onValueChange = { fontDraft = it },
                onCommit = { prefsRepo.setInt("fontScalePct", fontDraft.roundToInt()) },
                valueRange = 75f..150f,
                step = 5f,
                steps = 14,
                tag = "app_font",
              )
              var transparencyDraft by remember { mutableStateOf(prefs.uiTransparencyPct.toFloat()) }
              TvSliderRow(
                label = stringResource(R.string.ui_transparency),
                valueText = "${transparencyDraft.roundToInt()}%",
                value = transparencyDraft,
                onValueChange = { transparencyDraft = it },
                onCommit = { prefsRepo.setInt("uiTransparencyPct", transparencyDraft.roundToInt()) },
                valueRange = 0f..75f,
                step = 5f,
                steps = 0,
                tag = "app_transparency",
              )
              TvSelectableRow(
                "Screen margins (overscan)",
                valueText = "${prefs.screenMarginsPerMille}‰",
                tag = "app_overscan",
              ) {
                val opts = listOf(0, 10, 20, 30, 40, 50)
                prefsRepo.setInt(PreferencesRepository.KEY_SCREEN_MARGINS,
                  opts[(opts.indexOf(prefs.screenMarginsPerMille) + 1) % opts.size])
              }
              TvSelectableRow("Screen margins calibration", tag = "app_overscan_cal") {
                showOverscanCalibration = true
              }
              TvSwitchRow(stringResource(R.string.show_channel_numbers), checked = prefs.showChannelNumbers, tag = "app_ch_num") {
                prefsRepo.setBoolean("showChannelNumbers", it)
              }
              TvSwitchRow(stringResource(R.string.show_channel_names), checked = prefs.showChannelNames, tag = "app_ch_name") {
                prefsRepo.setBoolean("showChannelNames", it)
              }
              TvSwitchRow(stringResource(R.string.two_line_channel_titles), checked = prefs.twoLineChannelTitles, tag = "app_2line_ch") {
                prefsRepo.setBoolean("twoLineChannelTitles", it)
              }
              TvSwitchRow(stringResource(R.string.two_line_program_titles), checked = prefs.twoLineProgramTitles, tag = "app_2line_pr") {
                prefsRepo.setBoolean("twoLineProgramTitles", it)
              }
              TvSwitchRow(stringResource(R.string.dim_past_programs), checked = prefs.dimPastProgramsInChannelsList, tag = "app_dim_past") {
                prefsRepo.setBoolean("dimPastProgramsInChannelsList", it)
              }
              TvSwitchRow(stringResource(R.string.highlight_current_channel), checked = prefs.highlightCurrentChannelInColor, tag = "app_hl_ch") {
                prefsRepo.setBoolean("highlightCurrentChannelInColor", it)
              }
              TvSwitchRow(stringResource(R.string.highlight_current_programs), checked = prefs.highlightCurrentPrograms, tag = "app_hl_pr") {
                prefsRepo.setBoolean("highlightCurrentPrograms", it)
              }
              TvSwitchRow(stringResource(R.string.show_clock_in_info_panel), checked = prefs.showClockInInfoPanel, tag = "app_clock") {
                prefsRepo.setBoolean("showClockInInfoPanel", it)
              }
              TvSwitchRow(stringResource(R.string.show_player_clock), checked = prefs.isPlayerClockEnabled, tag = "app_p_clock") {
                prefsRepo.setBoolean("isPlayerClockEnabled", it)
              }
              TvSwitchRow(stringResource(R.string.show_media_properties), checked = prefs.showMediaPropertiesInInfoPanel, tag = "app_media_props") {
                prefsRepo.setBoolean("showMediaPropertiesInInfoPanel", it)
              }
              TvSwitchRow("Show bitrate", checked = prefs.showBitrate, tag = "app_bitrate") {
                prefsRepo.setBoolean("showBitrate", it)
              }
              TvSwitchRow(stringResource(R.string.show_all_channels_category), checked = prefs.showAllChannels, tag = "app_all_ch") {
                prefsRepo.setBoolean("showAllChannels", it)
              }
              TvSwitchRow(stringResource(R.string.show_favorites_category), checked = prefs.showFavorites, tag = "app_favs") {
                prefsRepo.setBoolean("showFavorites", it)
              }
              TvSwitchRow(stringResource(R.string.show_favorite_channels_first), checked = prefs.showFavoriteChannelsFirst, tag = "app_fav_first") {
                prefsRepo.setBoolean("showFavoriteChannelsFirst", it)
              }
              TvSelectableRow(stringResource(R.string.clear_logos_cache), tag = "app_clear_logos") {
                context.imageLoader.memoryCache?.clear()
                viewModel.showStatus("Logos cache cleared")
              }
            }
          }

          SettingsCategory.PLAYBACK -> {
            scope.item {
              TvSelectableRow(
                title = stringResource(R.string.player_engine),
                subtitle = stringResource(R.string.player_engine_hint),
                valueText = stringResource(
                  when (prefs.playerEngine) {
                    PlayerEngine.MPVRX -> R.string.engine_mpvrx
                    PlayerEngine.JUSTPLAYER -> R.string.engine_justplayer
                    else -> R.string.engine_exoplayer
                  },
                ),
                tag = "pb_engine",
                modifier = if (cat == activeCategory) Modifier.focusRequester(firstRowFocus) else Modifier,
              ) {
                val next = when (prefs.playerEngine) {
                  PlayerEngine.EXOPLAYER -> PlayerEngine.MPVRX
                  PlayerEngine.MPVRX -> PlayerEngine.JUSTPLAYER
                  PlayerEngine.JUSTPLAYER -> PlayerEngine.EXOPLAYER
                }
                viewModel.setPlayerEngine(next)
              }
              TvSelectableRow(
                title = stringResource(R.string.mpvrx_filters),
                valueText = prefs.mpvPreset.name,
                leadingIcon = Icons.Default.Tune,
                tag = "pb_mpvrx_filters",
              ) {
                showMpvFilters = true
              }
              TvSelectableRow(stringResource(R.string.buffer_size), valueText = prefs.bufferSize.name, tag = "pb_buf") {
                val opts = BufferSizeOption.entries
                viewModel.setBufferSize(opts[(opts.indexOf(prefs.bufferSize) + 1) % opts.size])
              }
              TvSelectableRow(stringResource(R.string.audio_decoder), valueText = prefs.audioDecoder.name, tag = "pb_aud") {
                viewModel.setAudioDecoder(if (prefs.audioDecoder == DecoderMode.HARDWARE) DecoderMode.SOFTWARE else DecoderMode.HARDWARE)
              }
              TvSelectableRow(stringResource(R.string.video_decoder), valueText = prefs.videoDecoder.name, tag = "pb_vid") {
                viewModel.setVideoDecoder(if (prefs.videoDecoder == DecoderMode.HARDWARE) DecoderMode.SOFTWARE else DecoderMode.HARDWARE)
              }
              TvSwitchRow(
                "Local Timeshift",
                subtitle = "Live buffer with 10 s rewind guard",
                checked = prefs.isTimeshiftEnabled,
                tag = "pb_timeshift",
              ) {
                if (it && !com.example.player.TimeshiftController.hasEnoughSpace(
                    java.io.File(context.filesDir, "timeshift"),
                  )
                ) {
                  viewModel.showStatus("At least 1 GB free space is required for Timeshift")
                } else {
                  prefsRepo.setBoolean(PreferencesRepository.KEY_TIMESHIFT_ENABLED, it)
                }
              }
              TvSelectableRow(
                "Timeshift buffer size",
                valueText = "${prefs.timeshiftMaxCacheMb} MB",
                tag = "pb_timeshift_size",
              ) {
                val opts = listOf(128, 256, 512, 1024)
                prefsRepo.setInt(PreferencesRepository.KEY_TIMESHIFT_CACHE_MB,
                  opts[(opts.indexOf(prefs.timeshiftMaxCacheMb) + 1) % opts.size])
              }
              TvSwitchRow(stringResource(R.string.auto_frame_rate), checked = prefs.isAutoFrameRateEnabled, tag = "pb_afr") {
                prefsRepo.setBoolean("isAutoFrameRateEnabled", it)
              }
              TvSwitchRow(
                "Switch rate for 50/60 FPS only",
                checked = prefs.switchScreenRefreshRate,
                tag = "pb_afr_5060",
              ) {
                prefsRepo.setBoolean("switchScreenRefreshRate", it)
              }
              TvSwitchRow(stringResource(R.string.select_surround_default), checked = prefs.selectSurroundAudioTrackByDefault, tag = "pb_sur") {
                prefsRepo.setBoolean("selectSurroundAudioTrackByDefault", it)
              }
              TvSwitchRow(stringResource(R.string.audio_passthrough), checked = prefs.isAudioPassthroughEnabled, tag = "pb_pass") {
                prefsRepo.setBoolean("isAudioPassthroughEnabled", it)
              }
              TvSwitchRow(stringResource(R.string.tunneled_playback), checked = prefs.isTunneledPlaybackEnabled, tag = "pb_tun") {
                prefsRepo.setBoolean("isTunneledPlaybackEnabled", it)
              }
              TvSwitchRow(stringResource(R.string.use_external_player), checked = prefs.useExternalPlayer, tag = "pb_ext") {
                prefsRepo.setBoolean("useExternalPlayer", it)
              }
              TvSwitchRow(stringResource(R.string.autoplay_next_episode), checked = prefs.autoPlayNextEpisode, tag = "pb_next_ep") {
                prefsRepo.setBoolean("autoPlayNextEpisode", it)
              }
              TvSwitchRow(stringResource(R.string.video_in_motion), checked = prefs.videoInMotion, tag = "pb_video_motion") {
                if (it) showVideoInMotionDisclaimer = true else prefsRepo.setBoolean("videoInMotion", false)
              }
              TvSelectableRow(
                stringResource(R.string.video_motion_threshold),
                valueText = "${prefs.videoMotionThresholdKmh} km/h",
                tag = "pb_video_motion_threshold",
              ) {
                showThresholdPicker = true
              }
              TvSwitchRow(
                stringResource(R.string.car_host_allow_any),
                subtitle = stringResource(R.string.car_host_allow_any_hint),
                checked = prefs.carHostAllowAny,
                tag = "pb_car_host_any",
              ) {
                prefsRepo.setBoolean("carHostAllowAny", it)
              }
            }
          }

          SettingsCategory.REMOTE_CONTROL -> {
            scope.item {
              TvSwitchRow(stringResource(R.string.use_rw_ff_pause_catchup), checked = prefs.useRwFfPauseInCatchup, tag = "rc_rwff", modifier = if (cat == activeCategory) Modifier.focusRequester(firstRowFocus) else Modifier) {
                prefsRepo.setBoolean("useRwFfPauseInCatchup", it)
              }
              TvSwitchRow(stringResource(R.string.use_left_right_seeking), checked = prefs.useLeftRightForVideoSeeking, tag = "rc_lr") {
                prefsRepo.setBoolean("useLeftRightForVideoSeeking", it)
              }
              TvSwitchRow(stringResource(R.string.use_down_up_seeking), checked = prefs.useDownUpForVideoSeeking, tag = "rc_du") {
                prefsRepo.setBoolean("useDownUpForVideoSeeking", it)
              }
              TvSwitchRow(stringResource(R.string.use_back_quick_return), checked = prefs.useBackForQuickProgramsReturn, tag = "rc_back") {
                prefsRepo.setBoolean("useBackForQuickProgramsReturn", it)
              }
              TvSelectableRow(stringResource(R.string.skip_step_ff), valueText = "${prefs.skipStepFfSeconds}s", tag = "rc_ff_step") {
                val opts = listOf(10, 15, 30, 60, 120)
                prefsRepo.setInt("skipStepFfSeconds", opts[(opts.indexOf(prefs.skipStepFfSeconds) + 1) % opts.size])
              }
              TvSelectableRow(stringResource(R.string.skip_step_rw), valueText = "${prefs.skipStepRwSeconds}s", tag = "rc_rw_step") {
                val opts = listOf(5, 10, 15, 30, 60)
                prefsRepo.setInt("skipStepRwSeconds", opts[(opts.indexOf(prefs.skipStepRwSeconds) + 1) % opts.size])
              }
              TvSelectableRow(
                "Skip step for FF and Up buttons",
                valueText = "${prefs.skipStepFfUpSeconds}s",
                tag = "rc_ff_up_step",
              ) {
                val opts = listOf(10, 15, 30, 60, 120)
                prefsRepo.setInt("skipStepFfUpSeconds", opts[(opts.indexOf(prefs.skipStepFfUpSeconds) + 1) % opts.size])
              }
              TvSelectableRow(
                "Skip step for RW and Down buttons",
                valueText = "${prefs.skipStepRwDownSeconds}s",
                tag = "rc_rw_down_step",
              ) {
                val opts = listOf(5, 10, 15, 30, 60)
                prefsRepo.setInt("skipStepRwDownSeconds", opts[(opts.indexOf(prefs.skipStepRwDownSeconds) + 1) % opts.size])
              }
              TvSelectableRow(
                "Skip step for time bar (forward)",
                valueText = "${prefs.skipStepTimeBarForwardSeconds}s",
                tag = "rc_timebar_fwd_step",
              ) {
                val opts = listOf(10, 15, 30, 60, 120)
                prefsRepo.setInt("skipStepTimeBarForwardSeconds", opts[(opts.indexOf(prefs.skipStepTimeBarForwardSeconds) + 1) % opts.size])
              }
              TvSelectableRow(
                "Skip step for time bar (backward)",
                valueText = "${prefs.skipStepTimeBarBackwardSeconds}s",
                tag = "rc_timebar_back_step",
              ) {
                val opts = listOf(5, 10, 15, 30, 60)
                prefsRepo.setInt("skipStepTimeBarBackwardSeconds", opts[(opts.indexOf(prefs.skipStepTimeBarBackwardSeconds) + 1) % opts.size])
              }
              TvSelectableRow(stringResource(R.string.osd_timeout), valueText = "${prefs.infoPanelTimeoutSec}s", tag = "rc_osd_timeout") {
                val opts = listOf(5, 8, 12, 20)
                prefsRepo.setInt("infoPanelTimeoutSec", opts[(opts.indexOf(prefs.infoPanelTimeoutSec) + 1) % opts.size])
              }
              val customBindings = remember(prefs.remoteBindingsJson) { RemoteBindings.fromJson(prefs.remoteBindingsJson) }
              TvSelectableRow(
                "Key bindings",
                valueText = if (bindingContext == RemoteContext.PLAYER) "Player" else "TV guide",
                tag = "rc_ctx",
              ) {
                bindingContext = if (bindingContext == RemoteContext.PLAYER) RemoteContext.TV_GUIDE else RemoteContext.PLAYER
              }
              RemoteBindings.defaults(bindingContext).keys
                .sortedWith(compareBy<RemoteKey> { it.keyCode }.thenBy { it.longPress })
                .forEach { key ->
                  val action = RemoteBindings.resolve(bindingContext, key.keyCode, key.scanCode, key.longPress, customBindings)
                    ?: RemoteAction.IGNORE
                  TvSelectableRow(
                    RemoteKeys.displayName(key.keyCode, key.longPress),
                    valueText = action.label,
                    tag = "rc_bind_${bindingContext.id}_${key.keyCode}_${if (key.longPress) 1 else 0}",
                  ) { captureTarget = key to action }
                }
              TvSelectableRow(
                "Other keys (by scan code)",
                valueText = if (captureUseScanCode) "On" else "Off",
                tag = "rc_scancode",
              ) { captureUseScanCode = !captureUseScanCode }
              TvSelectableRow("Restore to defaults", tag = "rc_reset") {
                val all = RemoteBindings.fromJson(prefs.remoteBindingsJson).toMutableMap()
                all[bindingContext] = emptyMap()
                prefsRepo.setString(PreferencesRepository.KEY_REMOTE_BINDINGS, RemoteBindings.toJson(all))
              }
              TvSelectableRow(
                "Stop playback when inactive",
                valueText = if (prefs.remoteInactivitySec == 0) "Off" else "${prefs.remoteInactivitySec / 60} min",
                tag = "rc_inactivity",
              ) {
                val opts = listOf(0, 300, 600, 1800)
                prefsRepo.setInt(PreferencesRepository.KEY_REMOTE_INACTIVITY_SEC,
                  opts[(opts.indexOf(prefs.remoteInactivitySec.coerceAtMost(1800)) + 1) % opts.size])
              }
            }
          }

          SettingsCategory.PARENTAL_CONTROLS -> {
            scope.item {
              TvSwitchRow(stringResource(R.string.parental_controls_enable), checked = prefs.parentalEnabled, tag = "par_enable", modifier = if (cat == activeCategory) Modifier.focusRequester(firstRowFocus) else Modifier) { enabled ->
                if (enabled && prefs.pinHash.isBlank()) {
                  viewModel.requestPinFor(PendingPinAction.SETUP_PIN, context.getString(R.string.create_pin), PinDialogMode.CREATE_NEW)
                } else {
                  prefsRepo.setBoolean("parentalEnabled", enabled)
                }
              }
              TvSelectableRow(
                title = stringResource(if (prefs.pinHash.isBlank()) R.string.create_pin else R.string.change_pin),
                tag = "par_pin",
              ) {
                if (prefs.pinHash.isBlank()) {
                  viewModel.requestPinFor(PendingPinAction.SETUP_PIN, context.getString(R.string.create_pin), PinDialogMode.CREATE_NEW)
                } else {
                  viewModel.requestPinFor(PendingPinAction.CHANGE_PIN, context.getString(R.string.enter_current_pin), PinDialogMode.VERIFY)
                }
              }
              TvSelectableRow(stringResource(R.string.pin_input_method), valueText = prefs.pinInputMethod.name, tag = "par_method") {
                val next = if (prefs.pinInputMethod == PinInputMethod.PICKER) PinInputMethod.KEYPAD else PinInputMethod.PICKER
                prefsRepo.setString("pinInputMethod", next.id)
              }
              TvSelectableRow(stringResource(R.string.dont_require_pin_after_unlocking), valueText = prefs.pinUnlockDuration.name, tag = "par_dur") {
                val opts = PinUnlockDuration.entries
                prefsRepo.setString("pinUnlockDuration", opts[(opts.indexOf(prefs.pinUnlockDuration) + 1) % opts.size].id)
              }
              TvSwitchRow(stringResource(R.string.require_pin_settings), checked = prefs.requirePinForSettings, tag = "par_req_set") {
                prefsRepo.setBoolean("requirePinForSettings", it)
              }
              TvSwitchRow(stringResource(R.string.require_pin_playlists), checked = prefs.requirePinForPlaylists, tag = "par_req_pl") {
                prefsRepo.setBoolean("requirePinForPlaylists", it)
              }
              TvSwitchRow(stringResource(R.string.require_pin_tv_guide), checked = prefs.requirePinForTvGuide, tag = "par_req_tv") {
                prefsRepo.setBoolean("requirePinForTvGuide", it)
              }
              TvSwitchRow(stringResource(R.string.require_pin_channel_options), checked = prefs.requirePinForChannelOptions, tag = "par_req_ch") {
                prefsRepo.setBoolean("requirePinForChannelOptions", it)
              }
              TvSwitchRow(stringResource(R.string.require_pin_group_options), checked = prefs.requirePinForGroupOptions, tag = "par_req_grp") {
                prefsRepo.setBoolean("requirePinForGroupOptions", it)
              }
              TvSwitchRow("PIN on app start", checked = prefs.requirePinOnStart, tag = "par_req_start") {
                prefsRepo.setBoolean("requirePinOnStart", it)
              }
              OutlinedTextField(
                value = debridKey,
                onValueChange = {
                  debridKey = it
                  debridPrefs.edit().putString("realdebrid_key", it.trim()).apply()
                },
                singleLine = true,
                label = { Text("RealDebrid API key (Torrentio)") },
                modifier = Modifier.fillMaxWidth().trackTextInput(),
              )
            }
          }

          SettingsCategory.OTHER -> {
            scope.item {
              TvSelectableRow(stringResource(R.string.recordings_folder), valueText = prefs.recordingsFolder.ifBlank { stringResource(R.string.app_private) }, tag = "oth_rec_folder", modifier = if (cat == activeCategory) Modifier.focusRequester(firstRowFocus) else Modifier) {
                onPickRecordingsFolder()
              }
              TvSelectableRow(
                "Auto-delete old recordings",
                valueText = if (prefs.autoDeleteRecordingsDays == 0) "Off" else "${prefs.autoDeleteRecordingsDays} days",
                tag = "oth_autodel",
              ) {
                val opts = listOf(0, 7, 30, 90)
                prefsRepo.setInt(PreferencesRepository.KEY_AUTO_DELETE_DAYS,
                  opts[(opts.indexOf(prefs.autoDeleteRecordingsDays) + 1) % opts.size])
              }
              TvSelectableRow(stringResource(R.string.channels_sorting), valueText = prefs.globalChannelSorting.name, tag = "oth_sort") {
                val opts = ChannelSortOrder.entries
                prefsRepo.setInt("globalChannelSorting", opts[(opts.indexOf(prefs.globalChannelSorting) + 1) % opts.size].id)
              }
              TvSwitchRow("Incognito mode", subtitle = "Hide history and search queries", checked = prefs.isIncognitoEnabled, tag = "oth_incognito") {
                prefsRepo.setBoolean(PreferencesRepository.KEY_INCOGNITO, it)
              }
              TvSwitchRow(stringResource(R.string.search_history), checked = prefs.showSearchHistory, tag = "oth_search_hist") {
                prefsRepo.setBoolean("showSearchHistory", it)
              }
              TvSwitchRow("Prefer voice search", checked = prefs.preferVoiceSearch, tag = "oth_voice") {
                prefsRepo.setBoolean("preferVoiceSearch", it)
              }
              TvSelectableRow(stringResource(R.string.backup_data), leadingIcon = Icons.Default.Backup, tag = "oth_backup") {
                onBackupData()
              }
              TvSelectableRow(stringResource(R.string.restore_data), leadingIcon = Icons.Default.Restore, tag = "oth_restore") {
                onRestoreData()
              }
              TvSelectableRow(stringResource(R.string.reset_watch_time), leadingIcon = Icons.Default.Delete, tag = "oth_reset_watch") {
                showResetWatchTimeConfirm = true
              }
            }
          }

          SettingsCategory.ABOUT -> {
            scope.item {
              TvSelectableRow(stringResource(R.string.version_label), valueText = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", tag = "abt_ver", modifier = if (cat == activeCategory) Modifier.focusRequester(firstRowFocus) else Modifier) {}
              TvSelectableRow(stringResource(R.string.update_check), tag = "abt_check_update") { onCheckForUpdates() }
              TvSelectableRow(stringResource(R.string.terms_title), tag = "abt_terms") { showTermsViewer = true }
              TvSelectableRow(stringResource(R.string.privacy_policy), tag = "abt_privacy") {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://example.org/tiviplayer/privacy"))) }
              }
            }
          }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showThemePicker) {
    ThemeColorPickerDialog(
      currentBgId = prefs.colorBackgroundId,
      currentAccentId = prefs.colorAccentId,
      currentFocusColorId = prefs.focusColorId,
      currentTextColorId = prefs.textColorId,
      onSelectBg = { prefsRepo.setString("colorBackgroundId", it) },
      onSelectAccent = { prefsRepo.setString("colorAccentId", it) },
      onSelectFocusColor = { prefsRepo.setString("focusColorId", it) },
      onSelectTextColor = { prefsRepo.setString("textColorId", it) },
      onDismiss = { showThemePicker = false },
    )
  }

  if (showTermsViewer) {
    TermsOfUseDialog(onAccept = { showTermsViewer = false }, onDecline = { showTermsViewer = false })
  }

  if (showMpvFilters) {
    MpvRxFiltersDialog(
      uiState = uiState,
      viewModel = viewModel,
      onDismiss = { showMpvFilters = false },
    )
  }

  if (showVideoInMotionDisclaimer) {
    AlertDialog(
      onDismissRequest = { showVideoInMotionDisclaimer = false },
      title = { Text(stringResource(R.string.video_in_motion_disclaimer_title)) },
      text = { Text(stringResource(R.string.video_in_motion_disclaimer_message)) },
      confirmButton = {
        TextButton(onClick = {
          prefsRepo.setBoolean("videoInMotion", true)
          showVideoInMotionDisclaimer = false
        }) { Text(stringResource(R.string.video_in_motion_enable_responsible)) }
      },
      dismissButton = {
        TextButton(onClick = { showVideoInMotionDisclaimer = false }) {
          Text(stringResource(R.string.video_in_motion_dont_enable))
        }
      },
    )
  }

  if (showThresholdPicker) {
    Dialog(onDismissRequest = { showThresholdPicker = false }) {
      Card(colors = CardDefaults.cardColors(containerColor = palette.panelBg)) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            stringResource(R.string.video_motion_threshold),
            style = MaterialTheme.typography.titleMedium,
            color = palette.textPrimary,
          )
          LazyColumn(modifier = Modifier.fillMaxWidth().height(360.dp)) {
            items((VideoMotionGuard.MIN_THRESHOLD_KMH..VideoMotionGuard.MAX_THRESHOLD_KMH step 5).toList()) { kmh ->
              TvSelectableRow(
                "$kmh km/h",
                selected = kmh == prefs.videoMotionThresholdKmh,
                tag = "threshold_$kmh",
              ) {
                prefsRepo.setInt("videoMotionThresholdKmh", kmh)
                showThresholdPicker = false
              }
            }
          }
          TextButton(onClick = { showThresholdPicker = false }) { Text(stringResource(R.string.cancel)) }
        }
      }
    }
  }

  editStringDialog?.let { (key, label, current) ->
    var value by remember(key) { mutableStateOf(current) }
    Dialog(onDismissRequest = { editStringDialog = null }) {
      Card(colors = CardDefaults.cardColors(containerColor = palette.panelBg)) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(label, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
          OutlinedTextField(
            value = value,
            onValueChange = { value = it },
            singleLine = true,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
              keyboardType = if (key.contains("url", ignoreCase = true)) androidx.compose.ui.text.input.KeyboardType.Uri
              else androidx.compose.ui.text.input.KeyboardType.Text,
              imeAction = androidx.compose.ui.text.input.ImeAction.Done,
            ),
            modifier = Modifier.fillMaxWidth().trackTextInput(),
          )
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { editStringDialog = null }) { Text(stringResource(R.string.cancel)) }
            Button(
              onClick = { prefsRepo.setString(key, value.trim()); editStringDialog = null },
              colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
            ) { Text(stringResource(R.string.save), color = Color.White) }
          }
        }
      }
    }
  }

  if (showResetWatchTimeConfirm) {
    AlertDialog(
      onDismissRequest = { showResetWatchTimeConfirm = false },
      title = { Text(stringResource(R.string.reset_watch_time)) },
      text = { Text(stringResource(R.string.reset_watch_time_warning)) },
      confirmButton = {
        TextButton(onClick = { viewModel.resetWatchTime(); showResetWatchTimeConfirm = false }) {
          Text(stringResource(R.string.yes), color = palette.accentLight)
        }
      },
      dismissButton = {
        TextButton(onClick = { showResetWatchTimeConfirm = false }) { Text(stringResource(R.string.cancel)) }
      },
    )
  }

  val capturedKey by viewModel.pendingCapturedKey
  LaunchedEffect(capturedKey, captureTarget) {
    val slot = captureTarget ?: return@LaunchedEffect
    val key = capturedKey ?: return@LaunchedEffect
    val (_, currentAction) = slot
    val newKey = key.copy(scanCode = if (captureUseScanCode) key.scanCode else -1)
    val custom = RemoteBindings.fromJson(prefs.remoteBindingsJson).toMutableMap()
    if (RemoteBindings.isConflicting(bindingContext, newKey, custom)) {
      captureConflict = true
      viewModel.startRemoteKeyCapture(slot.first.longPress)
      return@LaunchedEffect
    }
    captureConflict = false
    val ctxCustom = custom[bindingContext].orEmpty().toMutableMap()
    ctxCustom[newKey] = currentAction
    custom[bindingContext] = ctxCustom
    prefsRepo.setString(PreferencesRepository.KEY_REMOTE_BINDINGS, RemoteBindings.toJson(custom))
    captureTarget = null
    viewModel.stopRemoteKeyCapture()
  }
  BackHandler(enabled = captureTarget != null) {
    captureTarget = null
    captureConflict = false
    viewModel.stopRemoteKeyCapture()
  }
  if (captureTarget != null) {
    val (slot, currentAction) = captureTarget!!
    val captureFocus = remember { FocusRequester() }
    Box(
      modifier = Modifier
        .fillMaxSize()
        .zIndex(100f)
        .background(Color.Black.copy(alpha = 0.78f))
        .clickable(enabled = false) {},
      contentAlignment = Alignment.Center,
    ) {
      Box(
        modifier = Modifier
          .widthIn(max = 460.dp)
          .focusable()
          .focusRequester(captureFocus)
          .onPreviewKeyEvent { ev ->
            if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            val native = ev.nativeKeyEvent
            if (native.keyCode == android.view.KeyEvent.KEYCODE_BACK) {
              captureTarget = null
              captureConflict = false
              viewModel.stopRemoteKeyCapture()
              return@onPreviewKeyEvent true
            }
            viewModel.captureRemoteKey(native.keyCode, native.scanCode)
          },
      ) {
        Card(
          colors = CardDefaults.cardColors(containerColor = palette.panelBg),
          shape = RoundedCornerShape(12.dp),
        ) {
          Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Press a key on your remote control", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Text("Assign '${currentAction.label}' (${RemoteKeys.displayName(slot.keyCode, slot.longPress)}) to a new key.")
            if (captureConflict) Text("This key can't be added", color = palette.danger)
            Box(
              modifier = Modifier.fillMaxWidth().height(56.dp).background(palette.panelHeaderBg),
              contentAlignment = Alignment.Center,
            ) { Text("Press any key now", color = palette.accentLight) }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
              TextButton(onClick = {
                captureTarget = null; captureConflict = false; viewModel.stopRemoteKeyCapture()
              }) { Text(stringResource(R.string.cancel)) }
            }
          }
        }
      }
    }
    LaunchedEffect(captureTarget) {
      // Wait for the OK release that opened this capture box before listening for the new key.
      delay(450L)
      viewModel.startRemoteKeyCapture(slot.longPress)
      runCatching { captureFocus.requestFocus() }
    }
  }

  BackHandler(enabled = showOverscanCalibration) { showOverscanCalibration = false }
  if (showOverscanCalibration) {
    Dialog(onDismissRequest = { showOverscanCalibration = false }) {
      Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.82f))) {
        listOf(Alignment.TopStart, Alignment.TopEnd, Alignment.BottomStart, Alignment.BottomEnd).forEach { align ->
          Box(
            modifier = Modifier
              .align(align)
              .size(56.dp)
              .border(3.dp, Color.White),
          )
        }
        Text(
          "All 4 corner marks must be visible. Adjust Screen margins, then press Back.",
          color = Color.White,
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.align(Alignment.Center).padding(24.dp),
        )
      }
    }
  }
}

@Composable
private fun settingsCategoryTitle(cat: SettingsCategory): String = when (cat) {
  SettingsCategory.ROOT -> stringResource(R.string.nav_settings)
  SettingsCategory.GENERAL -> stringResource(R.string.settings_general)
  SettingsCategory.PLAYLISTS -> stringResource(R.string.settings_playlists)
  SettingsCategory.EPG -> stringResource(R.string.settings_epg)
  SettingsCategory.APPEARANCE -> stringResource(R.string.settings_appearance)
  SettingsCategory.PLAYBACK -> stringResource(R.string.settings_playback)
  SettingsCategory.REMOTE_CONTROL -> stringResource(R.string.settings_remote_control)
  SettingsCategory.PARENTAL_CONTROLS -> stringResource(R.string.settings_parental_controls)
  SettingsCategory.OTHER -> stringResource(R.string.settings_other)
  SettingsCategory.ABOUT -> stringResource(R.string.settings_about)
}
