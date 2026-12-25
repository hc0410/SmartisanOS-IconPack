package com.jasonbelife.smartisan.ui

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jasonbelife.smartisan.R
import com.jasonbelife.smartisan.data.IconIndex
import com.kyant.backdrop.Backdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private const val AUTHOR = "Jasonbelife"
internal const val EMAIL = "huangchengaiq@gmail.com"

private data class Guide(
    val name: String,
    val note: String? = null,
    val steps: List<String>,
)

private val Guides = listOf(
    Guide(
        name = "vivo",
        steps = listOf(
            "打开设置",
            "进入「桌面、锁屏与壁纸」",
            "下滑找到「图标」",
            "在「风格」里找到安装的图标包",
        ),
        note = "需最新的 OriginOS 7 系统",
    ),
    Guide(
        name = "OPPO / 一加 / 真我",
        steps = listOf(
            "安装下载好的图标包 APK",
            "返回桌面，长按空白处",
            "选择「壁纸与个性化」→「图标」，找到已安装的图标包，应用即可",
        ),
    ),
    Guide(
        name = "魅族",
        steps = listOf(
            "长按桌面空白处 →「桌面设置」→「图标风格」",
            "找到已安装的图标包，应用即可",
        ),
    ),
    Guide(
        name = "三星",
        steps = listOf(
            "打开 Good Lock，进入「主题公园」",
            "选择「图标」，点击「新建」",
            "点击中间图标包上方的蓝色图标",
            "找到已安装的第三方图标包",
            "点击右上角的下载按钮，命名后保存",
            "应用即可",
        ),
    ),
)

@Composable
fun IconsScreen() {
    val launcherCenter = remember { mutableStateOf(Offset.Zero) }
    var launcherOn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { launcherOn = true }

    Box(Modifier.fillMaxSize()) {
        FireworkLauncher(
            visible = launcherOn,
            center = launcherCenter,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
        FireworkShow(icons = IconIndex.icons, from = launcherCenter)
    }
}

private class Rocket(
    val icon: Int,
    val dx: Float,
    val apexY: Float,
    val fallY: Float,
    val riseMs: Long,
    val fallMs: Long,
    val sizeDp: Float,
    val tilt: Float,
)

private fun rollRocket(icons: IntArray, screenH: Float, density: Density): Rocket {
    val rnd = Random
    return Rocket(
        icon = icons[rnd.nextInt(icons.size)],
        dx = with(density) { (rnd.nextFloat() * 340f - 170f).dp.toPx() },
        apexY = screenH * (0.6f + rnd.nextFloat() * 0.18f),
        fallY = screenH * (0.34f + rnd.nextFloat() * 0.22f),
        riseMs = 850L + (rnd.nextFloat() * 300f).toLong(),
        fallMs = 1150L + (rnd.nextFloat() * 350f).toLong(),
        sizeDp = 54f + rnd.nextFloat() * 22f,
        tilt = rnd.nextFloat() * 40f - 20f,
    )
}

@Composable
private fun FireworkShow(icons: IntArray, from: State<Offset>) {
    if (icons.isEmpty()) return
    val density = LocalDensity.current
    val screenH = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
    Box(Modifier.fillMaxSize()) {
        repeat(16) { slot ->
            RocketView(slot = slot, icons = icons, from = from, screenH = screenH)
        }
    }
}

@Composable
private fun RocketView(slot: Int, icons: IntArray, from: State<Offset>, screenH: Float) {
    val density = LocalDensity.current
    var roll by remember { mutableStateOf(rollRocket(icons, screenH, density)) }
    val t = remember { Animatable(0f) }
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(slot * 150L)
        started = true
        while (isActive) {
            t.snapTo(0f)
            t.animateTo(1f, tween((roll.riseMs + roll.fallMs).toInt(), easing = LinearEasing))
            delay(200L + (Random.nextFloat() * 600f).toLong())
            roll = rollRocket(icons, screenH, density)
        }
    }
    val r = roll
    val half = with(density) { r.sizeDp.dp.toPx() } / 2f
    val riseMs = r.riseMs
    val fallMs = r.fallMs
    val totalMs = (riseMs + fallMs).toFloat()
    val apexY = r.apexY
    val fallY = r.fallY
    val dx = r.dx
    val tilt = r.tilt
    // Per-frame math is read inside the offset/graphicsLayer lambdas (layout/draw time),
    // so a change in t.value / from.value only updates the layer — no per-frame recomposition.
    Box(
        Modifier
            .offset {
                val sv = from.value
                val ms = t.value * totalMs
                val u1 = (ms / riseMs).coerceIn(0f, 1f)
                val u2 = ((ms - riseMs) / fallMs).coerceIn(0f, 1f)
                val rise = 1f - (1f - u1) * (1f - u1)
                val x = dx * (u1 * 0.7f + u2 * 0.3f)
                val y = -apexY * rise + fallY * (u2 * u2)
                IntOffset((sv.x + x - half).roundToInt(), (sv.y + y - half).roundToInt())
            }
            .graphicsLayer {
                if (from.value == Offset.Zero) { alpha = 0f; return@graphicsLayer }
                val ms = t.value * totalMs
                val u1 = (ms / riseMs).coerceIn(0f, 1f)
                val u2 = ((ms - riseMs) / fallMs).coerceIn(0f, 1f)
                val rise = 1f - (1f - u1) * (1f - u1)
                val scale = if (u2 == 0f) 0.35f + 0.65f * rise else 1f - 0.3f * u2
                alpha = if (!started) 0f else if (u2 == 0f) min(1f, u1 * 6f) else 1f - u2
                scaleX = scale
                scaleY = scale
                rotationZ = tilt * rise
            },
    ) {
        Image(
            painter = painterResource(r.icon),
            contentDescription = null,
            modifier = Modifier.size(r.sizeDp.dp),
        )
    }
}

