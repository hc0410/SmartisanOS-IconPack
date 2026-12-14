package com.jasonbelife.smartisan.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Follows the system dark mode, like the reference app: milky glass on a light page, smoked glass on a dark one.
@Immutable
class AppColors(val dark: Boolean) {
    val text = if (dark) Color.White else Color(0xFF141414)
    val backgroundTop = if (dark) Color(0xFF0B1230) else Color(0xFFF7F8FC)
    val backgroundBottom = if (dark) Color(0xFF120E2A) else Color(0xFFE6EBF6)
    val blobAlpha = if (dark) 0.55f else 0.3f
    val accent = if (dark) Color(0xFF0091FF) else Color(0xFF0088FF)
    val glassTint = if (dark) Color(0xFF121212) else Color(0xFFFAFAFA)
    val glassTintAlpha = if (dark) 0.38f else 0.3f
}

val LocalAppColors = staticCompositionLocalOf { AppColors(dark = true) }
