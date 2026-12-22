package com.jasonbelife.smartisan.ui

import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jasonbelife.smartisan.data.InstallResult
import com.jasonbelife.smartisan.data.ReleaseInfo
import com.jasonbelife.smartisan.R
import com.jasonbelife.smartisan.data.downloadUpdate
import com.jasonbelife.smartisan.data.fetchLatestRelease
import com.jasonbelife.smartisan.data.installUpdate
import com.jasonbelife.smartisan.data.isNewerVersion
import com.jasonbelife.smartisan.data.saveApkToDownloads
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.math.sign

enum class Page(val label: String, val icon: Int) {
    Icons("图标", R.drawable.ic_tab_grid),
    Wallpaper("壁纸", R.drawable.ic_tab_image),
    Request("适配", R.drawable.ic_tab_wrench),
    About("我的", R.drawable.ic_tab_person),
}

@Composable
fun SmartisanIconsApp(
    startPage: Page = Page.Icons,
    startCheckUpdate: Boolean = false,
) {
    val colors = LocalAppColors.current
    val backdrop = rememberLayerBackdrop {
        drawRect(colors.backgroundTop)
        drawContent()
    }
    var page by remember { mutableStateOf(startPage) }
    var query by remember { mutableStateOf("") }
    var searchExpanded by remember { mutableStateOf(false) }
    var iconQuery by remember { mutableStateOf("") }
    var iconSearchExpanded by remember { mutableStateOf(false) }
    val requestable = rememberRequestableApps()
    val selectedApps = remember { mutableStateListOf<String>() }

    var openedWallpaper by remember { mutableStateOf<Int?>(null) }
    var shownWallpaper by remember { mutableIntStateOf(0) }
    if (openedWallpaper != null) {
        SideEffect { shownWallpaper = openedWallpaper!! }
    }
    BackHandler(enabled = openedWallpaper != null) { openedWallpaper = null }

    val context = LocalContext.current
    val updateScope = rememberCoroutineScope()
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }
    var updateState by remember { mutableStateOf<UpdateUi?>(null) }
    var updateMinimized by remember { mutableStateOf(false) }
    // Hoisted above the pages so switching tabs neither cancels the download nor loses the %.
    var saveProgress by remember { mutableStateOf<Float?>(null) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }
    var saveJob by remember { mutableStateOf<Job?>(null) }
    var hasNewVersion by remember { mutableStateOf(false) }
    var splashDone by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(2000)
        splashDone = true
    }
    LaunchedEffect(Unit) {
        val info = fetchLatestRelease()
        if (info != null && isNewerVersion(info.version, versionName)) hasNewVersion = true
    }
    BackHandler(enabled = updateState != null && !updateMinimized) {
        if (updateState is UpdateUi.Downloading) updateMinimized = true else updateState = null
    }

    fun checkForUpdate() {
        hasNewVersion = false
        updateMinimized = false
        updateState = UpdateUi.Checking
        updateScope.launch {
            val info = fetchLatestRelease()
            updateState = when {
                info == null -> UpdateUi.Failed("未能获取版本信息，请确认网络连接后重试。")
                isNewerVersion(info.version, versionName) -> UpdateUi.Available(info)
                else -> UpdateUi.UpToDate
            }
        }
    }

    fun downloadRelease(info: ReleaseInfo) {
        updateState = UpdateUi.Downloading(info, 0f)
        downloadJob = updateScope.launch {
            var shown = 0f
            val file = downloadUpdate(context, info.url, info.size) { progress ->
                if (isActive && (progress - shown >= 0.01f || progress >= 1f)) {
                    shown = progress
                    updateState = UpdateUi.Downloading(info, progress)
                }
            }
            updateState = if (file != null) {
                UpdateUi.Downloaded(info, file)
            } else {
                UpdateUi.Failed("下载失败，请稍后重试。")
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        updateState = null
        updateMinimized = false
    }

    fun installRelease(file: File) {
        when (installUpdate(context, file)) {
            InstallResult.Started -> {
                updateState = null
                updateMinimized = false
            }
            InstallResult.NeedsPermission ->
                Toast.makeText(context, "请允许「安装未知应用」后再次点击安装", Toast.LENGTH_LONG).show()
            InstallResult.Failed ->
                Toast.makeText(context, "无法启动安装器", Toast.LENGTH_SHORT).show()
        }
    }

    fun saveLatestApk() {
        if (saveProgress != null) return
        saveJob = updateScope.launch {
            val info = fetchLatestRelease()
            if (info == null) {
                Toast.makeText(context, "获取最新版本失败", Toast.LENGTH_SHORT).show()
                return@launch
            }
            saveProgress = 0f
            val file = downloadUpdate(context, info.url, info.size) { if (isActive) saveProgress = it }
            saveProgress = null
            if (file == null) {
                Toast.makeText(context, "下载失败", Toast.LENGTH_SHORT).show()
                return@launch
            }
            val ok = saveApkToDownloads(context, file, "SmartisanOS-IconPack-${info.version}.apk")
            Toast.makeText(context, if (ok) "已保存到 Download 目录" else "保存失败", Toast.LENGTH_SHORT).show()
        }
    }

    fun cancelSave() {
        saveJob?.cancel()
        saveJob = null
        saveProgress = null
        Toast.makeText(context, "已取消下载", Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(startCheckUpdate) {
        if (startCheckUpdate) checkForUpdate()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(colors.backgroundTop)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
        ) {
            Aurora(animated = page == Page.Icons)
            // Glass that reads this backdrop must stay outside this subtree, or the render tree recurses.
            AnimatedVisibility(
                visible = page == Page.Icons,
                enter = fadeIn(tween(180, easing = LinearEasing)),
                exit = fadeOut(tween(90, easing = LinearEasing)),
            ) {
                IconsScreen()
            }
        }
        AnimatedVisibility(
            visible = page == Page.Icons,
            enter = fadeIn(tween(180, easing = LinearEasing)),
            exit = fadeOut(tween(90, easing = LinearEasing)),
            modifier = Modifier.fillMaxSize(),
        ) {
            // Outside the layerBackdrop subtree, like every other glass surface here.
            IconSearchResults(
                backdrop = backdrop,
                query = iconQuery,
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(top = 74.dp, start = 20.dp, end = 20.dp, bottom = 84.dp),
            )
        }
        AnimatedVisibility(
            visible = page == Page.Icons,
            enter = fadeIn(tween(180, easing = LinearEasing)),
            exit = fadeOut(tween(90, easing = LinearEasing)),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            SearchBar(
                backdrop = backdrop,
                query = iconQuery,
                onQueryChange = { iconQuery = it },
                expanded = iconSearchExpanded,
                onExpandedChange = { iconSearchExpanded = it },
            )
        }
        AnimatedVisibility(
            visible = page == Page.About,
            enter = fadeIn(tween(180, easing = LinearEasing)),
            exit = fadeOut(tween(90, easing = LinearEasing)),
        ) {
            AboutScreen(
                backdrop,
                onCheckUpdate = { checkForUpdate() },
                saveProgress = saveProgress,
                onSaveApk = { saveLatestApk() },
                onCancelSave = { cancelSave() },
                newVersion = hasNewVersion,
            )
        }
        AnimatedVisibility(
            visible = page == Page.Wallpaper,
            enter = fadeIn(tween(180, easing = LinearEasing)),
            exit = fadeOut(tween(90, easing = LinearEasing)),
        ) {
            WallpaperGallery(
                onOpen = { openedWallpaper = it },
            )
        }
        AnimatedVisibility(
            visible = page == Page.Request,
            enter = fadeIn(tween(180, easing = LinearEasing)),
            exit = fadeOut(tween(90, easing = LinearEasing)),
        ) {
            RequestScreen(
                backdrop = backdrop,
                query = query,
                apps = requestable,
                selected = selectedApps,
                searchExpanded = searchExpanded,
            )
        }
        AnimatedVisibility(
            visible = page == Page.Request,
            enter = fadeIn(tween(180, easing = LinearEasing)),
            exit = fadeOut(tween(90, easing = LinearEasing)),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            SearchBar(
                backdrop = backdrop,
                query = query,
                onQueryChange = { query = it },
                expanded = searchExpanded,
                onExpandedChange = { searchExpanded = it },
            )
        }
        GlassTabs(
            backdrop = backdrop,
            current = page,
            badge = hasNewVersion,
            onSelected = {
                query = ""
                searchExpanded = false
                iconQuery = ""
                iconSearchExpanded = false
                openedWallpaper = null
                page = it
            },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
        AnimatedVisibility(
            visible = openedWallpaper != null,
            enter = fadeIn(tween(180, easing = LinearEasing)),
            exit = fadeOut(tween(90, easing = LinearEasing)),
        ) {
            WallpaperPreview(
                backdrop = backdrop,
                index = shownWallpaper,
                onDismiss = { openedWallpaper = null },
            )
        }
        if (!updateMinimized) {
            updateState?.let { state ->
                UpdateDialog(
                    backdrop = backdrop,
                    state = state,
                    currentVersion = versionName,
                    onDismiss = {
                        if (state is UpdateUi.Downloading) updateMinimized = true else updateState = null
                    },
                    onDownload = { downloadRelease(it) },
                    onInstall = { installRelease(it) },
                    onRetry = { checkForUpdate() },
                    onMinimize = { updateMinimized = true },
                    onCancelDownload = { cancelDownload() },
                )
            }
        }
        if (updateMinimized) {
            updateState?.let { state -> UpdateMiniPill(backdrop, state, onClick = { updateMinimized = false }) }
        }
        AnimatedVisibility(
            visible = !splashDone,
            enter = fadeIn(tween(0)),
            exit = fadeOut(tween(350)),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(0xFFA81E22)),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_splash_hammer),
                    contentDescription = null,
                    modifier = Modifier.size(120.dp),
                )
            }
        }
    }
}

