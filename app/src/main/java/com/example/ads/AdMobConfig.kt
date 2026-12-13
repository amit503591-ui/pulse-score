package com.example.ads

import com.example.BuildConfig

/**
 * Central AdMob configuration & frequency-capping policy.
 *
 * - Release builds use the configured PulseScore AdMob App ID and Banner Ad Unit ID
 *   (`ca-app-pub-5875917381642383~8851776749` / `ca-app-pub-5875917381642383/9328233554`).
 * - Debug builds automatically enforce Google's official test ad unit IDs so local
 *   testing never triggers invalid-traffic AdMob policy violations on your live account.
 * - Optional Interstitial and Rewarded units only activate if their unit IDs are explicitly
 *   configured, preventing test ads from ever serving in production builds.
 */
object AdMobConfig {
    // Official Google AdMob Test Ad Unit IDs (used on DEBUG builds only)
    const val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"
    const val TEST_BANNER_UNIT_ID = "ca-app-pub-3940256099942544/9214589741"
    const val TEST_INTERSTITIAL_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
    const val TEST_REWARDED_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"

    // PulseScore Live AdMob IDs
    const val PRODUCTION_APP_ID = "ca-app-pub-5875917381642383~8851776749"
    const val PRODUCTION_BANNER_UNIT_ID = "ca-app-pub-5875917381642383/9328233554"

    val bannerUnitId: String
        get() = resolveUnitId(
            isDebug = BuildConfig.DEBUG,
            configuredId = BuildConfig.ADMOB_BANNER_UNIT_ID,
            testFallbackId = TEST_BANNER_UNIT_ID
        )

    val interstitialUnitId: String?
        get() = resolveOptionalUnitId(
            isDebug = BuildConfig.DEBUG,
            configuredId = BuildConfig.ADMOB_INTERSTITIAL_UNIT_ID,
            testFallbackId = TEST_INTERSTITIAL_UNIT_ID
        )

    val rewardedUnitId: String?
        get() = resolveOptionalUnitId(
            isDebug = BuildConfig.DEBUG,
            configuredId = BuildConfig.ADMOB_REWARDED_UNIT_ID,
            testFallbackId = TEST_REWARDED_UNIT_ID
        )

    val isInterstitialConfigured: Boolean
        get() = interstitialUnitId != null

    val isRewardedConfigured: Boolean
        get() = rewardedUnitId != null

    val isUsingTestAds: Boolean
        get() = BuildConfig.DEBUG || bannerUnitId == TEST_BANNER_UNIT_ID

    internal fun resolveUnitId(
        isDebug: Boolean,
        configuredId: String,
        testFallbackId: String
    ): String {
        if (isDebug) return testFallbackId
        val cleaned = configuredId.trim()
        return if (cleaned.startsWith("ca-app-pub-") && cleaned.contains("/")) {
            cleaned
        } else {
            testFallbackId
        }
    }

    internal fun resolveOptionalUnitId(
        isDebug: Boolean,
        configuredId: String,
        testFallbackId: String
    ): String? {
        val cleaned = configuredId.trim()
        val hasValidConfigured = cleaned.startsWith("ca-app-pub-") && cleaned.contains("/")
        if (!hasValidConfigured) return null
        return if (isDebug) testFallbackId else cleaned
    }
}

/**
 * Policy-compliant interstitial frequency cap:
 * - Never shows on app launch or first transitions
 * - Requires at least [minTransitionsBetweenAds] natural transitions
 * - Enforces a minimum [cooldownMillis] cooldown between interstitial impressions
 */
class InterstitialPacingPolicy(
    private val minTransitionsBetweenAds: Int = 3,
    private val cooldownMillis: Long = 180_000L // 3 minutes
) {
    private var transitionsSinceLastAd: Int = 0
    private var lastShownAtMillis: Long = 0L

    fun recordTransitionAndShouldShow(nowMillis: Long): Boolean {
        transitionsSinceLastAd += 1
        if (transitionsSinceLastAd < minTransitionsBetweenAds) {
            return false
        }
        val elapsed = nowMillis - lastShownAtMillis
        return lastShownAtMillis == 0L || elapsed >= cooldownMillis
    }

    fun markShown(nowMillis: Long) {
        transitionsSinceLastAd = 0
        lastShownAtMillis = nowMillis
    }
}
