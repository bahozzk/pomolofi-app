package com.bahoz.pomolofi.monetization

import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.bahoz.pomolofi.R
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView

@Composable
fun NativeAdViewWrapper(
    modifier: Modifier = Modifier,
    adUnitId: String = AdManager.NATIVE_ID,
    layoutRes: Int = R.layout.ad_unified
) {
    val context = LocalContext.current
    var nativeAd by remember { mutableStateOf<NativeAd?>(null) }
    var adLoaded by remember { mutableStateOf(false) }

    LaunchedEffect(adUnitId) {
        val adLoader = AdLoader.Builder(context, adUnitId)
            .forNativeAd { ad : NativeAd ->
                nativeAd = ad
                adLoaded = true
            }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(adError: LoadAdError) {
                    adLoaded = false
                }
            })
            .withNativeAdOptions(NativeAdOptions.Builder().build())
            .build()
        adLoader.loadAd(AdRequest.Builder().build())
    }

    if (adLoaded && nativeAd != null) {
        Card(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            )
        ) {
            AndroidView(
                factory = { ctx ->
                    val adView = LayoutInflater.from(ctx).inflate(layoutRes, null) as NativeAdView
                    populateNativeAdView(nativeAd!!, adView)
                    adView
                },
                modifier = Modifier.fillMaxWidth(),
                update = { adView ->
                    populateNativeAdView(nativeAd!!, adView)
                }
            )
        }
    }
}

private fun populateNativeAdView(nativeAd: NativeAd, adView: NativeAdView) {
    adView.headlineView = adView.findViewById(R.id.ad_headline)
    adView.bodyView = adView.findViewById(R.id.ad_body)
    adView.callToActionView = adView.findViewById(R.id.ad_call_to_action)
    adView.iconView = adView.findViewById(R.id.ad_app_icon)
    adView.priceView = adView.findViewById(R.id.ad_price)
    adView.starRatingView = adView.findViewById(R.id.ad_stars)
    adView.storeView = adView.findViewById(R.id.ad_store)
    adView.advertiserView = adView.findViewById(R.id.ad_advertiser)
    adView.mediaView = adView.findViewById(R.id.ad_media)

    if (adView.headlineView != null) {
        (adView.headlineView as TextView).text = nativeAd.headline
    }

    if (nativeAd.body == null) {
        adView.bodyView?.visibility = View.INVISIBLE
    } else {
        adView.bodyView?.visibility = View.VISIBLE
        if (adView.bodyView is TextView) {
            (adView.bodyView as TextView).text = nativeAd.body
        }
    }

    if (nativeAd.callToAction == null) {
        adView.callToActionView?.visibility = View.INVISIBLE
    } else {
        adView.callToActionView?.visibility = View.VISIBLE
        if (adView.callToActionView is Button) {
            (adView.callToActionView as Button).text = nativeAd.callToAction
        }
    }

    if (nativeAd.icon == null) {
        adView.iconView?.visibility = View.GONE
    } else {
        if (adView.iconView is ImageView) {
            (adView.iconView as ImageView).setImageDrawable(nativeAd.icon?.drawable)
        }
        adView.iconView?.visibility = View.VISIBLE
    }

    if (nativeAd.price == null) {
        adView.priceView?.visibility = View.INVISIBLE
    } else {
        adView.priceView?.visibility = View.VISIBLE
        if (adView.priceView is TextView) {
            (adView.priceView as TextView).text = nativeAd.price
        }
    }

    if (nativeAd.store == null) {
        adView.storeView?.visibility = View.INVISIBLE
    } else {
        adView.storeView?.visibility = View.VISIBLE
        if (adView.storeView is TextView) {
            (adView.storeView as TextView).text = nativeAd.store
        }
    }

    if (nativeAd.starRating == null) {
        adView.starRatingView?.visibility = View.INVISIBLE
    } else {
        if (adView.starRatingView is RatingBar) {
            (adView.starRatingView as RatingBar).rating = nativeAd.starRating!!.toFloat()
        }
        adView.starRatingView?.visibility = View.VISIBLE
    }

    if (nativeAd.advertiser == null) {
        adView.advertiserView?.visibility = View.INVISIBLE
    } else {
        if (adView.advertiserView is TextView) {
            (adView.advertiserView as TextView).text = nativeAd.advertiser
        }
        adView.advertiserView?.visibility = View.VISIBLE
    }

    adView.setNativeAd(nativeAd)
}
