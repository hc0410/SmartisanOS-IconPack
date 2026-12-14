package com.jasonbelife.smartisan.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import kotlinx.coroutines.delay

@Composable
fun SearchBar(
    backdrop: Backdrop,
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    val focusManager = LocalFocusManager.current
    var expanded by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    BackHandler(enabled = expanded) {
        expanded = false
        focusManager.clearFocus()
    }
    LaunchedEffect(expanded) {
        if (!expanded) return@LaunchedEffect
        delay(80)
        runCatching { focus.requestFocus() }
    }

    Box(
        modifier
            .statusBarsPadding()
            .padding(top = 14.dp, start = 20.dp, end = 20.dp)
            .fillMaxWidth(),
        contentAlignment = Alignment.CenterEnd,
    ) {
        AnimatedVisibility(
            visible = !expanded,
            enter = fadeIn(tween(160, delayMillis = 140)),
            exit = fadeOut(tween(90)),
        ) {
            GlassPanel(
                backdrop = backdrop,
                modifier = Modifier.size(46.dp),
                cornerRadius = 23.dp,
                onClick = { expanded = true },
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    SearchGlyph(
                        Modifier.size(18.dp),
                        color = if (query.isEmpty()) colors.text else colors.accent,
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(160, delayMillis = 60)) +
                expandHorizontally(expandFrom = Alignment.End, animationSpec = tween(280)),
            exit = fadeOut(tween(90)) +
                shrinkHorizontally(shrinkTowards = Alignment.End, animationSpec = tween(220)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            GlassPanel(
                backdrop = backdrop,
                modifier = Modifier.fillMaxWidth().height(46.dp),
                cornerRadius = 23.dp,
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SearchGlyph(Modifier.size(18.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(color = colors.text, fontSize = 15.sp),
                        cursorBrush = SolidColor(colors.text),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp)
                            .focusRequester(focus),
                        decorationBox = { innerTextField ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (query.isEmpty()) {
                                    Label(
                                        "搜索中文名 / 包名 / 启动项",
                                        color = colors.text.copy(alpha = 0.5f),
                                        size = 15.sp,
                                    )
                                }
                                innerTextField()
                            }
                        },
                    )
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                if (query.isEmpty()) {
                                    expanded = false
                                    focusManager.clearFocus()
                                } else {
                                    onQueryChange("")
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (query.isNotEmpty()) {
                            CloseGlyph(Modifier.size(14.dp), color = colors.text.copy(alpha = 0.8f))
                        }
                    }
                }
            }
        }
    }
}
