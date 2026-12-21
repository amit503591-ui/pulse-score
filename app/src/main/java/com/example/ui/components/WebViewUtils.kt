package com.example.ui.components

import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Safely tears down an Android WebView without crashing the host app or Chromium renderer:
 * stops loading, detaches from any parent ViewGroup before calling destroy(), and clears
 * clients so no callbacks retain Compose state or Activity references.
 */
fun destroyWebViewSafely(
    webView: WebView?,
    destroyedFlag: AtomicBoolean? = null,
    crashed: Boolean = false
) {
    if (webView == null) return
    if (destroyedFlag != null && !destroyedFlag.compareAndSet(false, true)) return

    runCatching { webView.stopLoading() }
    runCatching { webView.onPause() }
    runCatching { webView.webChromeClient = null }
    runCatching { webView.webViewClient = WebViewClient() }
    if (!crashed) {
        runCatching { webView.loadUrl("about:blank") }
    }
    runCatching { webView.clearHistory() }
    runCatching { webView.removeAllViews() }
    runCatching { (webView.parent as? ViewGroup)?.removeView(webView) }
    runCatching { webView.destroy() }
}
