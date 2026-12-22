package com.bahoz.pomolofi

import android.app.Application
import com.bahoz.pomolofi.monetization.AdManager
import com.google.android.gms.ads.MobileAds

class PomoLofiApp : Application() {
    override fun onCreate() {
        super.onCreate()
        MobileAds.initialize(this) {
            AdManager.loadInterstitial(this)
            AdManager.loadRewardedAd(this)
        }
    }
}
