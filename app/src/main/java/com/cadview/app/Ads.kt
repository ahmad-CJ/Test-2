package com.cadview.app

import android.content.Context
import android.util.Log
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize
import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAd
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** TEST ads only. Replace both IDs with your own AdMob IDs before publishing, and add UMP consent for EEA/UK users. */
object Ads {
    const val ENABLED = true
    const val APP_ID = "ca-app-pub-3940256099942544~3347511713"      // Google sample app id
    const val BANNER_ID = "ca-app-pub-3940256099942544/9214589741"   // Google test banner unit

    fun init(ctx: Context) {
        if (!ENABLED) return
        CoroutineScope(Dispatchers.IO).launch {   // must not run on the main thread
            MobileAds.initialize(ctx, InitializationConfig.Builder(APP_ID).build()) { }
        }
    }
}

@Composable
fun AdBanner(modifier: Modifier = Modifier) {
    if (!Ads.ENABLED || LocalInspectionMode.current) return
    val ctx = LocalContext.current
    val adView = remember { AdView(ctx) }
    LaunchedEffect(Unit) {
        val dm = ctx.resources.displayMetrics
        val wDp = (dm.widthPixels / dm.density).toInt()
        val size = AdSize.getLargeAnchoredAdaptiveBannerAdSize(ctx, wDp)
        adView.loadAd(
            BannerAdRequest.Builder(Ads.BANNER_ID, size).build(),
            object : AdLoadCallback<BannerAd> {
                override fun onAdLoaded(ad: BannerAd) { Log.d("Ads", "Banner loaded") }
                override fun onAdFailedToLoad(adError: LoadAdError) { Log.w("Ads", "Banner failed: $adError") }
            }
        )
    }
    DisposableEffect(Unit) { onDispose { adView.destroy() } }
    AndroidView(modifier = modifier.fillMaxWidth().wrapContentHeight(), factory = { adView })
}
