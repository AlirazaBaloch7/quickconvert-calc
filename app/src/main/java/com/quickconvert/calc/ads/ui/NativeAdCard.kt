package com.quickconvert.calc.ads.ui

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView
import com.quickconvert.calc.ads.NativeAdState

/**
 * Slot used inside lists. Shows a shimmer while loading and collapses to nothing when disabled/failed.
 * The ad itself is preloaded by NativeAdProvider, never inside item composition.
 */
@Composable
fun NativeAdSlot(state: NativeAdState, slotIndex: Int, modifier: Modifier = Modifier) {
    when (state) {
        NativeAdState.Disabled, NativeAdState.Failed -> Unit
        NativeAdState.Loading -> ShimmerAdCard(modifier)
        is NativeAdState.Loaded -> state.ads.getOrNull(slotIndex)?.let { NativeAdCard(it, modifier) }
    }
}

private data class NativeColors(val title: Int, val body: Int, val accent: Int, val onAccent: Int, val badge: Int)

/** Material 3 styled card wrapping a classic NativeAdView. */
@Composable
fun NativeAdCard(ad: NativeAd, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val colors = NativeColors(
        title = scheme.onSurface.toArgb(),
        body = scheme.onSurfaceVariant.toArgb(),
        accent = scheme.primary.toArgb(),
        onAccent = scheme.onPrimary.toArgb(),
        badge = scheme.tertiary.toArgb(),
    )
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainerHigh)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { ctx -> buildNativeAdView(ctx, colors) },
            update = { view -> bindNativeAd(view, ad) }
        )
    }
}

private fun Context.dp(value: Int): Int =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

private fun buildNativeAdView(context: Context, colors: NativeColors): NativeAdView {
    val adView = NativeAdView(context)
    val root = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(context.dp(16), context.dp(14), context.dp(16), context.dp(14))
    }

    val header = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    val icon = ImageView(context).apply {
        layoutParams = LinearLayout.LayoutParams(context.dp(40), context.dp(40)).apply { marginEnd = context.dp(12) }
        scaleType = ImageView.ScaleType.CENTER_CROP
    }
    val texts = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
    }
    val badge = TextView(context).apply {
        text = "Ad"
        setTextColor(colors.onAccent)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
        setPadding(context.dp(6), context.dp(1), context.dp(6), context.dp(1))
        background = GradientDrawable().apply {
            cornerRadius = context.dp(4).toFloat()
            setColor(colors.badge)
        }
    }
    val headline = TextView(context).apply {
        setTextColor(colors.title)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
    }
    val body = TextView(context).apply {
        setTextColor(colors.body)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
    }
    texts.addView(badge, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    texts.addView(headline)
    header.addView(icon)
    header.addView(texts)

    val cta = Button(context).apply {
        isAllCaps = false
        setTextColor(colors.onAccent)
        background = GradientDrawable().apply {
            cornerRadius = context.dp(20).toFloat()
            setColor(colors.accent)
        }
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, context.dp(40)).apply {
            topMargin = context.dp(12)
        }
    }

    root.addView(header)
    root.addView(body, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
        topMargin = context.dp(8)
    })
    root.addView(cta)
    adView.addView(root)

    adView.iconView = icon
    adView.headlineView = headline
    adView.bodyView = body
    adView.callToActionView = cta
    return adView
}

private fun bindNativeAd(view: NativeAdView, ad: NativeAd) {
    (view.headlineView as? TextView)?.text = ad.headline
    (view.bodyView as? TextView)?.apply {
        text = ad.body
        visibility = if (ad.body.isNullOrBlank()) android.view.View.GONE else android.view.View.VISIBLE
    }
    (view.callToActionView as? Button)?.apply {
        text = ad.callToAction
        visibility = if (ad.callToAction.isNullOrBlank()) android.view.View.GONE else android.view.View.VISIBLE
    }
    (view.iconView as? ImageView)?.apply {
        val drawable = ad.icon?.drawable
        setImageDrawable(drawable)
        visibility = if (drawable == null) android.view.View.GONE else android.view.View.VISIBLE
    }
    view.setNativeAd(ad)
}
