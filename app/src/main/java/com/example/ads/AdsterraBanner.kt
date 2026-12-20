package com.example.ads

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.view.ViewGroup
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
import androidx.compose.runtime.remember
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
import com.example.ui.theme.LocalPulseColors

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
 * Sandboxed, lifecycle-aware Adsterra 320x50 banner wrapped in a PulseScore sponsored card.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AdsterraInlineBannerCard(
    slotKey: String,
    modifier: Modifier = Modifier
) {
    val isInPreview = LocalInspectionMode.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val sponsoredLabel = stringResource(R.string.adsterra_banner_label)
    val bannerHtml = remember(slotKey) { AdsterraConfig.buildBannerHtml() }
    val pulseColors = LocalPulseColors.current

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

            if (isInPreview) {
                Box(
                    modifier = Modifier
                        .width(AdsterraConfig.BANNER_WIDTH.dp)
                        .height(AdsterraConfig.BANNER_HEIGHT.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = sponsoredLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val webView = remember(slotKey) {
                    WebView(context).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setBackgroundColor(AndroidColor.TRANSPARENT)
                        isVerticalScrollBarEnabled = false
                        isHorizontalScrollBarEnabled = false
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
                                        context.startActivity(intent)
                                    }
                                    return true
                                }
                                return false
                            }
                        }
                        loadDataWithBaseURL(
                            AdsterraConfig.BASE_URL,
                            bannerHtml,
                            "text/html",
                            "UTF-8",
                            null
                        )
                    }
                }

                DisposableEffect(lifecycleOwner, webView) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_RESUME -> webView.onResume()
                            Lifecycle.Event.ON_PAUSE -> webView.onPause()
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                        webView.stopLoading()
                        webView.webChromeClient = null
                        webView.destroy()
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
                        factory = { webView },
                        modifier = Modifier
                            .width(AdsterraConfig.BANNER_WIDTH.dp)
                            .height(AdsterraConfig.BANNER_HEIGHT.dp)
                    )
                }
            }
        }
    }
}
