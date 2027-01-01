package com.example

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.ComponentActivity

/**
 * In-app WebView fallback for anime servers whose JS-protected player cannot be
 * scraped to a direct URL (Byse, Voe, StreamSB, etc.).
 */
class AnimeWebPlayerActivity : ComponentActivity() {
  private lateinit var root: FrameLayout
  private lateinit var webView: WebView
  private var fullscreenView: View? = null

  @SuppressLint("SetJavaScriptEnabled")
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
    webView = WebView(this).apply {
      layoutParams = FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT,
      )
      setBackgroundColor(Color.BLACK)
      settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        databaseEnabled = true
        mediaPlaybackRequiresUserGesture = false
        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        useWideViewPort = true
        loadWithOverviewMode = true
        allowFileAccess = false
        allowContentAccess = false
        userAgentString = userAgentString
      }
      val currentWebView = this
      CookieManager.getInstance().apply {
        setAcceptCookie(true)
        setAcceptThirdPartyCookies(currentWebView, true)
      }
      webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
          // Keep all navigation inside this embedded player.
          return false
        }
      }
      webChromeClient = object : WebChromeClient() {
        override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
          if (view == null) return
          fullscreenView?.let { root.removeView(it) }
          fullscreenView = view
          root.addView(
            view,
            FrameLayout.LayoutParams(
              ViewGroup.LayoutParams.MATCH_PARENT,
              ViewGroup.LayoutParams.MATCH_PARENT,
            ),
          )
          webView.visibility = View.GONE
        }

        override fun onHideCustomView() {
          fullscreenView?.let { root.removeView(it) }
          fullscreenView = null
          webView.visibility = View.VISIBLE
        }
      }
    }
    root.addView(webView)
    setContentView(root)

    val url = intent.getStringExtra(EXTRA_URL).orEmpty()
    if (url.isBlank()) {
      finish()
      return
    }
    val referer = intent.getStringExtra(EXTRA_REFERER).orEmpty()
    if (referer.isNotBlank()) {
      webView.loadUrl(url, mapOf("Referer" to referer))
    } else {
      webView.loadUrl(url)
    }
  }

  @Deprecated("Deprecated in Java")
  override fun onBackPressed() {
    if (fullscreenView != null) {
      webView.visibility = View.VISIBLE
      root.removeView(fullscreenView)
      fullscreenView = null
    } else {
      @Suppress("DEPRECATION")
      super.onBackPressed()
    }
  }

  override fun onPause() {
    webView.onPause()
    super.onPause()
  }

  override fun onResume() {
    super.onResume()
    webView.onResume()
  }

  override fun onDestroy() {
    runCatching {
      webView.stopLoading()
      webView.loadUrl("about:blank")
      root.removeView(webView)
      webView.destroy()
    }
    super.onDestroy()
  }

  companion object {
    private const val EXTRA_URL = "anime_embed_url"
    private const val EXTRA_REFERER = "anime_embed_referer"

    fun start(context: Context, embedUrl: String, referer: String?) {
      val intent = Intent(context, AnimeWebPlayerActivity::class.java).apply {
        putExtra(EXTRA_URL, embedUrl)
        putExtra(EXTRA_REFERER, referer.orEmpty())
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
    }
  }
}
