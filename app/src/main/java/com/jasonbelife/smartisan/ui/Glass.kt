package com.jasonbelife.smartisan.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow

@Composable
fun GlassPanel(
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                }
            )
            .glass(
                backdrop = backdrop,
                shape = { RoundedCornerShape(cornerRadius) },
            ),
        content = content,
    )
}

/**
 * The same material as CoolApk's liquid glass (Kyant0's demo values): the backdrop is saturated,
 * softly blurred, and bent through a wide bevel so the rim visibly refracts.
 *
 * @param tintScale multiplies the tint alpha, for surfaces that need more (sheets) or less (buttons) opacity.
 */
@Composable
fun Modifier.glass(
    backdrop: Backdrop,
    shape: () -> Shape,
    tintScale: Float = 1f,
    onDrawSurface: DrawScope.() -> Unit = {},
): Modifier {
    val colors = LocalAppColors.current
    val dark = colors.dark
    return drawBackdrop(
        backdrop = backdrop,
        shape = shape,
        effects = {
            vibrancy()
            blur((if (dark) 8f else 10f).dp.toPx())
            lens(24.dp.toPx(), 48.dp.toPx(), depthEffect = true)
        },
        highlight = { Highlight.Plain },
        shadow = { Shadow() },
        onDrawSurface = {
            drawRect(colors.glassTint.copy(alpha = colors.glassTintAlpha * tintScale))
            onDrawSurface()
        },
    )
}