@Composable
private fun GlassTabs(
    backdrop: Backdrop,
    current: Page,
    badge: Boolean,
    onSelected: (Page) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    val accent = colors.accent
    val tabsBackdrop = rememberLayerBackdrop()
    val pillBackdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop)
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val density = LocalDensity.current
    var pressPos by remember { mutableStateOf(Offset.Zero) }
    val barTint =
        if (colors.dark) Color(0xFF121212).copy(alpha = 0.4f)
        else Color(0xFFFAFAFA).copy(alpha = 0.4f)
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val barWidth = minOf(68.dp * Page.entries.size + 8.dp, screenWidth - 72.dp)
    val inset = 16.dp
    val slot = (barWidth - inset * 2) / Page.entries.size
    val barHeight = 52.dp
    val pillWidth = slot * 1.3f
    // 4dp inset top/bottom keeps a visible channel between pill and bar so their
    // concentric capsule ends (bar 24dp, pill 20dp) read as one family, not merged.
    val pillHeight = barHeight - 8.dp
    val boxHeight = 64.dp
    val last = Page.entries.lastIndex
    val startIndex = Page.entries.indexOf(current)
    var target by remember { mutableIntStateOf(startIndex) }
    var settleTick by remember { mutableIntStateOf(0) }
    var dragging by remember { mutableStateOf(false) }

    val dampedDrag = remember(scope) {
        DampedDragAnimation(
            animationScope = scope,
            initialValue = startIndex.toFloat(),
            valueRange = 0f..last.toFloat(),
            visibilityThreshold = 0.001f,
            initialScale = 1f,
            pressedScale = 78f / 56f,
        )
    }
    // Whole-bar parallax: the bar leans up to 4dp toward the drag, eased, then springs home.
    val offsetAnimation = remember { Animatable(0f) }
    val barWidthPx = with(density) { barWidth.toPx() }
    val panelOffset by remember(density, barWidthPx) {
        derivedStateOf {
            val fraction = (offsetAnimation.value / barWidthPx).coerceIn(-1f, 1f)
            with(density) { 4f.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction)) }
        }
    }

    // The page only changes once the pill has arrived, so the crossfade never competes with its travel.
    LaunchedEffect(target, settleTick) {
        snapshotFlow { dampedDrag.value }.first { abs(it - target) < 0.02f }
        if (!dragging) onSelected(Page.entries[target])
    }
    // Pages opened from elsewhere in the app (home shortcuts) must carry the pill along.
    LaunchedEffect(current) {
        val index = Page.entries.indexOf(current)
        if (index != target) {
            target = index
            settleTick++
            dampedDrag.animateToValue(index.toFloat())
        }
    }

    Box(
        modifier
            .navigationBarsPadding()
            .padding(bottom = 16.dp)
            .size(barWidth, boxHeight)
            .graphicsLayer {
                translationX = panelOffset
                val scale = 1f + 16.dp.toPx() / size.width * dampedDrag.pressProgress
                scaleX = scale
                scaleY = scale
            }
            .pointerInput(Unit) {
                val span = slot.toPx()
                val slop = viewConfiguration.touchSlop
                var dragBase = 0f
                var hapticIndex = 0
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressPos = down.position
                    dampedDrag.press()
                    var lastX = down.position.x
                    var travelled = 0f
                    var moving = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        pressPos = change.position
                        val movedX = change.position.x - down.position.x
                        val movedY = change.position.y - down.position.y
                        if (!moving) {
                            if (abs(movedX) < slop || abs(movedX) < abs(movedY) * 1.5f) continue
                            moving = true
                            dragging = true
                            dragBase = dampedDrag.value
                            hapticIndex = round(dragBase).toInt()
                            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                        }
                        // Counted from the touch-down, so the pill never waits for the slop distance.
                        val dx = change.position.x - lastX
                        travelled += dx
                        lastX = change.position.x
                        change.consume()
                        dampedDrag.updateValue((dragBase + travelled / span).coerceIn(0f, last.toFloat()))
                        scope.launch { offsetAnimation.snapTo(offsetAnimation.value + dx) }
                        val slotIndex = round(dampedDrag.value).toInt()
                        if (slotIndex != hapticIndex) {
                            hapticIndex = slotIndex
                            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                        }
                    }
                    if (moving) {
                        target = round(dampedDrag.value).toInt().coerceIn(0, last)
                        dragging = false
                        settleTick++
                        dampedDrag.animateToValue(target.toFloat())
                        scope.launch { offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f)) }
                    } else {
                        dampedDrag.release()
                    }
                }
            }
        ) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .size(barWidth, barHeight)
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { RoundedCornerShape(barHeight / 2) },
                        effects = {
                            vibrancy()
                            blur(8.dp.toPx())
                            lens(24.dp.toPx(), 24.dp.toPx())
                        },
                        onDrawSurface = { drawRect(barTint) },
                    )
            )

            // Kyant's press highlight: a soft additive glow that follows the finger.
            Canvas(
                Modifier
                    .align(Alignment.BottomCenter)
                    .size(barWidth, barHeight)
                    .clip(RoundedCornerShape(barHeight / 2))
            ) {
                val p = dampedDrag.pressProgress
                if (p > 0.002f) {
                    drawRect(Color.White.copy(alpha = 0.08f * p), blendMode = BlendMode.Plus)
                    val center = Offset(pressPos.x, pressPos.y - (boxHeight - barHeight).toPx())
                    val radius = size.minDimension * 1.5f
                    drawCircle(
                        brush = Brush.radialGradient(
                            0f to Color.White.copy(alpha = 0.15f * p),
                            1f to Color.Transparent,
                            center = center,
                        ),
                        radius = radius,
                        center = center,
                        blendMode = BlendMode.Plus,
                    )
                }
            }

            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .size(barWidth, barHeight)
                    .padding(start = inset, end = inset, top = 4.dp, bottom = 4.dp)
            ) {
                Page.entries.forEachIndexed { i, item ->
                    val active = item == current
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                target = i
                                settleTick++
                                dampedDrag.animateToValue(i.toFloat())
                            }
                            .semantics {
                                role = Role.Tab
                                selected = active
                                contentDescription = item.label
                            }
                            .graphicsLayer { alpha = 1f - 0.45f * abs(dampedDrag.value - i).coerceIn(0f, 1f) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Image(
                                    painter = painterResource(item.icon),
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    colorFilter = ColorFilter.tint(if (active) accent else colors.text),
                                )
                                Spacer(Modifier.height(2.dp))
                                Label(
                                    item.label,
                                    color = if (active) accent else colors.text,
                                    size = 10.sp,
                                    weight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            }
                            if (item == Page.About && badge) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 4.dp, y = (-2).dp)
                                        .size(6.dp)
                                        .background(Color(0xFFFF3B30), CircleShape)
                                )
                            }
                        }
                    }
                }
            }

            // Accent-tinted ghost of the labels, captured invisibly so the sliding pill
            // refracts the tab text the way CoolApk's combined backdrop does.
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .alpha(0f)
                    .layerBackdrop(tabsBackdrop)
                    .size(barWidth, barHeight)
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { RoundedCornerShape(barHeight / 2) },
                        effects = {
                            val p = dampedDrag.pressProgress
                            vibrancy()
                            blur(8.dp.toPx())
                            lens(24.dp.toPx() * p, 24.dp.toPx() * p)
                        },
                        highlight = { Highlight.Default.copy(alpha = dampedDrag.pressProgress) },
                        onDrawSurface = { drawRect(barTint) },
                    )
                    .padding(start = inset, end = inset, top = 4.dp, bottom = 4.dp)
                    .graphicsLayer(colorFilter = ColorFilter.tint(accent))
            ) {
                Page.entries.forEach { item ->
                    Box(
                        Modifier.weight(1f).fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(
                                painter = painterResource(item.icon),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                colorFilter = ColorFilter.tint(Color.White),
                            )
                            Spacer(Modifier.height(2.dp))
                            Label(item.label, color = colors.text, size = 10.sp, weight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // The travelling pill, topmost: its lens samples the aurora plus the captured
            // label ghost, so everything it passes over bends through the glass.
            Box(
                Modifier
                    .size(pillWidth, pillHeight)
                    .drawBackdrop(
                        backdrop = pillBackdrop,
                        shape = { RoundedCornerShape(pillHeight / 2) },
                        effects = {
                            val p = dampedDrag.pressProgress
                            lens(10.dp.toPx() * p, 14.dp.toPx() * p, chromaticAberration = true)
                        },
                        highlight = { Highlight.Default.copy(alpha = dampedDrag.pressProgress) },
                        shadow = { Shadow(alpha = dampedDrag.pressProgress) },
                        innerShadow = { InnerShadow(radius = 8.dp * dampedDrag.pressProgress, alpha = dampedDrag.pressProgress) },
                        // Travel and the velocity squash live in layerBlock: the library inverts
                        // it when sampling the backdrop, keeping the refraction aligned.
                        layerBlock = {
                            translationX = inset.toPx() + slot.toPx() * dampedDrag.value - (size.width - slot.toPx()) / 2f
                            translationY = (boxHeight - barHeight + (barHeight - pillHeight) / 2).toPx()
                            scaleX = dampedDrag.scaleX
                            scaleY = dampedDrag.scaleY
                            val v = dampedDrag.velocity / 10f
                            scaleX /= 1f - (v * 0.75f).coerceIn(-0.2f, 0.2f)
                            scaleY *= 1f - (v * 0.25f).coerceIn(-0.2f, 0.2f)
                        },
                        onDrawSurface = {
                            val p = dampedDrag.pressProgress
                            drawRect(
                                if (colors.dark) Color.White.copy(alpha = 0.1f)
                                else Color.Black.copy(alpha = 0.1f),
                                alpha = 1f - p,
                            )
                            drawRect(Color.Black.copy(alpha = 0.03f * p))
                        },
                    )
            )
        }
}

@Composable
private fun UpdateMiniPill(backdrop: Backdrop, state: UpdateUi, onClick: () -> Unit) {
    val colors = LocalAppColors.current
    Box(
        Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomEnd,
    ) {
        GlassPanel(
            backdrop = backdrop,
            modifier = Modifier.padding(end = 20.dp, bottom = 96.dp),
            cornerRadius = 22.dp,
            onClick = onClick,
        ) {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when (state) {
                    is UpdateUi.Downloading -> {
                        MiniRing(state.progress, colors.accent)
                        Spacer(Modifier.size(8.dp))
                        Label(
                            "正在下载 v${state.info.version} · ${(state.progress * 100).toInt()}%",
                            color = colors.text.copy(alpha = 0.82f),
                            size = 13.sp,
                        )
                    }
                    is UpdateUi.Downloaded -> Label(
                        "v${state.info.version} 已下载 · 点击安装",
                        color = colors.text.copy(alpha = 0.82f),
                        size = 13.sp,
                    )
                    else -> Label(
                        "更新未完成 · 点击查看",
                        color = colors.text.copy(alpha = 0.82f),
                        size = 13.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniRing(progress: Float, color: Color) {
    Canvas(Modifier.size(16.dp)) {
        val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        drawArc(color.copy(alpha = 0.25f), 0f, 360f, false, style = stroke)
        drawArc(color, -90f, 360f * progress.coerceIn(0f, 1f), false, style = stroke)
    }
}
