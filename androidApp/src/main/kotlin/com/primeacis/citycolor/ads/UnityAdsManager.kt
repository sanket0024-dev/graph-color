package com.primeacis.citycolor.ads

import android.app.Activity
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import com.primeacis.citycolor.BuildConfig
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
 * Logs every lifecycle event, and debuggable builds also Toast them — the
 * SDK's failures are silent otherwise, so "no ad appears" would give nothing
 * to debug. See the integrate-unity-ads skill.
 */
object UnityAdsManager {
    private const val GAME_ID = "800380904"
    private const val PLACEMENT_INTERSTITIAL = "BP_Interstitial_Android"
    private const val TAG = "UnityAdsManager"

    // Derived, never hand-flipped: debug/sideloaded builds -> test ads, release builds -> real ads.
    // `val`, not `const val`: BuildConfig.DEBUG isn't a compile-time constant in the generated class.
    private val TEST_MODE = BuildConfig.DEBUG

    @Volatile
    private var interstitialLoaded = false
    private lateinit var appContext: Context
    private var lastStatus = "init never completed (no callback received yet)"

    /** Logs everything; debuggable builds also Toast it. Release builds never Toast. */
    private fun note(message: String) {
        Log.d(TAG, message)
        if (!message.startsWith("no ad ready")) lastStatus = message
        if (appContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            Handler(Looper.getMainLooper()).post {
                Toast.makeText(appContext, "Ads: $message", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun init(context: Context) {
        appContext = context.applicationContext
        if (!BuildConfig.ADS_ENABLED) {
            Log.d(TAG, "ads disabled for this build")
            return
        }
        UnityAds.initialize(context, GAME_ID, TEST_MODE, object : IUnityAdsInitializationListener {
            override fun onInitializationComplete() {
                note("initialized (test mode=$TEST_MODE), loading $PLACEMENT_INTERSTITIAL")
                loadInterstitial()
            }

            override fun onInitializationFailed(error: UnityAds.UnityAdsInitializationError, message: String) {
                note("INIT FAILED: $error — $message")
            }
        })
    }

    private fun loadInterstitial() {
        UnityAds.load(
            PLACEMENT_INTERSTITIAL,
            object : IUnityAdsLoadListener {
                override fun onUnityAdsAdLoaded(placementId: String) {
                    interstitialLoaded = true
                    note("ad loaded for $placementId")
                }

                override fun onUnityAdsFailedToLoad(
                    placementId: String,
                    error: UnityAds.UnityAdsLoadError,
                    message: String
                ) {
                    interstitialLoaded = false
                    note("LOAD FAILED for $placementId: $error — $message")
                }
            }
        )
    }

    /** Shows the interstitial if ready; always calls [onDismissed] so the caller never blocks. */
    fun showInterstitial(activity: Activity, onDismissed: () -> Unit) {
        if (!BuildConfig.ADS_ENABLED) {
            onDismissed()
            return
        }
        if (!interstitialLoaded) {
            // Includes WHY (the last init/load status), so one toast is enough to diagnose.
            note("no ad ready when Home was tapped. Last status: $lastStatus")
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
                    note("SHOW FAILED for $placementId: $error — $message")
                    loadInterstitial()
                    onDismissed()
                }
            }
        )
    }
}
