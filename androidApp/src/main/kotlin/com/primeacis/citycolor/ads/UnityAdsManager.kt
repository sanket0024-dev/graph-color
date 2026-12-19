package com.primeacis.citycolor.ads

import android.app.Activity
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.primeacis.citycolor.BuildConfig
import com.unity3d.ads.IUnityAdsInitializationListener
import com.unity3d.ads.IUnityAdsLoadListener
import com.unity3d.ads.IUnityAdsShowListener
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsShowOptions
import com.unity3d.services.banners.BannerErrorInfo
import com.unity3d.services.banners.BannerView
import com.unity3d.services.banners.UnityBannerSize

/**
 * Unity Ads interstitial, rewarded and banner singleton — Primeacis's primary ad network (AdMob
 * account is not currently approved; see the android-puzzle-game skill).
 * The interstitial follows the iOS rule ([afterWin]); [Banner]
 * sits at the bottom of every screen after the splash.
 *
 * Logs every lifecycle event, and debuggable builds also Toast them — the
 * SDK's failures are silent otherwise, so "no ad appears" would give nothing
 * to debug. See the integrate-unity-ads skill.
 */
object UnityAdsManager {
    private const val GAME_ID = "800380904"
    private const val PLACEMENT_INTERSTITIAL = "BP_Interstitial_Android"
    private const val PLACEMENT_BANNER = "BP_Banner_Android"
    private const val PLACEMENT_REWARDED = "BP_Rewarded_Android"
    private const val TAG = "UnityAdsManager"

    // Derived, never hand-flipped: debug/sideloaded builds -> test ads, release builds -> real ads.
    // `val`, not `const val`: BuildConfig.DEBUG isn't a compile-time constant in the generated class.
    private val TEST_MODE = BuildConfig.DEBUG

    // Same pacing as iOS: from the 4th level, every 3rd won level the player leaves.
    private const val FIRST_AD_LEVEL = 3
    private const val EVERY = 3
    private var wins = 0

    // Every 3rd hint of one game is paid for with a rewarded ad.
    private const val HINTS_PER_AD = 3
    @Volatile
    private var rewardedLoaded = false
    private var rewardShowing = false

    @Volatile
    private var interstitialLoaded = false
    private var initialized by mutableStateOf(false)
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
                initialized = true
                loadInterstitial()
                loadRewarded()
            }

            override fun onInitializationFailed(error: UnityAds.UnityAdsInitializationError, message: String) {
                note("INIT FAILED: $error — $message")
            }
        })
    }

    /** Keeps its 50 dp even before an ad arrives, so a late load never shifts buttons under a finger. */
    @Composable
    fun Banner(modifier: Modifier = Modifier) {
        if (!BuildConfig.ADS_ENABLED) return
        val activity = LocalContext.current as? Activity ?: return
        Box(modifier = modifier.fillMaxWidth().height(50.dp), contentAlignment = Alignment.Center) {
            if (!initialized) return@Box
            AndroidView(
                modifier = Modifier.size(width = 320.dp, height = 50.dp),
                factory = {
                    BannerView(activity, PLACEMENT_BANNER, UnityBannerSize(320, 50)).apply {
                        listener = object : BannerView.Listener() {
                            override fun onBannerLoaded(bannerAdView: BannerView) = note("banner loaded")
                            override fun onBannerFailedToLoad(bannerAdView: BannerView, errorInfo: BannerErrorInfo) =
                                note("BANNER FAILED: ${errorInfo.errorCode} — ${errorInfo.errorMessage}")
                        }
                        load()
                    }
                },
                onRelease = { it.destroy() }
            )
        }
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

    fun hintNeedsAd(hintsGiven: Int): Boolean =
        BuildConfig.ADS_ENABLED && (hintsGiven + 1) % HINTS_PER_AD == 0

    private fun loadRewarded() {
        UnityAds.load(
            PLACEMENT_REWARDED,
            object : IUnityAdsLoadListener {
                override fun onUnityAdsAdLoaded(placementId: String) {
                    rewardedLoaded = true
                    note("ad loaded for $placementId")
                }

                override fun onUnityAdsFailedToLoad(
                    placementId: String,
                    error: UnityAds.UnityAdsLoadError,
                    message: String
                ) {
                    rewardedLoaded = false
                    note("LOAD FAILED for $placementId: $error — $message")
                }
            }
        )
    }

    /**
     * Runs [onHint], behind a rewarded ad when this is a paid hint. Skipping the ad gives no hint;
     * no ad to show (offline, not loaded, show failure) gives it free.
     */
    fun forHint(activity: Activity, hintsGiven: Int, onHint: () -> Unit) {
        if (rewardShowing) return
        if (!hintNeedsAd(hintsGiven)) return onHint()
        if (!rewardedLoaded) {
            note("no rewarded ad ready. Last status: $lastStatus")
            onHint()
            // Only once init has finished; before that the SDK cannot load.
            if (initialized) loadRewarded()
            return
        }
        rewardedLoaded = false
        rewardShowing = true
        UnityAds.show(
            activity,
            PLACEMENT_REWARDED,
            UnityAdsShowOptions(),
            object : IUnityAdsShowListener {
                override fun onUnityAdsShowStart(placementId: String) {}
                override fun onUnityAdsShowClick(placementId: String) {}

                override fun onUnityAdsShowComplete(
                    placementId: String,
                    state: UnityAds.UnityAdsShowCompletionState
                ) {
                    rewardShowing = false
                    loadRewarded()
                    if (state == UnityAds.UnityAdsShowCompletionState.COMPLETED) onHint()
                }

                override fun onUnityAdsShowFailure(
                    placementId: String,
                    error: UnityAds.UnityAdsShowError,
                    message: String
                ) {
                    note("SHOW FAILED for $placementId: $error — $message")
                    rewardShowing = false
                    loadRewarded()
                    onHint()
                }
            }
        )
    }

    /** Call when the player leaves a won game (Next or Home). Always ends in [onDone]. */
    fun afterWin(activity: Activity, levelIndex: Int, onDone: () -> Unit) {
        if (levelIndex < FIRST_AD_LEVEL) return onDone()
        wins++
        if (wins % EVERY == 0) showInterstitial(activity, onDone) else onDone()
    }

    /** Shows the interstitial if ready; always calls [onDismissed] so the caller never blocks. */
    private fun showInterstitial(activity: Activity, onDismissed: () -> Unit) {
        if (!BuildConfig.ADS_ENABLED) {
            onDismissed()
            return
        }
        if (!interstitialLoaded) {
            // Includes WHY (the last init/load status), so one toast is enough to diagnose.
            note("no ad ready when one was due. Last status: $lastStatus")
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
