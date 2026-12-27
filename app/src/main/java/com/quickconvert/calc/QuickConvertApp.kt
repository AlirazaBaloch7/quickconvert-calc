package com.quickconvert.calc

import android.app.Application
import com.quickconvert.calc.di.AppContainer

class QuickConvertApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Ads SDK is only initialized when the master flag is ON (currently OFF by default).
        container.adsInitializer.initializeIfEnabled()
    }
}
