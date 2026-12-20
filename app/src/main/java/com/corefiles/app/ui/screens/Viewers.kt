package com.corefiles.app.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    var currentPage by remember(file.absolutePath) { mutableIntStateOf(0) }
    var pageBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var scale by remember(currentPage) { mutableFloatStateOf(1f) }
    var offsetX by remember(currentPage) { mutableFloatStateOf(0f) }
    var offsetY by remember(currentPage) { mutableFloatStateOf(0f) }

    LaunchedEffect(file.absolutePath) {
        DocumentEngine.getPdfPageCount(file)
            .onSuccess { pageCount = it }
            .onFailure { errorMsg = it.message ?: "Unable to open PDF" }
    }

    LaunchedEffect(file.absolutePath, currentPage, pageCount) {
        if (pageCount > 0) {
            pageBitmap = null
            DocumentEngine.renderPdfPage(file, currentPage, targetWidth = 1440)
                .onSuccess { pageBitmap = it }
                .onFailure { errorMsg = it.message ?: "Page render error" }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CoreColors.Bg)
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
                    if (pageCount > 0) "PDF · Page ${currentPage + 1} / $pageCount · ${FileRepository.formatSize(file.length())}" else "PDF Document",
                    style = MaterialTheme.typography.labelSmall.copy(color = CoreColors.TextSecondary)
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
                .background(Color(0xFF0A0A09))
                .pointerInput(currentPage) {
                    detectTapGestures(onDoubleTap = {
                        scale = if (scale > 1.2f) 1f else 2f
                        offsetX = 0f
                        offsetY = 0f
                    })
                }
                .pointerInput(currentPage) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val next = (scale * zoom).coerceIn(1f, 4f)
                        scale = next
                        if (next > 1f) {
                            offsetX += pan.x
                            offsetY += pan.y
                        } else {
                            offsetX = 0f
                            offsetY = 0f
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            when {
                errorMsg != null -> Text(errorMsg!!, color = CoreColors.Danger, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(20.dp))
                pageBitmap != null -> Image(
                    bitmap = pageBitmap!!,
                    contentDescription = "Page ${currentPage + 1}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offsetX,
                            translationY = offsetY
                        )
                )
                else -> CircularProgressIndicator(color = CoreColors.Terracotta)
            }
        }

        if (pageCount > 1) {
            HorizontalDivider(color = CoreColors.Border, thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CoreColors.Surface)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { if (currentPage > 0) currentPage-- }, enabled = currentPage > 0) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Prev", tint = if (currentPage > 0) CoreColors.TextPrimary else CoreColors.TextMuted)
                }
                Text(
                    "Page ${currentPage + 1} of $pageCount",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace, color = CoreColors.Terracotta)
                )
                IconButton(onClick = { if (currentPage < pageCount - 1) currentPage++ }, enabled = currentPage < pageCount - 1) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next", tint = if (currentPage < pageCount - 1) CoreColors.TextPrimary else CoreColors.TextMuted)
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
            .background(Color(0xFF0A0A09))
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
                Text(
                    "$dim${FileRepository.formatSize(file.length())}",
                    style = MaterialTheme.typography.labelSmall.copy(color = CoreColors.TextSecondary)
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
                        scale = if (scale > 1.2f) 1f else 2.5f
                        offsetX = 0f
                        offsetY = 0f
                    })
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val next = (scale * zoom).coerceIn(1f, 5f)
                        scale = next
                        if (next > 1f) {
                            offsetX += pan.x
                            offsetY += pan.y
                        } else {
                            offsetX = 0f
                            offsetY = 0f
                        }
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
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offsetX,
                            translationY = offsetY
                        )
                )
            } else {
                Spacer(Modifier.size(1.dp))
                Text("Unable to decode image", color = CoreColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
