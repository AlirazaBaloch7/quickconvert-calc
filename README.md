# QuickConvert & Calc

Offline-first Android utility app: unit converter, everyday calculators and local history.
Kotlin · Jetpack Compose · Material 3 · MVVM + StateFlow · minSdk 26.

## Features
- **Converter**: Length, Weight, Temperature, Area, Speed, Volume, Data Storage. Live result, swap, copy, save to history.
- **Calculators**: Discount (price, % off, tax), Tip & Bill Splitter, Percentage (X% of Y, % change).
- **History**: last 20 results in DataStore. Tap to reload, swipe or tap to delete, clear all.
- **Settings**: System / Light / Dark theme, privacy policy link, rate, share, app version.
- Fast SplashScreen API entry (no artificial delay), edge-to-edge, dynamic color on Android 12+.
- **No dangerous permissions.** No login, works fully offline.

## Project structure
```
app/src/main/java/com/quickconvert/calc/
├── QuickConvertApp.kt / MainActivity.kt / MainViewModel.kt
├── di/AppContainer.kt                 manual DI
├── ads/
│   ├── AdConfig.kt                    AdConfig, RemoteAdFlags, AdConfigRepository, LocalDefaultAdConfigRepository
│   ├── AdManager.kt                   AdsInitializer, InterstitialManager, NativeAdProvider
│   └── ui/ Shimmer.kt, FlexibleBanner.kt, NativeAdCard.kt
├── data/history/                      HistoryEntry, HistoryRepository (DataStore + JSON), HistoryReloadBus
├── data/settings/SettingsRepository.kt
├── domain/converter/Units.kt          unit catalog + ConverterEngine
├── domain/calculators/Calculators.kt
├── util/NumberFormatter.kt            regex-free sanitize/format
└── ui/ theme, navigation, components, converter, calculators, history, settings
```

## Ads (off by default)
All ad surfaces use Google's official **test** IDs and every flag defaults to `false`
(`adsMasterEnabled`, `bannerEnabled`, `nativeEnabled`, `interstitialEnabled`, `interstitialOnSplashEnabled`;
cooldown 60 s, interval 3 actions). The SDK is not even initialized while the master flag is off.

To turn them on later, wire Firebase Remote Config at the `// TODO: Wire Firebase Remote Config fetchAndActivate here`
hook in `LocalDefaultAdConfigRepository.refresh()`. UI code only reads `AdConfigRepository.flags`, so nothing else changes.

- Banner: anchored adaptive, sized to container width, height reserved only while loading/visible.
- Native: preloaded pool outside composition, inserted every 5 history rows (`contentType = "native_ad"`) and between calculators.
- Interstitial: preload, cooldown, action counter, optional post-splash trigger.

## Build
CI builds a debug APK on every push to `main` (GitHub Actions → artifact `QuickConvertCalc-debug-apk`).
Locally: `./gradlew assembleDebug` (JDK 17).

## Before publishing on Google Play
1. Change `applicationId` in `app/build.gradle.kts` to your own package.
2. Replace AdMob test IDs (manifest `admob_app_id` and `AdConfig`) with your real ones.
3. Host a privacy policy and set `PRIVACY_POLICY_URL` in `SettingsScreen.kt`.
4. In Play Console, declare Advertising ID use (the Ads SDK adds the normal `AD_ID` permission) and fill in Data safety.
5. Create a signing key and build a release bundle: `./gradlew bundleRelease`.
