package com.jasonbelife.smartisan.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.runtime.withFrameNanos
import kotlin.math.cos
import kotlin.math.sin

private val blobColors = listOf(
    Color(0xFF25C9D8),
    Color(0xFF5A63FF),
    Color(0xFFB44DFF),
    Color(0xFFFF6B9D),
    Color(0xFF2E7BFF),
)

@Composable
fun Aurora(modifier: Modifier = Modifier, animated: Boolean = true) {
    // A parked frame loop still posts a Choreographer callback every vsync, keeping the
    // whole render pipeline awake at display rate. Only run the clock while drifting;
    // elsewhere the backdrop stays still and no ambient frames are produced at all.
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animated) {
        if (!animated) return@LaunchedEffect
        var last = 0L
        while (true) {
            val now = withFrameNanos { it }
            if (now - last >= 50_000_000L) {
                last = now
                time = now / 1e9f
            }
        }
    }
    val colors = LocalAppColors.current
    Canvas(modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(colors.backgroundTop, colors.backgroundBottom)))
        blobColors.forEachIndexed { i, color ->
            val phase = i * 1.7f
            val cx = size.width * (0.5f + 0.42f * cos(time * (0.21f + i * 0.03f) + phase))
            val cy = size.height * (0.5f + 0.46f * sin(time * (0.17f + i * 0.04f) + phase * 1.3f))
            val radius = size.minDimension * (0.62f + 0.08f * sin(time * 0.3f + phase))
            val center = Offset(cx, cy)
            drawCircle(
                Brush.radialGradient(listOf(color.copy(alpha = colors.blobAlpha), Color.Transparent), center, radius),
                radius,
                center,
            )
        }
    }
}

@Composable
fun SearchGlyph(modifier: Modifier = Modifier, color: Color = LocalAppColors.current.text) {
    Canvas(modifier) {
        val r = size.minDimension * 0.3f
        val c = Offset(size.width * 0.42f, size.height * 0.42f)
        val stroke = Stroke(width = size.minDimension * 0.11f)
        drawCircle(color, r, c, style = stroke)
        drawLine(
            color,
            Offset(c.x + r * 0.72f, c.y + r * 0.72f),
            Offset(size.width * 0.86f, size.height * 0.86f),
            strokeWidth = stroke.width,
        )
    }
}

@Composable
fun CloseGlyph(modifier: Modifier = Modifier, color: Color = LocalAppColors.current.text) {
    Canvas(modifier) {
        val inset = size.minDimension * 0.28f
        val w = size.minDimension * 0.09f
        drawLine(color, Offset(inset, inset), Offset(size.width - inset, size.height - inset), w)
        drawLine(color, Offset(size.width - inset, inset), Offset(inset, size.height - inset), w)
    }
}

val IconSize = 62.dp
