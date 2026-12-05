package com.greatest.player.tv.platform

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import com.greatest.player.tv.R

/** Displays a user-supplied http(s) page; no file or special-scheme URLs are allowed. */
class WebViewActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra(EXTRA_URL).orEmpty()
        if (!url.startsWith("https://") && !url.startsWith("http://")) {
            setContent {
                MaterialTheme {
                    Text(
                        text = stringResource(R.string.webview_bad_url),
                        modifier = Modifier.fillMaxSize(),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
            return
        }
        setContent {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        webViewClient = WebViewClient()
                        loadUrl(url)
                    }
                },
            )
        }
    }

    companion object {
        const val EXTRA_URL = "webview_url"

        fun start(context: Context, url: String) {
            context.startActivity(Intent(context, WebViewActivity::class.java).putExtra(EXTRA_URL, url))
        }
    }
}
