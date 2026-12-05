package com.greatest.player.platform

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.greatest.player.R
import com.greatest.player.core.theme.ThemePrefs
import com.greatest.player.ui.GreatestTheme
import dagger.hilt.android.AndroidEntryPoint
import java.io.File
import javax.inject.Inject

private const val APK_NAME = "update.apk"

@AndroidEntryPoint
class UpdateActivity : ComponentActivity() {

    @Inject
    lateinit var themePrefs: ThemePrefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val version = intent.getStringExtra(EXTRA_VERSION).orEmpty()
        setContent {
            GreatestTheme(themePrefs) {
                UpdateScreen(version = version, onClose = { finish() })
            }
        }
    }

    companion object {
        const val EXTRA_VERSION = "extra_version"

        fun start(context: Context, version: String) {
            context.startActivity(
                Intent(context, UpdateActivity::class.java).putExtra(EXTRA_VERSION, version),
            )
        }
    }
}

@Composable
private fun UpdateScreen(version: String, onClose: () -> Unit) {
    val context = LocalContext.current
    val apk = File(context.filesDir, APK_NAME)
    var confirm by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        installApk(context, apk, onError = { status = it })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        Text(
            text = stringResource(R.string.update_title),
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = stringResource(R.string.update_version, version.ifBlank { "—" }),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            text = stringResource(R.string.update_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
        TextButton(onClick = { confirm = true }) {
            Text(stringResource(R.string.update_install))
        }
        TextButton(onClick = onClose) {
            Text(stringResource(R.string.guide_remind_cancel))
        }
        if (status.isNotBlank()) {
            Text(
                text = status,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text(stringResource(R.string.update_confirm_title)) },
            text = { Text(stringResource(R.string.update_confirm_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    if (!apk.exists()) {
                        status = context.getString(R.string.update_no_apk)
                        return@TextButton
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                        !context.packageManager.canRequestPackageInstalls()
                    ) {
                        permissionLauncher.launch(
                            Intent(
                                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:${context.packageName}"),
                            ),
                        )
                    } else {
                        installApk(context, apk, onError = { status = it })
                    }
                }) { Text(stringResource(R.string.update_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirm = false }) {
                    Text(stringResource(R.string.guide_remind_cancel))
                }
            },
        )
    }
}

/** Shares a locally placed APK through FileProvider; the app itself never downloads. */
private fun installApk(context: Context, apk: File, onError: (String) -> Unit) {
    if (!apk.exists()) {
        onError(context.getString(R.string.update_no_apk))
        return
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
    val intent = Intent(Intent.ACTION_VIEW)
        .setDataAndType(uri, "application/vnd.android.package-archive")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
        .onFailure { onError(it.message ?: context.getString(R.string.update_error)) }
}
