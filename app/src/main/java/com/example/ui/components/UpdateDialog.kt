package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.network.AppUpdate
import com.example.ui.theme.LocalTvPalette

@Composable
fun UpdateDialog(
  update: AppUpdate,
  progress: Float?,
  onInstall: () -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalTvPalette.current
  Dialog(onDismissRequest = onDismiss) {
    Card(
      colors = CardDefaults.cardColors(containerColor = palette.panelBg),
      modifier = Modifier.fillMaxWidth(0.92f).widthIn(max = 440.dp),
    ) {
      Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.update_available), style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        Text(
          stringResource(R.string.update_message, update.version),
          style = MaterialTheme.typography.bodyMedium,
          color = palette.textSecondary,
        )
        if (progress != null) {
          val percent = (progress * 100).toInt()
          Text(
            stringResource(R.string.update_percent, percent),
            style = MaterialTheme.typography.labelMedium,
            color = palette.accentLight,
          )
          LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth(),
            color = palette.accent,
            trackColor = palette.dividerStrong,
          )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(onClick = onDismiss, enabled = progress == null) {
            Text(stringResource(R.string.update_later), color = palette.textSecondary)
          }
          TextButton(onClick = onInstall, enabled = progress == null) {
            Text(stringResource(R.string.update_install), color = palette.accentLight)
          }
        }
      }
    }
  }
}
