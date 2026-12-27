package com.quickconvert.calc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quickconvert.calc.ui.QuickConvertRoot
import com.quickconvert.calc.ui.theme.QuickConvertTheme

class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels { MainViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // No artificial delay: splash stays only until the saved theme is read (a few ms).
        splash.setKeepOnScreenCondition { !mainViewModel.ready.value }

        val container = (application as QuickConvertApp).container

        setContent {
            val themeMode by mainViewModel.themeMode.collectAsStateWithLifecycle()
            QuickConvertTheme(themeMode = themeMode) {
                QuickConvertRoot(
                    container = container,
                    onActionCompleted = { container.interstitialManager.onActionCompleted(this) }
                )
            }
        }

        if (savedInstanceState == null) {
            // Optional post-splash interstitial. Gated by interstitialEnabled + interstitialOnSplashEnabled (both false).
            container.interstitialManager.maybeShowOnEntry(this)
        }
    }
}
