package com.jasonbelife.smartisan.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.jasonbelife.smartisan.R
import com.jasonbelife.smartisan.data.IconIndex
import com.kyant.backdrop.Backdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator

data class RequestableApp(
    val label: String,
    val packageName: String,
    val activityName: String,
    val icon: ImageBitmap,
) {
    val key: String get() = "$packageName/$activityName"
}

// Package-level: the reference list's activities can differ from what launchers resolve
// on real devices (e.g. Apple Music), which made themed apps read as unadapted.
private val adaptedPackages: Set<String> by lazy {
    IconIndex.packages.asSequence().flatMap { it.split(' ').asSequence() }.toSet()
}

// Themed drawable for a launcher entry: an exact component match wins, otherwise the
// first icon registered for that package, so a renamed activity still shows its art.
private val componentIcons: Map<String, Int> by lazy {
    val map = HashMap<String, Int>(4096)
    IconIndex.components.forEachIndexed { i, block ->
        for (line in block.split('\n')) if (line.isNotEmpty()) map.putIfAbsent(line, IconIndex.icons[i])
    }
    map
}

private val packageIcons: Map<String, Int> by lazy {
    val map = HashMap<String, Int>(2048)
    IconIndex.packages.forEachIndexed { i, block ->
        for (pkg in block.split(' ')) if (pkg.isNotEmpty()) map.putIfAbsent(pkg, IconIndex.icons[i])
    }
    map
}

private fun themedIcon(app: RequestableApp): Int =
    componentIcons["${app.packageName}/${app.activityName}"] ?: packageIcons[app.packageName] ?: 0

@Composable
fun rememberRequestableApps(): List<RequestableApp> {
    val context = LocalContext.current
    val apps by produceState(emptyList<RequestableApp>()) {
        value = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val collator = Collator.getInstance()
            pm.queryIntentActivities(intent, 0)
                .asSequence()
                .filter { it.activityInfo.packageName != context.packageName }
                .map { info ->
                    RequestableApp(
                        label = info.loadLabel(pm).toString(),
                        packageName = info.activityInfo.packageName,
                        activityName = info.activityInfo.name,
                        icon = info.loadIcon(pm).toBitmap(96, 96).asImageBitmap(),
                    )
                }
                .sortedWith { a, b -> collator.compare(a.label, b.label) }
                .toList()
        }
    }
    return apps
}

