package com.quickconvert.calc.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.quickconvert.calc.ads.AdConfigRepository
import com.quickconvert.calc.ads.AdsInitializer
import com.quickconvert.calc.ads.InterstitialManager
import com.quickconvert.calc.ads.LocalDefaultAdConfigRepository
import com.quickconvert.calc.ads.NativeAdProvider
import com.quickconvert.calc.data.history.HistoryReloadBus
import com.quickconvert.calc.data.history.HistoryRepository
import com.quickconvert.calc.data.settings.SettingsRepository

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "quickconvert_prefs")

/** Simple manual DI container (no reflection, fast startup). */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val dataStore: DataStore<Preferences> = appContext.appDataStore

    val historyRepository = HistoryRepository(dataStore)
    val settingsRepository = SettingsRepository(dataStore)
    val reloadBus = HistoryReloadBus()

    val adConfigRepository: AdConfigRepository = LocalDefaultAdConfigRepository()
    val adsInitializer = AdsInitializer(appContext, adConfigRepository)
    val interstitialManager = InterstitialManager(appContext, adConfigRepository, adsInitializer)
    val nativeAdProvider = NativeAdProvider(appContext, adConfigRepository, adsInitializer)
}
