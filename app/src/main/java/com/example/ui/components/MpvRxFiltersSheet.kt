package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.focusable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.prefs.MpvDebandMode
import com.example.data.prefs.MpvPreset
import com.example.data.prefs.MpvShaderPreset
import com.example.data.prefs.MpvToneMapping
import com.example.data.prefs.PlayerEngine
import com.example.ui.TvPlayerScreenState
import com.example.ui.TvPlayerViewModel
import com.example.ui.theme.LocalTvPalette
import com.example.ui.theme.tvDpadActivate
import com.example.ui.theme.tvFocusRing
import kotlin.math.roundToInt

@Composable
private fun Modifier.filterFocus(onClick: () -> Unit = {}): Modifier {
  var focused by remember { mutableStateOf(false) }
  return this
    .tvDpadActivate(focused, onClick)
    .tvFocusRing(focused, 12.dp)
    .onFocusChanged { focused = it.isFocused }
    .focusable()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MpvRxFiltersDialog(
  uiState: TvPlayerScreenState,
  viewModel: TvPlayerViewModel,
  onDismiss: () -> Unit,
) {
  val palette = LocalTvPalette.current
  val prefs = uiState.prefs

  Dialog(onDismissRequest = onDismiss) {
    Card(
      modifier = Modifier
        .widthIn(max = 560.dp)
        .heightIn(max = 640.dp),
      colors = CardDefaults.cardColors(containerColor = palette.panelBg),
      shape = RoundedCornerShape(14.dp),
    ) {
      Column(modifier = Modifier.padding(18.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Tune, contentDescription = null, tint = palette.accentLight)
            Text(
              text = stringResource(R.string.mpvrx_filters),
              style = MaterialTheme.typography.titleLarge,
              color = palette.textPrimary,
            )
          }
          TextButton(
            onClick = { viewModel.resetMpvFilters() },
            modifier = Modifier.filterFocus { viewModel.resetMpvFilters() }.testTag("mpv_reset_filters_button"),
          ) {
            Icon(Icons.Default.RestartAlt, contentDescription = null, tint = palette.accentLight)
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.mpv_reset_filters), color = palette.accentLight)
          }
        }

        HorizontalDivider(color = palette.dividerStrong, modifier = Modifier.padding(vertical = 8.dp))

        Column(
          modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          // Player Engine Toggle
          Text(stringResource(R.string.player_engine), style = MaterialTheme.typography.labelLarge, color = palette.accentLight)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            MpvOptionChip(
              label = stringResource(R.string.engine_exoplayer),
              selected = prefs.playerEngine == PlayerEngine.EXOPLAYER,
              tag = "engine_exoplayer",
              onClick = { viewModel.setPlayerEngine(PlayerEngine.EXOPLAYER) },
            )
            MpvOptionChip(
              label = stringResource(R.string.engine_mpvrx),
              selected = prefs.playerEngine == PlayerEngine.MPVRX,
              tag = "engine_mpvrx",
              onClick = { viewModel.setPlayerEngine(PlayerEngine.MPVRX) },
            )
            MpvOptionChip(
              label = stringResource(R.string.engine_justplayer),
              selected = prefs.playerEngine == PlayerEngine.JUSTPLAYER,
              tag = "engine_justplayer",
              onClick = { viewModel.setPlayerEngine(PlayerEngine.JUSTPLAYER) },
            )
          }

          HorizontalDivider(color = palette.dividerStrong)

          // Presets
          Text(stringResource(R.string.mpvrx_presets), style = MaterialTheme.typography.labelLarge, color = palette.accentLight)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            MpvPreset.entries.forEach { preset ->
              MpvOptionChip(
                label = presetLabel(preset),
                selected = prefs.mpvPreset == preset,
                tag = "mpv_preset_${preset.id}",
                onClick = { viewModel.applyMpvPreset(preset) },
              )
            }
          }

          // Equalizer Sliders
          FilterIntSlider(
            label = stringResource(R.string.mpv_brightness),
            value = prefs.mpvBrightness,
            range = -100..100,
            tag = "mpv_slider_brightness",
            onValueChange = { viewModel.updateMpvFilter { setInt("mpvBrightness", it) } },
          )
          FilterIntSlider(
            label = stringResource(R.string.mpv_contrast),
            value = prefs.mpvContrast,
            range = -100..100,
            tag = "mpv_slider_contrast",
            onValueChange = { viewModel.updateMpvFilter { setInt("mpvContrast", it) } },
          )
          FilterIntSlider(
            label = stringResource(R.string.mpv_saturation),
            value = prefs.mpvSaturation,
            range = -100..100,
            tag = "mpv_slider_saturation",
            onValueChange = { viewModel.updateMpvFilter { setInt("mpvSaturation", it) } },
          )
          FilterIntSlider(
            label = stringResource(R.string.mpv_gamma),
            value = prefs.mpvGamma,
            range = -100..100,
            tag = "mpv_slider_gamma",
            onValueChange = { viewModel.updateMpvFilter { setInt("mpvGamma", it) } },
          )
          FilterIntSlider(
            label = stringResource(R.string.mpv_hue),
            value = prefs.mpvHue,
            range = -100..100,
            tag = "mpv_slider_hue",
            onValueChange = { viewModel.updateMpvFilter { setInt("mpvHue", it) } },
          )

          // Sharpness (GLSL CAS)
          Column {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(stringResource(R.string.mpv_sharpness), color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium)
              Text("%.2f".format(prefs.mpvSharpness), color = palette.accentLight, style = MaterialTheme.typography.labelMedium)
            }
            Slider(
              value = prefs.mpvSharpness,
              onValueChange = { viewModel.updateMpvFilter { setFloat("mpvSharpness", it) } },
              valueRange = 0f..2f,
              colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent),
              modifier = Modifier.filterFocus().testTag("mpv_slider_sharpness"),
            )
          }

          HorizontalDivider(color = palette.dividerStrong)

          // GLSL Shaders (Anime4K / CAS)
          Text(stringResource(R.string.mpv_glsl_shaders), style = MaterialTheme.typography.labelLarge, color = palette.accentLight)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            MpvShaderPreset.entries.forEach { sp ->
              MpvOptionChip(
                label = sp.name,
                selected = prefs.mpvShaderPreset == sp,
                tag = "mpv_shader_${sp.id}",
                onClick = { viewModel.updateMpvFilter { setString("mpvShaderPreset", sp.id) } },
              )
            }
          }

          // Deband Mode
          Text(stringResource(R.string.mpv_deband_mode), style = MaterialTheme.typography.labelLarge, color = palette.accentLight)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MpvDebandMode.entries.forEach { dm ->
              MpvOptionChip(
                label = dm.name,
                selected = prefs.mpvDebandMode == dm,
                tag = "mpv_deband_${dm.id}",
                onClick = { viewModel.updateMpvFilter { setString("mpvDebandMode", dm.id) } },
              )
            }
          }

          if (prefs.mpvDebandMode == MpvDebandMode.GPU) {
            FilterIntSlider(
              label = stringResource(R.string.mpv_deband_iterations),
              value = prefs.mpvDebandIterations,
              range = 1..4,
              tag = "mpv_deband_iter",
              onValueChange = { viewModel.updateMpvFilter { setInt("mpvDebandIterations", it) } },
            )
            FilterIntSlider(
              label = stringResource(R.string.mpv_deband_threshold),
              value = prefs.mpvDebandThreshold,
              range = 16..96,
              tag = "mpv_deband_thresh",
              onValueChange = { viewModel.updateMpvFilter { setInt("mpvDebandThreshold", it) } },
            )
            FilterIntSlider(
              label = stringResource(R.string.mpv_deband_range),
              value = prefs.mpvDebandRange,
              range = 8..32,
              tag = "mpv_deband_range",
              onValueChange = { viewModel.updateMpvFilter { setInt("mpvDebandRange", it) } },
            )
            FilterIntSlider(
              label = stringResource(R.string.mpv_deband_grain),
              value = prefs.mpvDebandGrain,
              range = 0..64,
              tag = "mpv_deband_grain",
              onValueChange = { viewModel.updateMpvFilter { setInt("mpvDebandGrain", it) } },
            )
          }

          // HDR Tone Mapping
          Text(stringResource(R.string.mpv_tone_mapping), style = MaterialTheme.typography.labelLarge, color = palette.accentLight)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            MpvToneMapping.entries.forEach { tm ->
              MpvOptionChip(
                label = tm.id.uppercase(),
                selected = prefs.mpvToneMapping == tm,
                tag = "mpv_tm_${tm.id}",
                onClick = { viewModel.updateMpvFilter { setString("mpvToneMapping", tm.id) } },
              )
            }
          }

          TvSwitchRow(
            title = stringResource(R.string.mpv_deinterlace),
            checked = prefs.mpvDeinterlace,
            tag = "mpv_deinterlace_switch",
            onCheckedChange = { checked -> viewModel.updateMpvFilter { setBoolean("mpvDeinterlace", checked) } },
          )
        }

        HorizontalDivider(color = palette.dividerStrong, modifier = Modifier.padding(vertical = 8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          Button(
            onClick = onDismiss,
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
            modifier = Modifier.filterFocus(onDismiss).testTag("mpv_filters_close_button"),
          ) {
            Text(stringResource(R.string.close), color = Color.White)
          }
        }
      }
    }
  }
}

