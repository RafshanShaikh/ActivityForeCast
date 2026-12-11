package com.example.activityforecast

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.activityforecast.data.local.ThemeMode
import com.example.activityforecast.data.local.ThemePreferenceStore
import com.example.activityforecast.presentation.ui.screen.DEFAULT_SPLASH_DURATION_MILLIS
import com.example.activityforecast.presentation.ui.screen.SplashScreen
import com.example.activityforecast.ui.theme.ActivityForeCastTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

// Launcher Activity that displays the branded splash screen before routing into MainActivity.
// Bridges the Android 12+ system splash seamlessly and honors the user's saved light/dark theme.
@AndroidEntryPoint
class SplashActivity : ComponentActivity() {

    @Inject
    lateinit var themePreferenceStore: ThemePreferenceStore

    private var hasNavigated = false

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val savedThemeMode = themePreferenceStore.getThemeMode()

        setContent {
            val useDarkTheme = when (savedThemeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            DisposableEffect(useDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (useDarkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (useDarkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
                onDispose {}
            }

            ActivityForeCastTheme(darkTheme = useDarkTheme) {
                SplashScreen(
                    splashDurationMillis = DEFAULT_SPLASH_DURATION_MILLIS,
                    onSplashFinished = ::navigateToMain
                )
            }
        }
    }

    private fun navigateToMain() {
        // Guard against duplicate launches across rapid configuration changes.
        if (hasNavigated || isFinishing) return
        hasNavigated = true
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
