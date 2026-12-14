package com.jasonbelife.smartisan.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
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
    Wallpaper("wall_01.jpg", "壁纸 1"),
    Wallpaper("wall_02.jpg", "壁纸 2"),
    Wallpaper("wall_03.jpg", "壁纸 3"),
    Wallpaper("wall_04.jpg", "壁纸 4"),
    Wallpaper("wall_05.jpg", "壁纸 5"),
    Wallpaper("wall_06.jpg", "壁纸 6"),
    Wallpaper("wall_07.jpg", "壁纸 7"),
    Wallpaper("wall_08.jpg", "壁纸 8"),
    Wallpaper("wall_09.jpg", "壁纸 9"),
    Wallpaper("wall_10.jpg", "壁纸 10"),
    Wallpaper("wall_11.jpg", "壁纸 11"),
    Wallpaper("wall_12.jpg", "壁纸 12"),
    Wallpaper("wall_13.jpg", "壁纸 13"),
    Wallpaper("wall_14.jpg", "壁纸 14"),
    Wallpaper("wall_15.jpg", "壁纸 15"),
    Wallpaper("wall_16.jpg", "壁纸 16"),
    Wallpaper("wall_17.jpg", "壁纸 17"),
    Wallpaper("wall_18.jpg", "壁纸 18"),
    Wallpaper("wall_19.jpg", "壁纸 19"),
    Wallpaper("wall_20.jpg", "壁纸 20"),
    Wallpaper("wall_21.jpg", "壁纸 21"),
    Wallpaper("wall_22.jpg", "壁纸 22"),
    Wallpaper("wall_23.jpg", "壁纸 23"),
    Wallpaper("wall_24.jpg", "壁纸 24"),
    Wallpaper("wall_25.jpg", "壁纸 25"),
    Wallpaper("wall_26.jpg", "壁纸 26"),
    Wallpaper("wall_27.jpg", "壁纸 27"),
    Wallpaper("wall_28.jpg", "壁纸 28"),
    Wallpaper("wall_29.jpg", "壁纸 29"),
    Wallpaper("wall_30.jpg", "壁纸 30"),
    Wallpaper("wall_31.jpg", "壁纸 31"),
    Wallpaper("wall_32.jpg", "壁纸 32"),
    Wallpaper("wall_33.jpg", "壁纸 33"),
    Wallpaper("wall_34.jpg", "壁纸 34"),
    Wallpaper("wall_35.jpg", "壁纸 35"),
    Wallpaper("wall_36.jpg", "壁纸 36"),
    Wallpaper("wall_37.jpg", "壁纸 37"),
)

@Composable
fun WallpaperGallery(onOpen: (Int) -> Unit) {
    val colors = LocalAppColors.current
    val context = LocalContext.current
    var meterOn by remember { mutableStateOf(false) }
    var meterTaps by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    val gap = 10.dp
    val hintSpace = 44.dp

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 78.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        // Two tiles per row. The cell ratio comes from the visible height so the first screen
        // shows a 2x2 block; the rest of the collection is reached by scrolling.
        val cardW = (maxWidth - gap) / 2
        val cardH = (maxHeight - hintSpace - gap) / 2
        val ratio = cardW / cardH
        val decodeWidth = with(density) { cardW.toPx() }.toInt()

        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                itemsIndexed(Wallpapers) { index, item ->
                    WallpaperCard(
                        index = index,
                        asset = item.asset,
                        name = item.name,
                        ratio = ratio,
                        decodeWidth = decodeWidth,
                        placeholder = colors.text.copy(alpha = 0.06f),
                        onOpen = onOpen,
                    )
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
                    "滑动浏览 · 点击查看大图",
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
    asset: String,
    name: String,
    ratio: Float,
    decodeWidth: Int,
    placeholder: Color,
    onOpen: (Int) -> Unit,
) {
    val bitmap = rememberWallpaper(asset, decodeWidth)
    Box(
        Modifier
            .aspectRatio(ratio)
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

// Tiles are decoded lazily as they scroll into view and kept in a small bitmap cache, so a
// long list never holds every wallpaper in memory at once.
private val WallpaperCache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
    override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
}

@Composable
private fun rememberWallpaper(asset: String, reqWidth: Int): ImageBitmap? {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(null, asset, reqWidth) {
        value = withContext(Dispatchers.IO) {
            val key = "$asset@$reqWidth"
            WallpaperCache.get(key) ?: decodeWallpaperBitmap(context, asset, reqWidth)
                ?.also { WallpaperCache.put(key, it) }
        }
    }
    return bitmap?.asImageBitmap()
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
    val wallpaper = Wallpapers[index]
    val bitmap = rememberWallpaper(wallpaper.asset, 1440)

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

private fun decodeWallpaperBitmap(context: Context, asset: String, reqWidth: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    runCatching {
        context.assets.open("wallpapers/$asset").use { BitmapFactory.decodeStream(it, null, bounds) }
    }
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= reqWidth) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    return runCatching {
        context.assets.open("wallpapers/$asset").use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        }
    }.getOrNull()
}
