package com.example.ads

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.components.destroyWebViewSafely
import com.example.ui.theme.LocalPulseColors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Configuration and HTML snippet generator for Adsterra 320x50 iframe banner ads.
 */
object AdsterraConfig {
    const val BANNER_KEY: String = "4cb4dd95ecfd628476c9ae184274fbca"
    const val BANNER_FORMAT: String = "iframe"
    const val BANNER_WIDTH: Int = 320
    const val BANNER_HEIGHT: Int = 50
    const val SCRIPT_URL: String = "https://bicea.org/22/4cb4dd95ecfd628476c9ae184274fbca"
    const val BASE_URL: String = "https://bicea.org"

    fun buildBannerHtml(
        key: String = BANNER_KEY,
        width: Int = BANNER_WIDTH,
        height: Int = BANNER_HEIGHT,
        scriptUrl: String = SCRIPT_URL
    ): String {
        val safeKey = key.filter { it.isLetterOrDigit() }
        val safeHeight = height.coerceIn(50, 250)
        val safeWidth = width.coerceIn(300, 728)
        return """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="utf-8" />
              <meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no" />
              <style>
                html, body {
                  margin: 0;
                  padding: 0;
                  background: transparent;
                  width: 100%;
                  height: ${safeHeight}px;
                  display: flex;
                  justify-content: center;
                  align-items: center;
                  overflow: hidden;
                }
              </style>
            </head>
            <body>
              <script>
                atOptions = {
                  'key' : '$safeKey',
                  'format' : '$BANNER_FORMAT',
                  'height' : $safeHeight,
                  'width' : $safeWidth,
                  'params' : {}
                };
              </script>
              <script data-cfasync="false" src="$scriptUrl"></script>
            </body>
            </html>
        """.trimIndent()
    }

    fun isSafeExternalHttpsUrl(uri: Uri?): Boolean {
        if (uri == null) return false
        return uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
    }
}

/**
 * Tracks WebView renderer crashes during the current process lifetime so ad banners stop
 * spawning crashing Chromium renderer processes if the device/emulator kills them repeatedly.
 */
object AdsterraWebViewHealth {
    const val MAX_CRASHES_PER_SESSION: Int = 2
    private val crashCount = AtomicInteger(0)

    fun recordRendererCrash(): Int = crashCount.incrementAndGet()

    fun shouldDisableBannerWebViews(): Boolean = crashCount.get() >= MAX_CRASHES_PER_SESSION

    fun resetForTest() {
        crashCount.set(0)
    }
}

/**
 * Sandboxed, lifecycle-aware Adsterra 320x50 banner wrapped in a PulseScore sponsored card.
 * Safely handles Chromium `onRenderProcessGone` crashes without taking down the host app.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AdsterraInlineBannerCard(
    slotKey: String,
    modifier: Modifier = Modifier
) {
    val isInPreview = LocalInspectionMode.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val sponsoredLabel = stringResource(R.string.adsterra_banner_label)
    val bannerHtml = remember(slotKey) { AdsterraConfig.buildBannerHtml() }
    val pulseColors = LocalPulseColors.current
    var bannerUnavailable by remember(slotKey) {
        mutableStateOf(AdsterraWebViewHealth.shouldDisableBannerWebViews())
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("adsterra_banner_$slotKey"),
        shape = RoundedCornerShape(14.dp),
        color = pulseColors.cardSurface,
        border = BorderStroke(1.dp, pulseColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = sponsoredLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        letterSpacing = 0.9.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                )
                Text(
                    text = "Adsterra",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        letterSpacing = 0.4.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.52f)
                )
            }

            if (isInPreview || bannerUnavailable) {
                Box(
                    modifier = Modifier
                        .width(AdsterraConfig.BANNER_WIDTH.dp)
                        .height(AdsterraConfig.BANNER_HEIGHT.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = sponsoredLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                    )
                }
            } else {
                val isDestroyed = remember(slotKey) { AtomicBoolean(false) }
                var webViewRef by remember(slotKey) { mutableStateOf<WebView?>(null) }

                DisposableEffect(lifecycleOwner, slotKey) {
                    val observer = LifecycleEventObserver { _, event ->
                        val wv = webViewRef ?: return@LifecycleEventObserver
                        if (isDestroyed.get()) return@LifecycleEventObserver
                        when (event) {
                            Lifecycle.Event.ON_RESUME -> runCatching { wv.onResume() }
                            Lifecycle.Event.ON_PAUSE -> runCatching { wv.onPause() }
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(AdsterraConfig.BANNER_HEIGHT.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    AndroidView(
                        modifier = Modifier
                            .width(AdsterraConfig.BANNER_WIDTH.dp)
                            .height(AdsterraConfig.BANNER_HEIGHT.dp),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                setBackgroundColor(AndroidColor.TRANSPARENT)
                                // Software layer avoids EGL/GPU context crashes for tiny 320x50 ad frames
                                setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                                isVerticalScrollBarEnabled = false
                                isHorizontalScrollBarEnabled = false
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_WAIVED, true)
                                }
                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    loadsImagesAutomatically = true
                                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                    allowFileAccess = false
                                    allowContentAccess = false
                                    @Suppress("DEPRECATION")
                                    allowFileAccessFromFileURLs = false
                                    @Suppress("DEPRECATION")
                                    allowUniversalAccessFromFileURLs = false
                                    setSupportMultipleWindows(false)
                                    javaScriptCanOpenWindowsAutomatically = false
                                    cacheMode = WebSettings.LOAD_DEFAULT
                                    useWideViewPort = false
                                    loadWithOverviewMode = false
                                    setSupportZoom(false)
                                    builtInZoomControls = false
                                    displayZoomControls = false
                                }
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val target = request?.url ?: return true
                                        if (!AdsterraConfig.isSafeExternalHttpsUrl(target)) {
                                            // Block non-HTTPS schemes (intent://, javascript:, file://, http://).
                                            return true
                                        }
                                        if (request.isForMainFrame && request.hasGesture()) {
                                            runCatching {
                                                val intent = Intent(Intent.ACTION_VIEW, target).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                                ctx.startActivity(intent)
                                            }
                                            return true
                                        }
                                        return false
                                    }

                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?
                                    ) {
                                        if (request?.isForMainFrame == true) {
                                            bannerUnavailable = true
                                        }
                                    }

                                    override fun onReceivedSslError(
                                        view: WebView?,
                                        handler: SslErrorHandler?,
                                        error: SslError?
                                    ) {
                                        // Never bypass TLS certificate validation errors
                                        handler?.cancel()
                                        bannerUnavailable = true
                                    }

                                    override fun onRenderProcessGone(
                                        view: WebView?,
                                        detail: RenderProcessGoneDetail?
                                    ): Boolean {
                                        // Return true to prevent Android from killing the host app on renderer crash
                                        AdsterraWebViewHealth.recordRendererCrash()
                                        destroyWebViewSafely(view, isDestroyed, crashed = true)
                                        webViewRef = null
                                        bannerUnavailable = true
                                        return true
                                    }
                                }
                                loadDataWithBaseURL(
                                    AdsterraConfig.BASE_URL,
                                    bannerHtml,
                                    "text/html",
                                    "UTF-8",
                                    null
                                )
                                webViewRef = this
                            }
                        },
                        onRelease = { wv ->
                            destroyWebViewSafely(wv, isDestroyed)
                            if (webViewRef === wv) {
                                webViewRef = null
                            }
                        }
                    )
                }
            }
        }
    }
}
