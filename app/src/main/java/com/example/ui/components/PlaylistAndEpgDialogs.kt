package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.ui.TvPlayerScreenState
import com.example.ui.TvPlayerViewModel
import com.example.ui.theme.FocusableTvBox
import com.example.ui.theme.LocalTvPalette
import com.example.ui.theme.TvAccentSchemes
import com.example.ui.theme.TvBackgroundSchemes
import com.example.ui.theme.TvFocusColorOptions
import com.example.ui.theme.TvTextColorSchemes
import com.example.ui.theme.resolveTvFocusColor
import com.example.ui.theme.tvReadableTextOn
import com.example.ui.trackTextInput

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddPlaylistWizardDialog(
  uiState: TvPlayerScreenState,
  viewModel: TvPlayerViewModel,
  selectedLocalFileUri: String?,
  onPickLocalFile: () -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalTvPalette.current
  val clipboard = LocalClipboardManager.current
  var playlistType by remember { mutableIntStateOf(0) } // 0=M3U URL, 1=Local, 2=Xtream
  var name by remember { mutableStateOf("") }
  var m3uUrl by remember { mutableStateOf("") }
  var epgUrl by remember { mutableStateOf("") }
  var vodOnly by remember { mutableStateOf(false) }

  var xtreamServer by remember { mutableStateOf("") }
  var xtreamUser by remember { mutableStateOf("") }
  var xtreamPass by remember { mutableStateOf("") }
  var includeVod by remember { mutableStateOf(true) }

  Dialog(onDismissRequest = onDismiss) {
    Card(
      modifier = Modifier.widthIn(max = 520.dp),
      colors = CardDefaults.cardColors(containerColor = palette.panelBg),
      shape = RoundedCornerShape(12.dp),
    ) {
      Column(
        modifier = Modifier
          .padding(20.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(stringResource(R.string.add_playlist), style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = playlistType == 0,
            onClick = { playlistType = 0 },
            label = { Text(stringResource(R.string.playlist_type_m3u)) },
            modifier = Modifier.testTag("wizard_type_m3u"),
          )
          FilterChip(
            selected = playlistType == 1,
            onClick = { playlistType = 1 },
            label = { Text(stringResource(R.string.playlist_type_local)) },
            modifier = Modifier.testTag("wizard_type_local"),
          )
          FilterChip(
            selected = playlistType == 2,
            onClick = { playlistType = 2 },
            label = { Text(stringResource(R.string.playlist_type_xtream)) },
            modifier = Modifier.testTag("wizard_type_xtream"),
          )
        }
        HorizontalDivider(color = palette.dividerStrong)

        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(stringResource(R.string.playlist_name)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("wizard_name_input").trackTextInput(),
        )

        when (playlistType) {
          0 -> {
            OutlinedTextField(
              value = m3uUrl,
              onValueChange = { m3uUrl = it },
              label = { Text(stringResource(R.string.playlist_url)) },
              trailingIcon = {
                IconButton(onClick = { m3uUrl = clipboard.getText()?.text.orEmpty() }) {
                  Icon(Icons.Default.ContentPaste, contentDescription = "Paste URL")
                }
              },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("wizard_m3u_url_input").trackTextInput(),
            )
            OutlinedTextField(
              value = epgUrl,
              onValueChange = { epgUrl = it },
              label = { Text(stringResource(R.string.epg_url_optional)) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().trackTextInput(),
            )
            TvSwitchRow(title = stringResource(R.string.vod_only), checked = vodOnly, tag = "wizard_vod_only") { vodOnly = it }
          }
          1 -> {
            OutlinedButton(
              onClick = onPickLocalFile,
              modifier = Modifier.fillMaxWidth().testTag("wizard_pick_local_file"),
            ) {
              Icon(Icons.Default.FolderOpen, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text(selectedLocalFileUri?.substringAfterLast('/') ?: stringResource(R.string.select_local_playlist))
            }
            OutlinedTextField(
              value = epgUrl,
              onValueChange = { epgUrl = it },
              label = { Text(stringResource(R.string.epg_url_optional)) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().trackTextInput(),
            )
            TvSwitchRow(title = stringResource(R.string.vod_only), checked = vodOnly, tag = "wizard_local_vod_only") { vodOnly = it }
          }
          2 -> {
            OutlinedTextField(
              value = xtreamServer,
              onValueChange = { xtreamServer = it },
              label = { Text(stringResource(R.string.server_address)) },
              placeholder = { Text("http://example.com:8080") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("wizard_xtream_server").trackTextInput(),
            )
            OutlinedTextField(
              value = xtreamUser,
              onValueChange = { xtreamUser = it },
              label = { Text(stringResource(R.string.username)) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("wizard_xtream_user").trackTextInput(),
            )
            OutlinedTextField(
              value = xtreamPass,
              onValueChange = { xtreamPass = it },
              label = { Text(stringResource(R.string.password)) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("wizard_xtream_pass").trackTextInput(),
            )
            TvSwitchRow(title = stringResource(R.string.include_vod), checked = includeVod, tag = "wizard_xtream_vod") { includeVod = it }
          }
        }

        if (uiState.session.isLoading) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            CircularProgressIndicator(modifier = Modifier.size(40.dp), color = palette.accent, strokeWidth = 4.dp)
            Text(stringResource(R.string.processing), color = palette.textPrimary, style = MaterialTheme.typography.titleSmall)
          }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = palette.textSecondary) }
          Spacer(Modifier.width(8.dp))
          Button(
            enabled = !uiState.session.isLoading,
            onClick = {
              when (playlistType) {
                0 -> if (m3uUrl.isNotBlank()) viewModel.addM3uPlaylist(name, m3uUrl, epgUrl, isLocal = false, vodOnly = vodOnly)
                1 -> if (!selectedLocalFileUri.isNullOrBlank()) viewModel.addM3uPlaylist(name, selectedLocalFileUri, epgUrl, isLocal = true, vodOnly = vodOnly)
                2 -> if (xtreamServer.isNotBlank() && xtreamUser.isNotBlank()) viewModel.addXtreamPlaylist(name, xtreamServer, xtreamUser, xtreamPass, includeVod)
              }
            },
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
            modifier = Modifier.testTag("wizard_submit_button"),
          ) {
            Text(stringResource(R.string.ok), color = Color.White)
          }
        }
      }
    }
  }
}

@Composable
fun AddEpgSourceDialog(
  uiState: TvPlayerScreenState,
  viewModel: TvPlayerViewModel,
  onDismiss: () -> Unit,
) {
  val palette = LocalTvPalette.current
  var name by remember { mutableStateOf("") }
  var url by remember { mutableStateOf("") }
  var offsetHours by remember { mutableIntStateOf(0) }

  Dialog(onDismissRequest = onDismiss) {
    Card(modifier = Modifier.widthIn(max = 460.dp), colors = CardDefaults.cardColors(containerColor = palette.panelBg)) {
      Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.add_epg_source), style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.epg_source_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth().trackTextInput())
        OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text(stringResource(R.string.epg_url)) }, singleLine = true, modifier = Modifier.fillMaxWidth().trackTextInput())
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
          Text(stringResource(R.string.epg_time_offset), color = palette.textPrimary)
          Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { offsetHours = (offsetHours - 1).coerceAtLeast(-12) }) { Text("-") }
            Text("${offsetHours}h", color = palette.accentLight)
            TextButton(onClick = { offsetHours = (offsetHours + 1).coerceAtMost(12) }) { Text("+") }
          }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
          Button(
            enabled = !uiState.session.isLoading && url.isNotBlank(),
            onClick = { viewModel.addEpgSource(name, url, offsetHours) },
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
          ) { Text(stringResource(R.string.ok), color = Color.White) }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeColorPickerDialog(
  currentBgId: String,
  currentAccentId: String,
  currentFocusColorId: String = "scheme",
  currentTextColorId: String = "white",
  onSelectBg: (String) -> Unit,
  onSelectAccent: (String) -> Unit,
  onSelectFocusColor: (String) -> Unit = {},
  onSelectTextColor: (String) -> Unit = {},
  onDismiss: () -> Unit,
) {
  val palette = LocalTvPalette.current
  val currentBg = TvBackgroundSchemes.find { it.id == currentBgId } ?: TvBackgroundSchemes.first()
  val currentAccent = TvAccentSchemes.find { it.id == currentAccentId } ?: TvAccentSchemes.first()
  Dialog(onDismissRequest = onDismiss) {
    Card(modifier = Modifier.widthIn(max = 560.dp), colors = CardDefaults.cardColors(containerColor = palette.panelBg)) {
      Column(modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.color_theme), style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)

        Text("Background", style = MaterialTheme.typography.titleSmall, color = palette.accentLight)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          TvBackgroundSchemes.forEach { bg ->
            val selected = bg.id == currentBgId
            FocusableTvBox(
              onClick = { onSelectBg(bg.id) },
              selected = selected,
              description = bg.label,
              tag = "bg_scheme_${bg.id}",
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(bg.primaryDark),
            ) {
              if (selected) Icon(Icons.Default.Check, contentDescription = null, tint = tvReadableTextOn(bg.primaryDark), modifier = Modifier.size(18.dp))
            }
          }
        }

        HorizontalDivider(color = palette.dividerStrong)
        Text("Accent", style = MaterialTheme.typography.titleSmall, color = palette.accentLight)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          TvAccentSchemes.forEach { acc ->
            val selected = acc.id == currentAccentId
            FocusableTvBox(
              onClick = { onSelectAccent(acc.id) },
              selected = selected,
              description = acc.label,
              tag = "accent_scheme_${acc.id}",
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(acc.primary),
            ) {
              if (selected) Icon(Icons.Default.Check, contentDescription = null, tint = tvReadableTextOn(acc.primary), modifier = Modifier.size(18.dp))
            }
          }
        }

        HorizontalDivider(color = palette.dividerStrong)
        Text("Focus & highlight", style = MaterialTheme.typography.titleSmall, color = palette.accentLight)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          TvFocusColorOptions.forEach { option ->
            val selected = option.id == currentFocusColorId
            val swatch = resolveTvFocusColor(option.id, currentAccent, currentBg)
            FocusableTvBox(
              onClick = { onSelectFocusColor(option.id) },
              selected = selected,
              description = "${option.label} focus color",
              tag = "focus_color_${option.id}",
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(swatch)
                .border(1.dp, palette.dividerStrong, CircleShape),
            ) {
              if (selected) Icon(Icons.Default.Check, contentDescription = null, tint = tvReadableTextOn(swatch), modifier = Modifier.size(18.dp))
            }
          }
        }

        HorizontalDivider(color = palette.dividerStrong)
        Text("Text color", style = MaterialTheme.typography.titleSmall, color = palette.accentLight)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          TvTextColorSchemes.forEach { scheme ->
            val selected = scheme.id == currentTextColorId
            FocusableTvBox(
              onClick = { onSelectTextColor(scheme.id) },
              selected = selected,
              description = "${scheme.label} text color",
              tag = "text_color_${scheme.id}",
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(scheme.color)
                .border(1.dp, palette.dividerStrong, CircleShape),
            ) {
              if (selected) Icon(Icons.Default.Check, contentDescription = null, tint = tvReadableTextOn(scheme.color), modifier = Modifier.size(18.dp))
            }
          }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(onClick = onDismiss) { Text(stringResource(R.string.close), color = palette.textSecondary) }
        }
      }
    }
  }
}
