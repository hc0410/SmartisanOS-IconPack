package com.jasonbelife.smartisan.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jasonbelife.smartisan.data.IconIndex
import com.kyant.backdrop.Backdrop

private class PackIcon(val index: Int, val name: String, val firstPackage: String, val haystack: String)

// One lowercase haystack per entry: rebuilding it on every keystroke was measurably slower
// than the filter itself.
private val packIcons: List<PackIcon> by lazy {
    IconIndex.names.mapIndexed { i, name ->
        val block = IconIndex.packages[i]
        PackIcon(
            index = i,
            name = name,
            firstPackage = block.substringBefore(' '),
            haystack = (block + " " + IconIndex.components[i] + " " + name).lowercase(),
        )
    }
}

private fun searchPackIcons(keyword: String): List<PackIcon> {
    if (keyword.isEmpty()) return emptyList()
    val k = keyword.lowercase()
    return packIcons.filter { it.haystack.contains(k) }
        .sortedByDescending { it.name.lowercase().startsWith(k) }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IconSearchResults(
    backdrop: Backdrop,
    query: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val keyword = query.trim()
    val hits = remember(keyword) { searchPackIcons(keyword) }

    AnimatedVisibility(
        visible = keyword.isNotEmpty(),
        enter = fadeIn(tween(180, delayMillis = 70)) + slideInVertically(tween(240)) { it / 8 },
        exit = fadeOut(tween(90)),
        modifier = modifier,
    ) {
        GlassPanel(
            backdrop = backdrop,
            modifier = Modifier.fillMaxSize(),
            cornerRadius = 30.dp,
        ) {
            if (hits.isEmpty()) {
                Label(
                    "没有找到「$keyword」",
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 24.dp),
                    color = colors.text.copy(alpha = 0.6f),
                    size = 15.sp,
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(hits, key = { it.index }) { hit ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        clipboard.setText(AnnotatedString(hit.firstPackage))
                                        Toast.makeText(context, "已复制 ${hit.firstPackage}", Toast.LENGTH_SHORT).show()
                                    },
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Image(
                                painter = painterResource(IconIndex.icons[hit.index]),
                                contentDescription = hit.name,
                                modifier = Modifier.size(46.dp),
                            )
                            Spacer(Modifier.height(6.dp))
                            Label(
                                hit.name,
                                modifier = Modifier.fillMaxWidth(),
                                color = colors.text.copy(alpha = 0.78f),
                                size = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}
