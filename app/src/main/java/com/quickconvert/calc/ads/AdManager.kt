package com.quickconvert.calc.ads

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicBoolean

/** Initializes the Mobile Ads SDK once, off the main thread, and only when ads are enabled. */
class AdsInitializer(
    private val appContext: Context,
    private val configRepository: AdConfigRepository,
) {
    private val started = AtomicBoolean(false)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun initializeIfEnabled() {
        if (configRepository.flags.value.adsMasterEnabled) ensureInitialized()
    }

    fun ensureInitialized() {
        if (!started.compareAndSet(false, true)) return
        scope.launch { MobileAds.initialize(appContext) {} }
    }
}

/**
 * Interstitial controller: preloading, cooldown timer, action counter and safe Activity presentation.
 * Every entry point is gated by [RemoteAdFlags.interstitialActive] (currently false).
 * All calls are expected on the main thread.
 */
class InterstitialManager(
    private val appContext: Context,
    private val configRepository: AdConfigRepository,
    private val adsInitializer: AdsInitializer,
) {
    private var interstitialAd: InterstitialAd? = null
    private var isLoading = false
    private var isShowing = false
    private var lastShownAtMs = 0L
    private var actionCount = 0

    private var entryActivity: WeakReference<Activity>? = null
    private var entryDeadlineMs = 0L

    private val flags: RemoteAdFlags get() = configRepository.flags.value

    fun preload() {
        if (!flags.interstitialActive || interstitialAd != null || isLoading) return
        adsInitializer.ensureInitialized()
        isLoading = true
        InterstitialAd.load(
            appContext,
            AdConfig.INTERSTITIAL_UNIT_ID,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                    isLoading = false
                    showPendingEntryIfStillValid()
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialAd = null
                    isLoading = false
                    entryActivity = null
                }
            }
        )
    }

    /** Call after a meaningful user action (e.g. saving a result). */
    fun onActionCompleted(activity: Activity) {
        val f = flags
        if (!f.interstitialActive) return
        actionCount++
        if (actionCount >= f.interstitialActionInterval.coerceAtLeast(1) && cooldownPassed(f)) {
            if (show(activity)) actionCount = 0
        } else {
            preload()
        }
    }

    /** Optional post-splash trigger. Shows only if an ad is ready within a short window. */
    fun maybeShowOnEntry(activity: Activity) {
        val f = flags
        if (!f.interstitialActive || !f.interstitialOnSplashEnabled) return
        entryActivity = WeakReference(activity)
        entryDeadlineMs = SystemClock.elapsedRealtime() + ENTRY_WINDOW_MS
        if (interstitialAd != null) showPendingEntryIfStillValid() else preload()
    }

    private fun showPendingEntryIfStillValid() {
        val activity = entryActivity?.get() ?: return
        entryActivity = null
        if (SystemClock.elapsedRealtime() <= entryDeadlineMs) show(activity)
    }

    private fun cooldownPassed(f: RemoteAdFlags): Boolean {
        if (lastShownAtMs == 0L) return true
        return SystemClock.elapsedRealtime() - lastShownAtMs >= f.interstitialCooldownSeconds * 1000L
    }

    private fun show(activity: Activity): Boolean {
        val ad = interstitialAd
        if (ad == null) {
            preload()
            return false
        }
        if (isShowing || activity.isFinishing || activity.isDestroyed) return false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                interstitialAd = null
            }

            override fun onAdDismissedFullScreenContent() {
                isShowing = false
                lastShownAtMs = SystemClock.elapsedRealtime()
                preload()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                isShowing = false
                interstitialAd = null
                preload()
            }
        }
        isShowing = true
        ad.show(activity)
        return true
    }

    private companion object {
        const val ENTRY_WINDOW_MS = 4_000L
    }
}

sealed interface NativeAdState {
    data object Disabled : NativeAdState
    data object Loading : NativeAdState
    data class Loaded(val ads: List<NativeAd>) : NativeAdState
    data object Failed : NativeAdState
}

/**
 * Preloads a small pool of native ads OUTSIDE of list composition, so scrolling never inflates or loads ads.
 * Each ad slot in a list uses its own ad from the pool (a NativeAd must not be bound to two views at once).
 */
class NativeAdProvider(
    private val appContext: Context,
    private val configRepository: AdConfigRepository,
    private val adsInitializer: AdsInitializer,
) {
    private val _state = MutableStateFlow<NativeAdState>(NativeAdState.Disabled)
    val state: StateFlow<NativeAdState> = _state.asStateFlow()

    private val collected = mutableListOf<NativeAd>()

    fun preload(count: Int = MAX_POOL) {
        if (!configRepository.flags.value.nativeActive) {
            _state.value = NativeAdState.Disabled
            return
        }
        val current = _state.value
        if (current is NativeAdState.Loading || current is NativeAdState.Loaded) return
        adsInitializer.ensureInitialized()
        _state.value = NativeAdState.Loading
        collected.clear()
        lateinit var loader: AdLoader
        loader = AdLoader.Builder(appContext, AdConfig.NATIVE_UNIT_ID)
            .forNativeAd { ad ->
                collected += ad
                if (!loader.isLoading) _state.value = NativeAdState.Loaded(collected.toList())
            }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) {
                    if (!loader.isLoading) {
                        _state.value = if (collected.isEmpty()) NativeAdState.Failed
                        else NativeAdState.Loaded(collected.toList())
                    }
                }
            })
            .withNativeAdOptions(NativeAdOptions.Builder().build())
            .build()
        loader.loadAds(AdRequest.Builder().build(), count.coerceIn(1, MAX_POOL))
    }

    fun destroy() {
        collected.forEach { it.destroy() }
        collected.clear()
        _state.value = NativeAdState.Disabled
    }

    private companion object {
        const val MAX_POOL = 4
    }
}
