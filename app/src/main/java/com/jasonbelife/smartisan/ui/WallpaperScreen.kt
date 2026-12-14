package com.jasonbelife.smartisan.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.min

private data class Wallpaper(val asset: String, val name: String)

private val Wallpapers = listOf(
    Wallpaper("wall_forest.jpg", "森林湖泊"),
    Wallpaper("wall_sea.jpg", "翡翠海"),
    Wallpaper("wall_blue.jpg", "静谧蓝"),
    Wallpaper("wall_santorini.jpg", "圣托里尼"),
)

@Composable
fun WallpaperGallery(onOpen: (Int) -> Unit) {
    val colors = LocalAppColors.current
    val context = LocalContext.current
    var meterOn by remember { mutableStateOf(false) }
    var meterTaps by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    val gap = 10.dp
    val captionSpace = 30.dp

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 78.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        // The four tiles take every pixel between the status bar and the tab bar, so they are
        // as large as the screen allows; the photos crop to fit instead of letterboxing.
        val cardW = (maxWidth - gap) / 2
        val cardH = (maxHeight - captionSpace - gap) / 2
        val decodeWidth = with(density) { cardW.toPx() }.toInt()
        val bitmaps by produceState<List<ImageBitmap?>>(Wallpapers.map { null }, decodeWidth) {
            value = withContext(Dispatchers.IO) {
                Wallpapers.map { decodeWallpaper(context, it.asset, decodeWidth) }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                for (row in 0..1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        for (col in 0..1) {
                            val index = row * 2 + col
                            WallpaperCard(
                                index = index,
                                bitmap = bitmaps.getOrNull(index),
                                name = Wallpapers[index].name,
                                width = cardW,
                                height = cardH,
                                placeholder = colors.text.copy(alpha = 0.06f),
                                onOpen = onOpen,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Box(
                Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    meterTaps++
                    if (meterTaps >= 3) {
                        meterTaps = 0
                        meterOn = !meterOn
                        Toast.makeText(
                            context,
                            if (meterOn) "帧率检测已开启" else "帧率检测已关闭",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
            ) {
                Label(
                    "点击查看大图",
                    color = colors.text.copy(alpha = 0.4f),
                    size = 12.sp,
                )
            }
        }
        if (meterOn) {
            FrameMeter(Modifier.align(Alignment.TopCenter).padding(top = 6.dp))
        }
    }
}

@Composable
private fun WallpaperCard(
    index: Int,
    bitmap: ImageBitmap?,
    name: String,
    width: Dp,
    height: Dp,
    placeholder: Color,
    onOpen: (Int) -> Unit,
) {
    Box(
        Modifier
            .size(width, height)
            .clip(RoundedCornerShape(18.dp))
            .background(placeholder)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onOpen(index) },
            ),
    ) {
        bitmap?.let {
            Image(
                bitmap = it,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun FrameMeter(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull().orEmpty()
    }
    var stats by remember { mutableStateOf("帧率采样中…") }
    LaunchedEffect(Unit) {
        val dts = LongArray(240)
        var n = 0
        var prev = 0L
        var reportAt = 0L
        while (true) {
            val now = withFrameNanos { it }
            if (prev != 0L) {
                dts[n % dts.size] = now - prev
                n++
            }
            prev = now
            if (now - reportAt >= 1_000_000_000L) {
                reportAt = now
                val m = min(n, dts.size)
                if (m >= 8) {
                    val sorted = LongArray(m) { dts[it] }
                    sorted.sort()
                    val p50 = sorted[m / 2] / 1_000_000f
                    val p90 = sorted[min(m - 1, (m * 0.9f).toInt())] / 1_000_000f
                    val slow = sorted.count { it > 32_000_000L }
                    stats = "v$version · 主线程近${m}帧 p50=${p50.toInt()}ms p90=${p90.toInt()}ms 慢帧=$slow"
                }
            }
        }
    }
    Box(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.55f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Label(stats, color = Color.White, size = 11.sp)
    }
}

@Composable
fun WallpaperPreview(index: Int, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val wallpaper = Wallpapers[index]
    val bitmap by produceState<ImageBitmap?>(null, index) {
        value = withContext(Dispatchers.IO) { decodeWallpaper(context, wallpaper.asset, 1440) }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.Center,
    ) {
        bitmap?.let {
            Image(
                bitmap = it,
                contentDescription = wallpaper.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

private fun decodeWallpaper(context: Context, asset: String, reqWidth: Int): ImageBitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    runCatching {
        context.assets.open("wallpapers/$asset").use { BitmapFactory.decodeStream(it, null, bounds) }
    }
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= reqWidth) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    return runCatching {
        context.assets.open("wallpapers/$asset").use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
        }
    }.getOrNull()
}
