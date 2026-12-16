package com.rork.ballsurge.ads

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
import com.rork.ballsurge.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicBoolean

object AdsManager {
    private const val TAG = "AdsManager"
    const val APP_ID = "ca-app-pub-6425144971599388~8354854851"
    private const val LIVE_INTERSTITIAL_ID = "ca-app-pub-6425144971599388/6154312902"
    private const val LIVE_REWARDED_ID = "ca-app-pub-6425144971599388/4409327253"
    private const val TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
    private const val TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"

    private val interstitialUnitId: String
        get() = if (BuildConfig.TEST_ADS) TEST_INTERSTITIAL_ID else LIVE_INTERSTITIAL_ID

    private val rewardedUnitId: String
        get() = if (BuildConfig.TEST_ADS) TEST_REWARDED_ID else LIVE_REWARDED_ID

    private val initialized = AtomicBoolean(false)
    private var appContext: Context? = null
    private var activityRef: WeakReference<Activity>? = null
    private var rewardedAd: RewardedAd? = null
    private var interstitialAd: InterstitialAd? = null

    private val _rewardedReady = MutableStateFlow(false)
    val rewardedReady: StateFlow<Boolean> = _rewardedReady.asStateFlow()

    fun init(activity: Activity) {
        attach(activity)
        appContext = activity.applicationContext
        if (!initialized.compareAndSet(false, true)) return
        runCatching {
            MobileAds.initialize(activity.applicationContext) {
                loadRewarded()
                loadInterstitial()
            }
        }.onFailure { err ->
            Log.w(TAG, "MobileAds init skipped: ${err.message}")
        }
    }

    fun attach(activity: Activity) {
        activityRef = WeakReference(activity)
        if (appContext == null) {
            appContext = activity.applicationContext
        }
    }

    fun loadRewarded() {
        val ctx = appContext ?: return
        runCatching {
            val request = AdRequest.Builder().build()
            RewardedAd.load(
                ctx,
                rewardedUnitId,
                request,
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                        _rewardedReady.value = true
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedAd = null
                        _rewardedReady.value = false
                        Log.d(TAG, "Rewarded failed to load: ${error.message}")
                    }
                }
            )
        }.onFailure {
            _rewardedReady.value = false
        }
    }

    fun loadInterstitial() {
        val ctx = appContext ?: return
        runCatching {
            val request = AdRequest.Builder().build()
            InterstitialAd.load(
                ctx,
                interstitialUnitId,
                request,
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        interstitialAd = null
                    }
                }
            )
        }
    }

    fun showRewarded(activity: Activity, onReward: () -> Unit) {
        attach(activity)
        val ad = rewardedAd
        if (ad == null) {
            // In debug/test builds or emulators without Play Services, grant reward cleanly
            if (BuildConfig.TEST_ADS) {
                onReward()
            }
            loadRewarded()
            return
        }
        runCatching {
            var rewarded = false
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    rewardedAd = null
                    _rewardedReady.value = false
                    loadRewarded()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    rewardedAd = null
                    _rewardedReady.value = false
                    loadRewarded()
                }
            }
            ad.show(activity) {
                if (!rewarded) {
                    rewarded = true
                    onReward()
                }
            }
        }.onFailure {
            rewardedAd = null
            _rewardedReady.value = false
            if (BuildConfig.TEST_ADS) {
                onReward()
            }
        }
    }

    fun maybeShowInterstitial(activity: Activity, isVip: Boolean, onDone: () -> Unit) {
        if (isVip) {
            onDone()
            return
        }
        val ad = interstitialAd
        if (ad == null) {
            loadInterstitial()
            onDone()
            return
        }
        runCatching {
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    interstitialAd = null
                    loadInterstitial()
                    onDone()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    interstitialAd = null
                    loadInterstitial()
                    onDone()
                }
            }
            ad.show(activity)
        }.onFailure {
            interstitialAd = null
            onDone()
        }
    }
}
