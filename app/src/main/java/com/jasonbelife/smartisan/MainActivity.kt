package com.jasonbelife.smartisan

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import com.jasonbelife.smartisan.ui.AppColors
import com.jasonbelife.smartisan.ui.LocalAppColors
import com.jasonbelife.smartisan.ui.Page
import com.jasonbelife.smartisan.ui.SmartisanIconsApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
