package com.jasonbelife.smartisan.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jasonbelife.smartisan.data.ReleaseInfo
import com.kyant.backdrop.Backdrop
import java.io.File

sealed interface UpdateUi {
    data object Checking : UpdateUi
    data object UpToDate : UpdateUi
    data class Available(val info: ReleaseInfo) : UpdateUi
    data class Downloading(val info: ReleaseInfo, val progress: Float) : UpdateUi
    data class Downloaded(val info: ReleaseInfo, val file: File) : UpdateUi
    data class Failed(val message: String) : UpdateUi
}

@Composable
fun UpdateDialog(
    backdrop: Backdrop,
    state: UpdateUi,
    currentVersion: String,
    onDismiss: () -> Unit,
    onDownload: (ReleaseInfo) -> Unit,
    onInstall: (File) -> Unit,
    onRetry: () -> Unit,
    onMinimize: () -> Unit = {},
    onCancelDownload: () -> Unit = {},
) {
    val colors = LocalAppColors.current
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.3f))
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
                .padding(horizontal = 32.dp)
                .widthIn(max = 340.dp),
            cornerRadius = 34.dp,
            onClick = {},
        ) {
            Column(Modifier.padding(horizontal = 24.dp, vertical = 24.dp)) {
            when (state) {
                UpdateUi.Checking -> {
                    Title("检查更新")
                    Spacer(Modifier.height(20.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spinner(color = colors.accent)
                        Spacer(Modifier.size(12.dp))
                        Label("正在检查更新…", color = colors.text.copy(alpha = 0.7f), size = 14.sp)
                    }
                    Spacer(Modifier.height(22.dp))
                    Buttons(secondary = "取消", onSecondary = onDismiss)
                }
                UpdateUi.UpToDate -> {
                    Title("已是最新版本")
                    Spacer(Modifier.height(8.dp))
                    Label(
                        "当前版本 v$currentVersion，没有可用的更新。",
                        color = colors.text.copy(alpha = 0.65f),
                        size = 14.sp,
                    )
                    Spacer(Modifier.height(22.dp))
                    Buttons(primary = "好的", onPrimary = onDismiss)
                }
                is UpdateUi.Available -> {
                    Title("发现新版本 v${state.info.version}")
                    Spacer(Modifier.height(8.dp))
                    Label(
                        "当前版本 v$currentVersion",
                        color = colors.text.copy(alpha = 0.5f),
                        size = 13.sp,
                    )
                    if (!state.info.notes.isNullOrBlank()) {
                        Spacer(Modifier.height(14.dp))
                        Column(
                            Modifier
                                .heightIn(max = 170.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            Label(
                                state.info.notes,
                                color = colors.text.copy(alpha = 0.72f),
                                size = 13.sp,
                            )
                        }
                    }
                    Spacer(Modifier.height(22.dp))
                    Buttons(
                        secondary = "稍后",
                        onSecondary = onDismiss,
                        primary = "下载并安装",
                        onPrimary = { onDownload(state.info) },
                    )
                }
                is UpdateUi.Downloading -> {
                    Title("正在下载 v${state.info.version}")
                    Spacer(Modifier.height(18.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(colors.text.copy(alpha = 0.12f))
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(state.progress.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .background(colors.accent)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Label(
                        "${(state.progress * 100).toInt()}%",
                        color = colors.text.copy(alpha = 0.55f),
                        size = 13.sp,
                    )
                    Spacer(Modifier.height(22.dp))
                    Buttons(
                        secondary = "取消下载",
                        onSecondary = onCancelDownload,
                        primary = "后台下载",
                        onPrimary = onMinimize,
                    )
                }
                is UpdateUi.Downloaded -> {
                    Title("下载完成")
                    Spacer(Modifier.height(8.dp))
                    Label(
                        "v${state.info.version} 已下载，是否立即安装？",
                        color = colors.text.copy(alpha = 0.65f),
                        size = 14.sp,
                    )
                    Spacer(Modifier.height(22.dp))
                    Buttons(
                        secondary = "稍后",
                        onSecondary = onDismiss,
                        primary = "立即安装",
                        onPrimary = { onInstall(state.file) },
                    )
                }
                is UpdateUi.Failed -> {
                    Title("检查更新失败")
                    Spacer(Modifier.height(8.dp))
                    Label(state.message, color = colors.text.copy(alpha = 0.65f), size = 14.sp)
                    Spacer(Modifier.height(22.dp))
                    Buttons(
                        secondary = "取消",
                        onSecondary = onDismiss,
                        primary = "重试",
                        onPrimary = onRetry,
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun Title(text: String) {
    Label(text, color = LocalAppColors.current.text, size = 20.sp, weight = FontWeight.SemiBold)
}

@Composable
private fun Buttons(
    primary: String? = null,
    onPrimary: () -> Unit = {},
    secondary: String? = null,
    onSecondary: () -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (secondary != null) {
            Pill(secondary, primary = false, onClick = onSecondary)
        }
        if (primary != null) {
            if (secondary != null) Spacer(Modifier.size(10.dp))
            Pill(primary, primary = true, onClick = onPrimary)
        }
    }
}

@Composable
private fun Pill(text: String, primary: Boolean, onClick: () -> Unit) {
    val colors = LocalAppColors.current
    Box(
        Modifier
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .background(if (primary) colors.accent else colors.text.copy(alpha = 0.08f))
            .padding(horizontal = 20.dp, vertical = 11.dp)
    ) {
        Label(
            text,
            color = if (primary) Color.White else colors.text.copy(alpha = 0.8f),
            size = 14.sp,
            weight = FontWeight.Medium,
        )
    }
}

@Composable
private fun Spinner(color: Color) {
    val angle by rememberInfiniteTransition(label = "spinner").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
        label = "spinnerAngle",
    )
    Canvas(Modifier.size(24.dp).rotate(angle)) {
        drawArc(
            color = color,
            startAngle = 0f,
            sweepAngle = 270f,
            useCenter = false,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}
