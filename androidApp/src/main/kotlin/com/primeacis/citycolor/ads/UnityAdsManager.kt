package com.primeacis.citycolor.ads

import android.app.Activity
import android.content.Context
import com.unity3d.ads.IUnityAdsInitializationListener
import com.unity3d.ads.IUnityAdsLoadListener
import com.unity3d.ads.IUnityAdsShowListener
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsShowOptions

/**
 * Unity Ads interstitial singleton — Primeacis's primary ad network (AdMob
 * account is not currently approved; see the android-puzzle-game skill).
 * Shown when the user taps Home from the win overlay.
 *
 * v1 ships with this in TEST_MODE — see PLAN.md §3/§7a. Going live is a
 * post-launch task: create a City Color project in the Unity Dashboard
 * (Monetization → Platforms), replace [GAME_ID], flip [TEST_MODE] to false.
 */
object UnityAdsManager {
    private const val GAME_ID = "REPLACE_WITH_CITYCOLOR_UNITY_GAME_ID"
    private const val PLACEMENT_INTERSTITIAL = "Interstitial_Android"
    private const val TEST_MODE = true

    private var interstitialLoaded = false

    fun init(context: Context) {
        UnityAds.initialize(context, GAME_ID, TEST_MODE, object : IUnityAdsInitializationListener {
            override fun onInitializationComplete() {
                loadInterstitial()
            }

            override fun onInitializationFailed(error: UnityAds.UnityAdsInitializationError, message: String) {}
        })
    }

    private fun loadInterstitial() {
        UnityAds.load(
            PLACEMENT_INTERSTITIAL,
            object : IUnityAdsLoadListener {
                override fun onUnityAdsAdLoaded(placementId: String) {
                    interstitialLoaded = true
                }

                override fun onUnityAdsFailedToLoad(
                    placementId: String,
                    error: UnityAds.UnityAdsLoadError,
                    message: String
                ) {
                    interstitialLoaded = false
                }
            }
        )
    }

    /** Shows the interstitial if ready; always calls [onDismissed] so the caller never blocks. */
    fun showInterstitial(activity: Activity, onDismissed: () -> Unit) {
        if (!interstitialLoaded) {
            onDismissed()
            loadInterstitial()
            return
        }
        interstitialLoaded = false
        UnityAds.show(
            activity,
            PLACEMENT_INTERSTITIAL,
            UnityAdsShowOptions(),
            object : IUnityAdsShowListener {
                override fun onUnityAdsShowStart(placementId: String) {}
                override fun onUnityAdsShowClick(placementId: String) {}

                override fun onUnityAdsShowComplete(
                    placementId: String,
                    state: UnityAds.UnityAdsShowCompletionState
                ) {
                    loadInterstitial()
                    onDismissed()
                }

                override fun onUnityAdsShowFailure(
                    placementId: String,
                    error: UnityAds.UnityAdsShowError,
                    message: String
                ) {
                    loadInterstitial()
                    onDismissed()
                }
            }
        )
    }
}
