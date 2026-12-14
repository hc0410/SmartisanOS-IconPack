package com.jasonbelife.smartisan.ui

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.View
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

private data class Wallpaper(val asset: String, val name: String)

private val Wallpapers = listOf(
    Wallpaper("wall_forest.jpg", "森林湖泊"),
    Wallpaper("wall_sea.jpg", "翡翠海"),
    Wallpaper("wall_blue.jpg", "静谧蓝"),
    Wallpaper("wall_santorini.jpg", "圣托里尼"),
)

@Composable
fun WallpaperGallery(onOpen: (Int) -> Unit, hidden: Boolean = false) {
    val colors = LocalAppColors.current
    val context = LocalContext.current
    var meterOn by remember { mutableStateOf(false) }
    var meterTaps by remember { mutableStateOf(0) }
    val open by rememberUpdatedState(onOpen)
    val density = LocalDensity.current
    val config = LocalConfiguration.current
    // Sized by height first: both rows have to fit between the status bar and the tab bar.
    val maxW = config.screenWidthDp.dp - 40.dp
    val maxH = config.screenHeightDp.dp - 260.dp
    var cardW = (maxW - GridGap) / 2
    var cardH = cardW / CardRatio
    if (cardH * 2 + GridGap > maxH) {
        cardH = (maxH - GridGap) / 2
        cardW = cardH * CardRatio
    }
    val cardPx = with(density) { cardW.toPx() }
    // The block itself lives on a SurfaceView with its own render thread; Compose only hosts it.
    val deck = remember {
        WallpaperDeckView(
            context = context,
            assets = Wallpapers.map { it.asset },
            cardWidthPx = cardPx,
            onOpen = { open(it) },
        )
    }

    Box(
        Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(cardW * 2 + GridGap, cardH * 2 + GridGap)) {
                AndroidView(
                    factory = { deck },
                    modifier = Modifier.fillMaxSize(),
                    update = { it.visibility = if (hidden) View.INVISIBLE else View.VISIBLE },
                    onRelease = { it.release() },
                )
            }
            Spacer(Modifier.height(18.dp))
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
                    "点击壁纸预览",
                    color = colors.text.copy(alpha = 0.4f),
                    size = 12.sp,
                )
            }
        }
        if (meterOn) {
            FrameMeter(
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp),
                deckStats = { deck.deckStats() },
            )
        }
    }
}

@Composable
private fun FrameMeter(modifier: Modifier = Modifier, deckStats: () -> LongArray) {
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
        var last = deckStats()
        while (true) {
            val now = withFrameNanos { it }
            if (prev != 0L) {
                dts[n % dts.size] = now - prev
                n++
            }
            prev = now
            if (now - reportAt >= 1_000_000_000L) {
                reportAt = now
                val cur = deckStats()
                val frames = cur[0] - last[0]
                val drawMs = if (frames > 0) (cur[1] - last[1]) / frames / 1_000_000f else 0f
                val postMs = if (frames > 0) (cur[2] - last[2]) / frames / 1_000_000f else 0f
                last = cur
                val m = min(n, dts.size)
                if (m >= 8) {
                    val sorted = LongArray(m) { dts[it] }
                    sorted.sort()
                    val p50 = sorted[m / 2] / 1_000_000f
                    val p90 = sorted[min(m - 1, (m * 0.9f).toInt())] / 1_000_000f
                    val slow = sorted.count { it > 32_000_000L }
                    stats = "v$version · 主线程近${m}帧 p50=${p50.toInt()}ms p90=${p90.toInt()}ms 慢帧=$slow · " +
                        "卡片${frames}fps 绘${drawMs.toInt()}ms 提交${postMs.toInt()}ms"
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
    val scope = rememberCoroutineScope()
    val bitmap by produceState<ImageBitmap?>(null, index) {
        value = withContext(Dispatchers.IO) { decodeWallpaper(context, wallpaper.asset, 1440) }
    }
    var saving by remember(index) { mutableStateOf(false) }

    fun save() {
        if (saving) return
        saving = true
        scope.launch {
            val ok = saveWallpaperToGallery(context, wallpaper)
            saving = false
            Toast.makeText(context, if (ok) "已保存到相册" else "保存失败", Toast.LENGTH_SHORT).show()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) save()
        else Toast.makeText(context, "需要存储权限才能保存", Toast.LENGTH_SHORT).show()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
    ) {
        bitmap?.let {
            Image(
                bitmap = it,
                contentDescription = wallpaper.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 30.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.16f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    val needsPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.WRITE_EXTERNAL_STORAGE,
                        ) != PackageManager.PERMISSION_GRANTED
                    if (needsPermission) {
                        permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    } else {
                        save()
                    }
                }
                .padding(horizontal = 28.dp, vertical = 14.dp)
        ) {
            Label(
                if (saving) "保存中…" else "保存到相册",
                color = Color.White,
                size = 15.sp,
                weight = FontWeight.Medium,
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

private suspend fun saveWallpaperToGallery(context: Context, wallpaper: Wallpaper): Boolean =
    withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = context.assets.open("wallpapers/${wallpaper.asset}").use {
                BitmapFactory.decodeStream(it)
            } ?: return@runCatching false
            val name = "${wallpaper.name}_${System.currentTimeMillis()}.jpg"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, name)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Smartisan IconPack")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    context.contentResolver.openOutputStream(uri)?.use {
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it)
                    }
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    context.contentResolver.update(uri, values, null, null)
                }
                uri != null
            } else {
                @Suppress("DEPRECATION")
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "Smartisan IconPack",
                )
                dir.mkdirs()
                val file = File(dir, name)
                FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf("image/jpeg"), null)
                true
            }.also { bitmap.recycle() }
        }.getOrDefault(false)
    }