@Composable
fun RequestScreen(
    backdrop: Backdrop,
    query: String,
    apps: List<RequestableApp>,
    selected: SnapshotStateList<String>,
    searchExpanded: Boolean,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val colors = LocalAppColors.current
    val keyword = query.trim()
    // The collapsed circle only overlaps the right edge, but the expanded capsule spans
    // the full width, so the header has to slide in below it.
    val listTop by animateDpAsState(
        if (searchExpanded) WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 72.dp else 84.dp,
        tween(if (searchExpanded) 260 else 200),
        label = "requestListTop",
    )
    var onlyMissing by remember { mutableStateOf(false) }
    val missingCount = remember(apps) { apps.count { it.packageName !in adaptedPackages } }
    val shown = remember(keyword, apps, onlyMissing) {
        val base = if (keyword.isEmpty()) {
            apps
        } else {
            apps.filter {
                it.label.contains(keyword, ignoreCase = true) ||
                    it.packageName.contains(keyword, ignoreCase = true) ||
                    it.activityName.contains(keyword, ignoreCase = true)
            }
        }
        if (onlyMissing) base.filter { it.packageName !in adaptedPackages } else base
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = listTop, end = 16.dp, bottom = 168.dp),
        ) {
            item {
                Column(Modifier.padding(horizontal = 8.dp)) {
                    Label("图标适配", color = colors.text, size = 28.sp, weight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Label(
                        "勾选需要适配的应用，每次最多 5 个",
                        color = colors.text.copy(alpha = 0.62f),
                        size = 14.sp,
                    )
                    Spacer(Modifier.height(3.dp))
                    Label(
                        "长按可复制应用信息，发送后会打开邮件应用",
                        color = colors.text.copy(alpha = 0.42f),
                        size = 13.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                    MissingFilterChip(
                        text = if (missingCount > 0) "只显未适配 · $missingCount" else "已全部适配",
                        active = onlyMissing,
                        onClick = { onlyMissing = !onlyMissing },
                    )
                    Spacer(Modifier.height(14.dp))
                }
            }
            if (apps.isEmpty()) {
                item {
                    Box(
                        Modifier.fillMaxWidth().padding(top = 90.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Label("正在加载应用…", color = colors.text.copy(alpha = 0.5f), size = 15.sp)
                    }
                }
            }
            items(shown, key = { it.key }) { app ->
                val key = app.key
                RequestRow(
                    app = app,
                    adapted = app.packageName in adaptedPackages,
                    checked = key in selected,
                    onClick = {
                        when {
                            app.packageName in adaptedPackages -> toast(context, "该应用图标已适配，无需申请适配：${app.label}")
                            key in selected -> selected.remove(key)
                            selected.size >= 5 -> toast(context, "设计不易，每次最多申请5个图标适配")
                            else -> selected.add(key)
                        }
                    },
                    onLongClick = {
                        clipboard.setText(AnnotatedString(appInfo(app)))
                        toast(context, "复制[${app.label}]信息成功")
                    },
                )
            }
        }

        if (apps.isNotEmpty() && shown.isEmpty()) {
            Label(
                if (keyword.isNotEmpty()) "没有找到「$keyword」" else "所有应用都已适配",
                color = colors.text.copy(alpha = 0.6f),
                size = 15.sp,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        AnimatedVisibility(
            visible = selected.isNotEmpty(),
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 84.dp),
        ) {
            SendPill(
                backdrop = backdrop,
                count = selected.size,
                onClick = {
                    val chosen = apps.filter { it.key in selected }
                    sendRequestEmail(context, chosen)
                },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RequestRow(
    app: RequestableApp,
    adapted: Boolean,
    checked: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val colors = LocalAppColors.current
    val themed = if (adapted) remember(app.key) { themedIcon(app) } else 0
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (checked) colors.text.copy(alpha = 0.07f) else Color.Transparent)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (themed != 0) {
            Image(
                painter = painterResource(themed),
                contentDescription = null,
                modifier = Modifier.size(44.dp),
            )
        } else {
            Image(
                bitmap = app.icon,
                contentDescription = null,
                modifier = Modifier
                    .size(44.dp)
                    .graphicsLayer { alpha = if (adapted) 0.45f else 1f },
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Label(
                app.label,
                color = colors.text.copy(alpha = if (adapted) 0.45f else 1f),
                size = 15.sp,
                weight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Label(
                app.packageName,
                color = colors.text.copy(alpha = if (adapted) 0.28f else 0.55f),
                size = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Label(
                app.activityName,
                color = colors.text.copy(alpha = if (adapted) 0.2f else 0.35f),
                size = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        if (adapted) {
            Label("已适配", color = colors.text.copy(alpha = 0.35f), size = 11.sp)
        } else {
            CheckMark(checked = checked)
        }
    }
}

@Composable
private fun CheckMark(checked: Boolean) {
    val colors = LocalAppColors.current
    Canvas(Modifier.size(22.dp)) {
        val stroke = size.minDimension * 0.09f
        if (checked) {
            drawCircle(colors.text)
            drawLine(
                colors.backgroundTop,
                Offset(size.width * 0.28f, size.height * 0.52f),
                Offset(size.width * 0.43f, size.height * 0.67f),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
            drawLine(
                colors.backgroundTop,
                Offset(size.width * 0.43f, size.height * 0.67f),
                Offset(size.width * 0.73f, size.height * 0.34f),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        } else {
            drawCircle(
                colors.text.copy(alpha = 0.25f),
                radius = size.minDimension / 2 - stroke / 2,
                style = Stroke(stroke),
            )
        }
    }
}

@Composable
private fun SendPill(backdrop: Backdrop, count: Int, onClick: () -> Unit) {
    val colors = LocalAppColors.current
    Box(
        Modifier
            .glass(
                backdrop = backdrop,
                shape = { RoundedCornerShape(50) },
                tintScale = 1.1f,
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 22.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SendGlyph(Modifier.size(15.dp))
            Spacer(Modifier.width(8.dp))
            Label(
                "发送适配申请（$count/5）",
                color = colors.text,
                size = 15.sp,
                weight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun SendGlyph(modifier: Modifier = Modifier) {
    val color = LocalAppColors.current.text
    Canvas(modifier) {
        val plane = Path().apply {
            moveTo(size.width * 0.05f, size.height * 0.5f)
            lineTo(size.width * 0.95f, size.height * 0.08f)
            lineTo(size.width * 0.66f, size.height * 0.93f)
            lineTo(size.width * 0.46f, size.height * 0.57f)
            close()
        }
        drawPath(plane, color)
    }
}

@Composable
private fun MissingFilterChip(text: String, active: Boolean, onClick: () -> Unit) {
    val colors = LocalAppColors.current
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) colors.accent else colors.text.copy(alpha = 0.07f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Label(
            text,
            color = if (active) Color.White else colors.text.copy(alpha = 0.6f),
            size = 13.sp,
            weight = if (active) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

private fun sendRequestEmail(context: Context, chosen: List<RequestableApp>) {
    val body = buildString {
        append("图标包很棒，我还想要适配这些图标，设计师辛苦啦~\n\n")
        chosen.forEachIndexed { i, app ->
            append("${i + 1}. ")
            append(appInfo(app))
        }
    }
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$EMAIL"))
        .putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.app_name) + "图标适配申请")
        .putExtra(Intent.EXTRA_TEXT, body)
    context.startActivity(Intent.createChooser(intent, "发送申请适配邮件"))
}

private fun appInfo(app: RequestableApp) =
    "${app.label}\n包名：\n${app.packageName}\n启动类：\n${app.activityName}\n\n"

private fun toast(context: Context, message: String) {
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}
