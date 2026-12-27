package com.quickconvert.calc.ads.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.quickconvert.calc.ads.AdConfig
import com.quickconvert.calc.ads.AdsInitializer
import com.quickconvert.calc.ads.RemoteAdFlags

private enum class BannerState { Loading, Loaded, Failed }

/**
 * Anchored adaptive ("flexible") banner sized to the current container width.
 * Height is reserved only while loading/visible; on failure or when disabled it takes zero space.
 */
@Composable
fun FlexibleBanner(
    flags: RemoteAdFlags,
    adsInitializer: AdsInitializer,
    modifier: Modifier = Modifier,
) {
    if (!flags.bannerActive) return

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val context = LocalContext.current
        val widthDp = maxWidth.value.toInt().coerceAtLeast(1)
        val adSize = remember(widthDp) {
            AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp)
        }
        val state = remember(widthDp) { mutableStateOf(BannerState.Loading) }
        val adView = remember(widthDp) {
            adsInitializer.ensureInitialized()
            AdView(context).apply {
                setAdSize(adSize)
                adUnitId = AdConfig.BANNER_UNIT_ID
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        state.value = BannerState.Loaded
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        state.value = BannerState.Failed
                    }
                }
                loadAd(AdRequest.Builder().build())
            }
        }
        DisposableEffect(adView) {
            onDispose { adView.destroy() }
        }

        if (state.value != BannerState.Failed) {
            val height = adSize.height.dp
            Box(Modifier.fillMaxWidth().height(height)) {
                AndroidView(
                    factory = { adView },
                    modifier = Modifier.fillMaxWidth().height(height)
                )
                if (state.value == BannerState.Loading) {
                    Box(Modifier.matchParentSize().shimmer())
                }
            }
        }
    }
}
