package com.quickconvert.calc.ads

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Central place for ad unit IDs. These are Google's official TEST IDs.
 * Swap them for your real IDs (or serve them from Remote Config) before release.
 */
object AdConfig {
    const val APP_ID = "ca-app-pub-3940256099942544~3347511713"
    const val BANNER_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
    const val NATIVE_UNIT_ID = "ca-app-pub-3940256099942544/2247696110"
    const val INTERSTITIAL_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"

    /** Insert a native ad after every N history rows. */
    const val NATIVE_HISTORY_INTERVAL = 5
}

/** Remote-config-ready flags. Every ad surface is OFF by default. */
data class RemoteAdFlags(
    val adsMasterEnabled: Boolean = false,
    val bannerEnabled: Boolean = false,
    val nativeEnabled: Boolean = false,
    val interstitialEnabled: Boolean = false,
    val interstitialOnSplashEnabled: Boolean = false,
    val interstitialCooldownSeconds: Long = 60L,
    val interstitialActionInterval: Int = 3,
) {
    val bannerActive: Boolean get() = adsMasterEnabled && bannerEnabled
    val nativeActive: Boolean get() = adsMasterEnabled && nativeEnabled
    val interstitialActive: Boolean get() = adsMasterEnabled && interstitialEnabled
}

/** Source of ad flags. UI code only depends on this interface. */
interface AdConfigRepository {
    val flags: StateFlow<RemoteAdFlags>
    suspend fun refresh()
}

/**
 * Local defaults (all OFF). Replace or extend with a Firebase-backed implementation later.
 */
class LocalDefaultAdConfigRepository(
    defaults: RemoteAdFlags = RemoteAdFlags()
) : AdConfigRepository {

    private val _flags = MutableStateFlow(defaults)
    override val flags: StateFlow<RemoteAdFlags> = _flags.asStateFlow()

    override suspend fun refresh() {
        // TODO: Wire Firebase Remote Config fetchAndActivate here
        // val rc = Firebase.remoteConfig
        // rc.fetchAndActivate().await()
        // _flags.value = RemoteAdFlags(
        //     adsMasterEnabled = rc.getBoolean("ads_master_enabled"),
        //     bannerEnabled = rc.getBoolean("banner_enabled"),
        //     nativeEnabled = rc.getBoolean("native_enabled"),
        //     interstitialEnabled = rc.getBoolean("interstitial_enabled"),
        //     interstitialOnSplashEnabled = rc.getBoolean("interstitial_on_splash_enabled"),
        //     interstitialCooldownSeconds = rc.getLong("interstitial_cooldown_seconds"),
        //     interstitialActionInterval = rc.getLong("interstitial_action_interval").toInt(),
        // )
    }

    /** Handy for local testing: flip flags at runtime. */
    fun override(flags: RemoteAdFlags) {
        _flags.value = flags
    }
}
