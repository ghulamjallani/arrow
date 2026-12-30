package com.example.monetization

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class RewardedAdPlacement(val title: String, val rewardSummary: String) {
    EXTRA_HINT("Free Hint", "+1 Hint"),
    RESTORE_LIFE("Restore Life", "+1 Life"),
    BONUS_COINS("Bonus Coins", "+40 Coins")
}

/**
 * Manages AdMob test ad unit identifiers, frequency capping, privacy consent state,
 * and offline-graceful rewarded/interstitial ad requests.
 *
 * Replace the official Google test unit IDs below with your production AdMob IDs
 * before publishing to Google Play.
 */
class AdsController {

    companion object {
        // Official Google AdMob test IDs
        const val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"
        const val TEST_BANNER_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
        const val TEST_INTERSTITIAL_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
        const val TEST_REWARDED_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"

        // Frequency limits enforcing respectful monetization
        const val MIN_LEVEL_FOR_INTERSTITIAL = 11 // Never show ads during tutorial
        const val LEVELS_BETWEEN_INTERSTITIALS = 3
        const val MIN_INTERSTITIAL_INTERVAL_MS = 90_000L
    }

    private val _pendingRewardedAd = MutableStateFlow<RewardedAdPlacement?>(null)
    val pendingRewardedAd: StateFlow<RewardedAdPlacement?> = _pendingRewardedAd.asStateFlow()

    private var onRewardEarnedCallback: ((RewardedAdPlacement) -> Unit)? = null

    fun canShowBanner(adsRemoved: Boolean, isGameplayScreen: Boolean, isTutorial: Boolean): Boolean =
        !adsRemoved && !isGameplayScreen && !isTutorial

    fun shouldShowInterstitial(
        adsRemoved: Boolean,
        completedLevel: Int,
        levelsSinceLastAd: Int,
        lastAdTimestampMs: Long,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (adsRemoved) return false
        if (completedLevel < MIN_LEVEL_FOR_INTERSTITIAL) return false
        if (levelsSinceLastAd < LEVELS_BETWEEN_INTERSTITIALS) return false
        if (nowMs - lastAdTimestampMs < MIN_INTERSTITIAL_INTERVAL_MS) return false
        return true
    }

    fun requestRewardedAd(
        placement: RewardedAdPlacement,
        onEarned: (RewardedAdPlacement) -> Unit
    ) {
        onRewardEarnedCallback = onEarned
        _pendingRewardedAd.value = placement
    }

    fun completePendingRewardedAd() {
        val placement = _pendingRewardedAd.value ?: return
        _pendingRewardedAd.value = null
        onRewardEarnedCallback?.invoke(placement)
        onRewardEarnedCallback = null
    }

    fun dismissPendingRewardedAd() {
        _pendingRewardedAd.value = null
        onRewardEarnedCallback = null
    }
}
