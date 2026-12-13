package com.example.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.ScoreMonoFontFamily
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

/**
 * In-feed Material 3 AdMob Banner card designed to sit cleanly between content cards
 * (scores, news articles, explore grids, match detail sections, and arcade boards).
 *
 * - Clearly labeled as "SPONSORED" per AdMob & Play Store ad-distinction guidelines.
 * - Uses current-orientation inline/adaptive banner sizing calculated from container width.
 * - Automatically pauses/resumes/destroys its AdView with lifecycle changes.
 * - Smoothly collapses to 0dp if offline or unable to fill an impression.
 */
@Composable
fun AdMobInlineBannerCard(
    slotKey: String,
    modifier: Modifier = Modifier
) {
    val isPreview = LocalInspectionMode.current
    val isSdkInitialized by AdMobManager.isInitialized.collectAsStateWithLifecycle()
    val pulseColors = LocalPulseColors.current

    if (isPreview) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("admob_inline_$slotKey"),
            shape = RoundedCornerShape(18.dp),
            color = pulseColors.cardSurface,
            border = BorderStroke(1.dp, pulseColors.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                InlineAdHeaderRow()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.admob_banner_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        return
    }

    if (!isSdkInitialized) return

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag("admob_inline_$slotKey"),
        contentAlignment = Alignment.Center
    ) {
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current
        // Account for internal card horizontal padding (12.dp each side = 24.dp)
        val adWidthDp = (maxWidth.value.toInt() - 24).coerceIn(300, 728)
        var adLoaded by remember(slotKey, adWidthDp) { mutableStateOf(false) }

        val adView = remember(slotKey, adWidthDp) {
            AdView(context).apply {
                adUnitId = AdMobConfig.bannerUnitId
                val adaptiveSize = AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(
                    context,
                    adWidthDp
                )
                setAdSize(adaptiveSize)
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        adLoaded = true
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        adLoaded = false
                    }
                }
                runCatching {
                    loadAd(AdRequest.Builder().build())
                }
            }
        }

        DisposableEffect(lifecycleOwner, adView) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> runCatching { adView.resume() }
                    Lifecycle.Event.ON_PAUSE -> runCatching { adView.pause() }
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                runCatching { adView.destroy() }
            }
        }

        AnimatedVisibility(
            visible = adLoaded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = pulseColors.cardSurface,
                border = BorderStroke(1.dp, pulseColors.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    InlineAdHeaderRow()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        AndroidView(
                            factory = { adView },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineAdHeaderRow() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.admob_banner_label).uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = ScoreMonoFontFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (AdMobConfig.isUsingTestAds) {
            Text(
                text = stringResource(R.string.admob_test_mode_badge),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = ScoreMonoFontFamily,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

/**
 * Optional opt-in Rewarded Ad card (shown only when a dedicated Rewarded unit ID is configured).
 */
@Composable
fun RewardedSupportCard(
    supporterStars: Int,
    onWatchRewardedAd: () -> Unit,
    statusMessage: String?,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    val isRewardedReady by AdMobManager.isRewardedReady.collectAsStateWithLifecycle()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("rewarded_support_card"),
        shape = RoundedCornerShape(18.dp),
        color = pulseColors.cardSurface,
        border = BorderStroke(1.dp, pulseColors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stars,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Text(
                        text = stringResource(R.string.admob_reward_card_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (supporterStars > 0) {
                    Text(
                        text = "★ $supporterStars",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = ScoreMonoFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            Text(
                text = stringResource(R.string.admob_reward_card_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            statusMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Button(
                onClick = onWatchRewardedAd,
                enabled = isRewardedReady,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("watch_rewarded_ad_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayCircle,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isRewardedReady) {
                        stringResource(R.string.admob_watch_reward_action)
                    } else {
                        stringResource(R.string.admob_loading_reward_action)
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
