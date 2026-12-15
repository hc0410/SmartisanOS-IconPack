package com.jasonbelife.smartisan.ui

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaScannerConnection
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.kyant.backdrop.Backdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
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
    // The grid reaches the top of the screen so tiles slide under the status bar like on
    // 适配; the inset becomes scroll padding inside the list instead of a hard clip.
    val listTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 10.dp

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 78.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        // Two tiles per row. The cell ratio comes from the visible height so the first screen
        // shows a 2x2 block; the rest of the collection is reached by scrolling.
        val cardW = (maxWidth - gap) / 2
        val cardH = (maxHeight - listTop - hintSpace - gap) / 2
        val ratio = cardW / cardH
        val decodeWidth = with(density) { cardW.toPx() }.toInt()

        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(top = listTop, bottom = 10.dp),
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
            FrameMeter(Modifier.align(Alignment.TopCenter).padding(top = listTop + 6.dp))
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

// Tiles are decoded lazily as they scroll into view and kept in a bitmap cache, so a long list
// never holds every wallpaper in memory at once.
private val WallpaperCache: LruCache<String, Bitmap> by lazy {
    val budget = (Runtime.getRuntime().maxMemory() / 4)
        .coerceIn(24L * 1024 * 1024, 64L * 1024 * 1024)
        .toInt()
    object : LruCache<String, Bitmap>(budget) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }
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
fun WallpaperPreview(backdrop: Backdrop, index: Int, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState(initialPage = index, pageCount = { Wallpapers.size })
    var menuOpen by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<Pair<String, String>?>(null) }
    val wallpaper = Wallpapers[pager.currentPage]

    BackHandler(enabled = menuOpen) { menuOpen = false }

    val startSave: (String, String) -> Unit = { asset, name ->
        saving = true
        scope.launch {
            val ok = saveWallpaper(context, asset, name)
            saving = false
            menuOpen = false
            Toast.makeText(
                context,
                if (ok) "已保存到相册 Pictures/Smartisan IconPack" else "保存失败",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
    val askPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val target = pending
        pending = null
        if (granted && target != null) {
            startSave(target.first, target.second)
        } else {
            saving = false
            menuOpen = false
            if (!granted) Toast.makeText(context, "需要存储权限才能保存", Toast.LENGTH_SHORT).show()
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        val zoom = remember { mutableStateMapOf<Int, Float>() }
        val currentScale = zoom[pager.currentPage] ?: 1f
        HorizontalPager(
            state = pager,
            userScrollEnabled = currentScale <= 1.02f,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val item = Wallpapers[page]
            val bitmap = rememberWallpaper(item.asset, 1440)
            ZoomablePage(
                bitmap = bitmap,
                name = item.name,
                scale = zoom[page] ?: 1f,
                onScaleChange = { zoom[page] = it },
                onSingleTap = onDismiss,
                onLongPress = { menuOpen = true },
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 26.dp),
            contentAlignment = Alignment.Center,
        ) {
            Label(
                if (currentScale > 1.02f) {
                    "${pager.currentPage + 1} / ${Wallpapers.size} · 拖动查看 · 双击还原"
                } else {
                    "${pager.currentPage + 1} / ${Wallpapers.size} · 双击放大 · 双指缩放 · 长按下载"
                },
                color = Color.White.copy(alpha = 0.55f),
                size = 12.sp,
            )
        }
        if (menuOpen) {
            DownloadDialog(
                backdrop = backdrop,
                name = wallpaper.name,
                saving = saving,
                onDismiss = { menuOpen = false },
                onConfirm = {
                    if (saving) return@DownloadDialog
                    val legacy = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.WRITE_EXTERNAL_STORAGE,
                        ) != PackageManager.PERMISSION_GRANTED
                    if (legacy) {
                        pending = wallpaper.asset to wallpaper.name
                        askPermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    } else {
                        startSave(wallpaper.asset, wallpaper.name)
                    }
                },
            )
        }
    }
}

@Composable
private fun ZoomablePage(
    bitmap: ImageBitmap?,
    name: String,
    scale: Float,
    onScaleChange: (Float) -> Unit,
    onSingleTap: () -> Unit,
    onLongPress: () -> Unit,
) {
    var offset by remember { mutableStateOf(Offset.Zero) }
    var bounds by remember { mutableStateOf(IntSize.Zero) }
    val liveScale = rememberUpdatedState(scale)
    val zoomed = scale > 1.02f

    // graphicsLayer scales around the frame centre, so the visible pan is the centre-to-point
    // delta times (scale - 1); clamp keeps the image edge from pulling past the screen.
    fun anchored(next: Float, at: Offset): Offset {
        if (next <= 1.02f) return Offset.Zero
        val maxX = bounds.width * (next - 1f) / 2f
        val maxY = bounds.height * (next - 1f) / 2f
        return Offset(at.x.coerceIn(-maxX, maxX), at.y.coerceIn(-maxY, maxY))
    }

    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged { bounds = it }
            .pointerInput(zoomed) {
                detectTapGestures(
                    onTap = {
                        if (zoomed) {
                            onScaleChange(1f)
                            offset = Offset.Zero
                        } else {
                            onSingleTap()
                        }
                    },
                    onDoubleTap = { point ->
                        if (zoomed) {
                            onScaleChange(1f)
                            offset = Offset.Zero
                        } else {
                            val target = 2.5f
                            offset = anchored(
                                target,
                                Offset(
                                    (bounds.width / 2f - point.x) * (target - 1f),
                                    (bounds.height / 2f - point.y) * (target - 1f),
                                ),
                            )
                            onScaleChange(target)
                        }
                    },
                    onLongPress = { onLongPress() },
                )
            }
            .pointerInput(scale) {
                if (!zoomed) return@pointerInput
                detectDragGestures { change, drag ->
                    change.consume()
                    offset = anchored(liveScale.value, offset + drag)
                }
            }
            .pointerInput(Unit) {
                // Only a second finger claims the gesture: a lone drag has to stay with the pager.
                awaitEachGesture {
                    awaitFirstDown()
                    var held = true
                    while (held) {
                        val event = awaitPointerEvent()
                        held = event.changes.any { it.pressed }
                        if (event.changes.count { it.pressed } < 2) continue
                        val zoom = event.calculateZoom()
                        if (zoom == 1f) continue
                        event.changes.forEach { it.consume() }
                        val next = (liveScale.value * zoom).coerceIn(1f, 4f)
                        offset = anchored(next, offset + event.calculatePan())
                        onScaleChange(next)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        bitmap?.let {
            Image(
                bitmap = it,
                contentDescription = name,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    },
            )
        }
    }
}

@Composable
private fun DownloadDialog(
    backdrop: Backdrop,
    name: String,
    saving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val colors = LocalAppColors.current
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.Center,
    ) {
        GlassPanel(
            backdrop = backdrop,
            modifier = Modifier
                .padding(horizontal = 40.dp)
                .widthIn(max = 320.dp),
            cornerRadius = 34.dp,
            onClick = {},
        ) {
            Column(Modifier.padding(horizontal = 22.dp, vertical = 22.dp)) {
                Label("下载壁纸", color = colors.text, size = 18.sp, weight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Label(
                    "$name · 保存到相册",
                    color = colors.text.copy(alpha = 0.6f),
                    size = 13.sp,
                )
                Spacer(Modifier.height(20.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(colors.accent)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onConfirm,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Label(
                        if (saving) "保存中…" else "下载",
                        color = Color.White,
                        size = 15.sp,
                        weight = FontWeight.SemiBold,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                }
            }
        }
    }
}

private suspend fun saveWallpaper(context: Context, asset: String, name: String): Boolean =
    withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val pending = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "$name.jpg")
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (pending) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/Smartisan IconPack")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return@withContext false
        val written = runCatching {
            context.assets.open("wallpapers/$asset").use { input ->
                resolver.openOutputStream(uri)?.use { output -> input.copyTo(output) }
            } != null
        }.getOrDefault(false)
        if (!written) {
            resolver.delete(uri, null, null)
            return@withContext false
        }
        if (pending) {
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        } else {
            MediaScannerConnection.scanFile(context, arrayOf("$name.jpg"), arrayOf("image/jpeg"), null)
        }
        true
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
