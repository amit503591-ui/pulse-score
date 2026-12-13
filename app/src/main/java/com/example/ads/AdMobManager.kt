package com.example.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Manages Google Mobile Ads SDK initialization and optional preloading for Interstitial & Rewarded ads.
 * Initializes asynchronously off the main thread so app startup stays fast and responsive.
 */
object AdMobManager {
    private const val TAG = "PulseScoreAdMob"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val initStarted = AtomicBoolean(false)
    private val pacingPolicy = InterstitialPacingPolicy()

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    private val _isInterstitialReady = MutableStateFlow(false)
    val isInterstitialReady: StateFlow<Boolean> = _isInterstitialReady.asStateFlow()

    private val _isRewardedReady = MutableStateFlow(false)
    val isRewardedReady: StateFlow<Boolean> = _isRewardedReady.asStateFlow()

    @Volatile
    private var appContext: Context? = null

    private var interstitialAd: InterstitialAd? = null
    private var isLoadingInterstitial: Boolean = false

    private var rewardedAd: RewardedAd? = null
    private var isLoadingRewarded: Boolean = false

    fun initialize(context: Context) {
        val applicationContext = context.applicationContext
        appContext = applicationContext
        if (!initStarted.compareAndSet(false, true)) return

        scope.launch {
            runCatching {
                MobileAds.initialize(applicationContext) {
                    _isInitialized.value = true
                    scope.launch(Dispatchers.Main) {
                        preloadInterstitial()
                        preloadRewarded()
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "MobileAds initialization skipped: ${err.message}")
            }
        }
    }

    fun preloadInterstitial() {
        val ctx = appContext ?: return
        val unitId = AdMobConfig.interstitialUnitId ?: return
        if (interstitialAd != null || isLoadingInterstitial) return
        isLoadingInterstitial = true

        runCatching {
            val request = AdRequest.Builder().build()
            InterstitialAd.load(
                ctx,
                unitId,
                request,
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                        isLoadingInterstitial = false
                        _isInterstitialReady.value = true
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        interstitialAd = null
                        isLoadingInterstitial = false
                        _isInterstitialReady.value = false
                        Log.d(TAG, "Interstitial failed to load: ${error.message}")
                    }
                }
            )
        }.onFailure {
            isLoadingInterstitial = false
            _isInterstitialReady.value = false
        }
    }

    fun preloadRewarded() {
        val ctx = appContext ?: return
        val unitId = AdMobConfig.rewardedUnitId ?: return
        if (rewardedAd != null || isLoadingRewarded) return
        isLoadingRewarded = true

        runCatching {
            val request = AdRequest.Builder().build()
            RewardedAd.load(
                ctx,
                unitId,
                request,
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                        isLoadingRewarded = false
                        _isRewardedReady.value = true
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedAd = null
                        isLoadingRewarded = false
                        _isRewardedReady.value = false
                        Log.d(TAG, "Rewarded ad failed to load: ${error.message}")
                    }
                }
            )
        }.onFailure {
            isLoadingRewarded = false
            _isRewardedReady.value = false
        }
    }

    fun onNaturalTransition(
        activity: Activity?,
        onComplete: () -> Unit
    ) {
        if (!AdMobConfig.isInterstitialConfigured) {
            onComplete()
            return
        }
        val now = System.currentTimeMillis()
        val ad = interstitialAd
        if (activity == null || activity.isFinishing || activity.isDestroyed || ad == null) {
            preloadInterstitial()
            onComplete()
            return
        }

        if (!pacingPolicy.recordTransitionAndShouldShow(now)) {
            onComplete()
            return
        }

        interstitialAd = null
        _isInterstitialReady.value = false
        pacingPolicy.markShown(now)

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                preloadInterstitial()
                onComplete()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                preloadInterstitial()
                onComplete()
            }
        }

        runCatching {
            ad.show(activity)
        }.onFailure {
            preloadInterstitial()
            onComplete()
        }
    }

    fun showRewardedAd(
        activity: Activity?,
        onRewardEarned: (amount: Int) -> Unit,
        onUnavailable: () -> Unit
    ) {
        val ad = rewardedAd
        if (activity == null || activity.isFinishing || activity.isDestroyed || ad == null) {
            preloadRewarded()
            onUnavailable()
            return
        }

        rewardedAd = null
        _isRewardedReady.value = false

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                preloadRewarded()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                preloadRewarded()
                onUnavailable()
            }
        }

        runCatching {
            ad.show(activity) { rewardItem ->
                onRewardEarned(rewardItem.amount.coerceAtLeast(1))
            }
        }.onFailure {
            preloadRewarded()
            onUnavailable()
        }
    }
}
