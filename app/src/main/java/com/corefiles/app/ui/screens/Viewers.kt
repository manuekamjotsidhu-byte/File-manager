package com.corefiles.app.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.corefiles.app.data.DocumentEngine
import com.corefiles.app.data.FileRepository
import com.corefiles.app.ui.theme.CoreColors
import java.io.File

@Composable
fun FullPdfViewerScreen(
    file: File,
    displayName: String,
    onBack: () -> Unit,
    onShare: () -> Unit
) {
    BackHandler { onBack() }

    var pageCount by remember(file.absolutePath) { mutableIntStateOf(0) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val pageCache = remember(file.absolutePath) { mutableStateMapOf<Int, ImageBitmap>() }
    val listState = rememberLazyListState()
    val visiblePage by remember { derivedStateOf { listState.firstVisibleItemIndex + 1 } }

    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(file.absolutePath) {
        DocumentEngine.getPdfPageCount(file)
            .onSuccess { pageCount = it }
            .onFailure { errorMsg = it.message ?: "Unable to open PDF" }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0B0A))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CoreColors.Surface)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = CoreColors.TextPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(displayName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (pageCount > 0) "Page $visiblePage of $pageCount · ${FileRepository.formatSize(file.length())}" else FileRepository.formatSize(file.length()),
                    style = MaterialTheme.typography.labelSmall.copy(color = CoreColors.TextSecondary, fontFamily = FontFamily.Monospace)
                )
            }
            IconButton(onClick = onShare) {
                Icon(Icons.Rounded.Share, contentDescription = "Share", tint = CoreColors.TextSecondary, modifier = Modifier.size(20.dp))
            }
        }
        HorizontalDivider(color = CoreColors.Border, thickness = 1.dp)

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = {
                        scale = if (scale > 1.2f) 1f else 2f
                        offsetX = 0f
                    })
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val next = (scale * zoom).coerceIn(1f, 3.5f)
                        scale = next
                        offsetX = if (next > 1f) (offsetX + pan.x).coerceIn(-600f, 600f) else 0f
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            when {
                errorMsg != null -> Text(errorMsg!!, color = CoreColors.Danger, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(20.dp))
                pageCount == 0 -> CircularProgressIndicator(color = CoreColors.Terracotta)
                else -> LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offsetX
                        )
                ) {
                    items(pageCount, key = { it }) { pageIdx ->
                        val cached = pageCache[pageIdx]
                        LaunchedEffect(file.absolutePath, pageIdx) {
                            if (pageCache[pageIdx] == null) {
                                DocumentEngine.renderPdfPage(file, pageIdx, targetWidth = 1280)
                                    .onSuccess {
                                        if (pageCache.size > 16) {
                                            val oldest = pageCache.keys.minByOrNull { k -> kotlin.math.abs(k - pageIdx) * -1 }
                                            if (oldest != null && oldest != pageIdx) pageCache.remove(oldest)
                                        }
                                        pageCache[pageIdx] = it
                                    }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.White)
                                .border(1.dp, CoreColors.Border, RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (cached != null) {
                                Image(
                                    bitmap = cached,
                                    contentDescription = "Page ${pageIdx + 1}",
                                    contentScale = ContentScale.FillWidth,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(0.707f)
                                        .background(CoreColors.Surface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = CoreColors.Terracotta,
                                        modifier = Modifier.size(26.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FullImageViewerScreen(
    file: File,
    displayName: String,
    onBack: () -> Unit,
    onShare: () -> Unit
) {
    BackHandler { onBack() }

    val decoded = remember(file.absolutePath) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val w = bounds.outWidth
            val h = bounds.outHeight
            var sample = 1
            while (w / sample > 2048 || h / sample > 2048) sample *= 2
            val bmp = BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
            Triple(bmp?.asImageBitmap(), w, h)
        } catch (_: Exception) {
            Triple(null, 0, 0)
        }
    }

    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0B0A))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CoreColors.Surface)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = CoreColors.TextPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(displayName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val dim = if (decoded.second > 0) "${decoded.second}×${decoded.third} · " else ""
                Text("$dim${FileRepository.formatSize(file.length())}", style = MaterialTheme.typography.labelSmall.copy(color = CoreColors.TextSecondary))
            }
            IconButton(onClick = onShare) {
                Icon(Icons.Rounded.Share, contentDescription = "Share", tint = CoreColors.TextSecondary, modifier = Modifier.size(20.dp))
            }
        }
        HorizontalDivider(color = CoreColors.Border, thickness = 1.dp)

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = {
                        scale = if (scale > 1.2f) 1f else 2.5f
                        offsetX = 0f
                        offsetY = 0f
                    })
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val next = (scale * zoom).coerceIn(1f, 5f)
                        scale = next
                        if (next > 1f) { offsetX += pan.x; offsetY += pan.y }
                        else { offsetX = 0f; offsetY = 0f }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            val bmp = decoded.first
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = displayName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().graphicsLayer(scaleX = scale, scaleY = scale, translationX = offsetX, translationY = offsetY)
                )
            } else {
                Spacer(Modifier.size(1.dp))
                Text("Unable to decode image", color = CoreColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