@Composable
private fun FireworkLauncher(visible: Boolean, center: MutableState<Offset>, modifier: Modifier = Modifier) {
    val a by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 300f),
        label = "launcherAlpha",
    )
    val s by animateFloatAsState(
        targetValue = if (visible) 1f else 0.4f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f),
        label = "launcherScale",
    )
    val rayColor = Color.White.copy(alpha = 0.85f)
    Box(
        modifier
            .navigationBarsPadding()
            .padding(bottom = 92.dp)
            .onGloballyPositioned { c ->
                val top = c.positionInWindow()
                center.value = Offset(top.x + c.size.width / 2f, top.y + c.size.height / 2f)
            }
            .graphicsLayer {
                alpha = a
                scaleX = s
                scaleY = s
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(58.dp)) {
            val r = size.minDimension / 2f - 9.dp.toPx()
            for (i in 0 until 10) {
                val ang = i * 36.0 * kotlin.math.PI / 180.0
                val dx = cos(ang).toFloat()
                val dy = sin(ang).toFloat()
                drawLine(
                    rayColor,
                    Offset(size.width / 2f + dx * (r + 3.dp.toPx()), size.height / 2f + dy * (r + 3.dp.toPx())),
                    Offset(size.width / 2f + dx * (r + 8.dp.toPx()), size.height / 2f + dy * (r + 8.dp.toPx())),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
        Box(
            Modifier
                .size(40.dp)
                .background(Color(0xFFA81E22), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_splash_hammer),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
fun AboutScreen(
    backdrop: Backdrop,
    onCheckUpdate: () -> Unit,
    saveProgress: Float?,
    onSaveApk: () -> Unit,
    onCancelSave: () -> Unit = {},
    newVersion: Boolean = false,
) {
    val context = LocalContext.current
    val colors = LocalAppColors.current
    var openGuide by remember { mutableStateOf<Int?>(null) }
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }

    // Like 适配, the page runs to the top edge: the inset is leading scroll content, so the
    // cards scroll beneath the status bar instead of being cut off at it.
    val listTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(listTop))
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                // R.drawable.iconbb541585 is the 适配 row for the pack itself and is
                // rewritten by tools/import_icons.py, so the brand mark stays separate.
                painter = painterResource(R.drawable.about_logo),
                contentDescription = null,
                modifier = Modifier.size(78.dp),
            )
            Spacer(Modifier.height(18.dp))
            Label("Smartisan IconPack", color = colors.text, size = 30.sp, weight = FontWeight.Bold, maxLines = 1)
            Spacer(Modifier.height(12.dp))
            Label(
                "THE PRIDE & JOY OF AN ARTISAN",
                color = colors.text.copy(alpha = 0.38f),
                size = 10.sp,
                weight = FontWeight.Medium,
                letterSpacing = 2.sp,
            )
        }
        Spacer(Modifier.height(36.dp))

        GlassPanel(
            backdrop = backdrop,
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 34.dp,
        ) {
            Column(Modifier.padding(horizontal = 24.dp, vertical = 10.dp)) {
                AboutRow("作者", AUTHOR)
                HorizontalDivider()
                AboutRow("图标数量", IconIndex.packages.size.toString())
                HorizontalDivider()
                AboutRow("检查更新", "v$versionName", onClick = onCheckUpdate, badge = newVersion)
                HorizontalDivider()
                AboutRow(
                    label = "最新安装包下载",
                    value = saveProgress?.let { "${(it * 100).toInt()}% · 点击取消" } ?: "下载",
                    onClick = { if (saveProgress == null) onSaveApk() else onCancelSave() },
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        GlassPanel(
            backdrop = backdrop,
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 34.dp,
        ) {
            Column(Modifier.padding(horizontal = 24.dp, vertical = 4.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Label("使用方法", color = colors.text.copy(alpha = 0.7f), size = 16.sp)
                    Label("点击品牌查看步骤", color = colors.text.copy(alpha = 0.4f), size = 13.sp)
                }
                Guides.forEachIndexed { i, guide ->
                    HorizontalDivider()
                    GuideRow(
                        guide = guide,
                        expanded = openGuide == i,
                        onClick = { openGuide = if (openGuide == i) null else i },
                    )
                }
            }
        }

        Spacer(Modifier.height(120.dp))
    }
}

@Composable
private fun GuideRow(guide: Guide, expanded: Boolean, onClick: () -> Unit) {
    val colors = LocalAppColors.current
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
    ) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Label(guide.name, color = colors.text, size = 16.sp, weight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Chevron(expanded, colors.text.copy(alpha = 0.5f))
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(
                Modifier.padding(start = 2.dp, end = 2.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                guide.steps.forEachIndexed { i, step ->
                    Label("${i + 1}.  $step", color = colors.text.copy(alpha = 0.72f), size = 14.sp)
                }
                if (guide.note != null) {
                    Label(
                        "注：${guide.note}",
                        color = colors.text.copy(alpha = 0.5f),
                        size = 13.sp,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Chevron(open: Boolean, color: Color) {
    val angle by animateFloatAsState(if (open) 180f else 0f, label = "chevron")
    Canvas(Modifier.size(14.dp).rotate(angle)) {
        val w = size.minDimension * 0.15f
        drawLine(color, Offset(size.width * 0.2f, size.height * 0.38f), Offset(size.width * 0.5f, size.height * 0.66f), w)
        drawLine(color, Offset(size.width * 0.8f, size.height * 0.38f), Offset(size.width * 0.5f, size.height * 0.66f), w)
    }
}

@Composable
private fun AboutRow(label: String, value: String, onClick: (() -> Unit)? = null, badge: Boolean = false) {
    val colors = LocalAppColors.current
    Row(
        Modifier
            .fillMaxWidth()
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
            .padding(vertical = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label(label, color = colors.text.copy(alpha = 0.7f), size = 16.sp)
            if (badge) {
                Spacer(Modifier.size(8.dp))
                Box(Modifier.size(8.dp).background(Color(0xFFFF3B30), CircleShape))
            }
        }
        Label(value, color = colors.text, size = 17.sp, weight = FontWeight.SemiBold)
    }
}

@Composable
private fun HorizontalDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(0.7.dp)
            .background(LocalAppColors.current.text.copy(alpha = 0.1f))
    )
}
