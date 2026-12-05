package com.greatest.player.tv.platform

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.greatest.player.core.theme.ThemePrefs
import com.greatest.player.tv.R
import com.greatest.player.tv.ui.GreatestTvTheme
import dagger.hilt.android.AndroidEntryPoint
import java.io.File
import javax.inject.Inject

/** Shows a checked version and installs a locally staged APK only after explicit consent. */
@AndroidEntryPoint
class UpdateActivity : ComponentActivity() {

    @Inject
    lateinit var themePrefs: ThemePrefs

    private val feedback = mutableStateOf("")
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { install() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val version = intent.getStringExtra(EXTRA_VERSION).orEmpty()
        val apk = File(filesDir, "updates/app.apk")
        setContent {
            GreatestTvTheme(themePrefs) {
                var confirm by remember { mutableStateOf(false) }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                ) {
                    Text(
                        text = stringResource(R.string.update_title),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = stringResource(R.string.update_remote, version),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(top = 16.dp),
                    )
                    Text(
                        text = stringResource(R.string.update_apk_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (feedback.value.isNotBlank()) {
                        Text(
                            text = feedback.value,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Row(modifier = Modifier.padding(top = 16.dp)) {
                        TextButton(onClick = { confirm = true }, enabled = apk.exists()) {
                            Text(stringResource(R.string.update_install))
                        }
                        TextButton(onClick = { finish() }) {
                            Text(stringResource(R.string.action_cancel))
                        }
                    }
                }
                if (confirm) {
                    AlertDialog(
                        onDismissRequest = { confirm = false },
                        title = { Text(stringResource(R.string.update_title)) },
                        text = { Text(stringResource(R.string.update_install_prompt, version)) },
                        confirmButton = {
                            TextButton(onClick = {
                                confirm = false
                                requestInstallPermission()
                            }) {
                                Text(stringResource(R.string.update_install))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { confirm = false }) {
                                Text(stringResource(R.string.action_cancel))
                            }
                        },
                    )
                }
            }
        }
    }

    private fun requestInstallPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !packageManager.canRequestPackageInstalls()
        ) {
            val uri = Uri.parse("package:$packageName")
            permissionLauncher.launch(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, uri))
        } else {
            install()
        }
    }

    private fun install() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !packageManager.canRequestPackageInstalls()
        ) {
            feedback.value = getString(R.string.update_permission_denied)
            return
        }
        val apk = File(filesDir, "updates/app.apk")
        if (!apk.exists()) {
            feedback.value = getString(R.string.update_apk_missing)
            return
        }
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", apk)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, APK_MIME)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (intent.resolveActivity(packageManager) == null) {
            feedback.value = getString(R.string.update_install_unavailable)
            return
        }
        startActivity(intent)
    }

    companion object {
        private const val APK_MIME = "application/vnd.android.package-archive"
        const val EXTRA_VERSION = "update_version"

        fun start(context: Context, version: String) {
            context.startActivity(
                Intent(context, UpdateActivity::class.java).putExtra(EXTRA_VERSION, version),
            )
        }
    }
}
