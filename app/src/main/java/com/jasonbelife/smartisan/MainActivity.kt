package com.jasonbelife.smartisan

import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.animation.DecelerateInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.jasonbelife.smartisan.ui.AppColors
import com.jasonbelife.smartisan.ui.LocalAppColors
import com.jasonbelife.smartisan.ui.Page
import com.jasonbelife.smartisan.ui.SmartisanIconsApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        var splashReady = false
        installSplashScreen().apply {
            setKeepOnScreenCondition { !splashReady }
            setOnExitAnimationListener { provider ->
                // Pure fade (no platform icon scale) so the branded hold dissolves
                // straight into the composed page instead of snapping.
                provider.view.animate()
                    .alpha(0f)
                    .setDuration(350)
                    .setInterpolator(DecelerateInterpolator())
                    .withEndAction { provider.remove() }
                    .start()
            }
        }
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            delay(2000)
            splashReady = true
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
        )
        setContent {
            CompositionLocalProvider(LocalAppColors provides AppColors(dark = isSystemInDarkTheme())) {
                SmartisanIconsApp(
                    startPage = when (intent?.action) {
                        "com.jasonbelife.smartisan.action.WALLPAPER" -> Page.Wallpaper
                        "com.jasonbelife.smartisan.action.CHECK_UPDATE" -> Page.About
                        else -> Page.Icons
                    },
                    startCheckUpdate = intent?.action == "com.jasonbelife.smartisan.action.CHECK_UPDATE",
                )
            }
        }
    }
}