@Composable
private fun MpvOptionChip(
  label: String,
  selected: Boolean,
  tag: String,
  onClick: () -> Unit,
) {
  val palette = LocalTvPalette.current
  FilterChip(
    selected = selected,
    onClick = onClick,
    label = { Text(label, maxLines = 1) },
    colors = FilterChipDefaults.filterChipColors(
      selectedContainerColor = palette.accent,
      selectedLabelColor = Color.White,
      containerColor = palette.panelHeaderBg,
      labelColor = palette.textPrimary,
    ),
    modifier = Modifier.filterFocus(onClick).testTag(tag),
  )
}

@Composable
private fun FilterIntSlider(
  label: String,
  value: Int,
  range: IntRange,
  tag: String,
  onValueChange: (Int) -> Unit,
) {
  val palette = LocalTvPalette.current
  Column {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(label, color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium)
      Text(value.toString(), color = palette.accentLight, style = MaterialTheme.typography.labelMedium)
    }
    Slider(
      value = value.toFloat(),
      onValueChange = { onValueChange(it.roundToInt().coerceIn(range.first, range.last)) },
      valueRange = range.first.toFloat()..range.last.toFloat(),
      colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent),
      modifier = Modifier.filterFocus().testTag(tag),
    )
  }
}

@Composable
private fun presetLabel(preset: MpvPreset): String = when (preset) {
  MpvPreset.DEFAULT -> stringResource(R.string.mpv_preset_default)
  MpvPreset.VIVID -> stringResource(R.string.mpv_preset_vivid)
  MpvPreset.CINEMATIC -> stringResource(R.string.mpv_preset_cinematic)
  MpvPreset.DRAMATIC -> stringResource(R.string.mpv_preset_dramatic)
  MpvPreset.GHIBLI -> stringResource(R.string.mpv_preset_ghibli)
  MpvPreset.NEON_POP -> stringResource(R.string.mpv_preset_neon_pop)
  MpvPreset.DEEP_BLACK -> stringResource(R.string.mpv_preset_deep_black)
}
