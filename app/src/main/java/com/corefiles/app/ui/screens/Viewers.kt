package com.corefiles.app.ui.screens

import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.corefiles.app.data.DocumentEngine
import com.corefiles.app.data.FileRepository
import com.corefiles.app.ui.theme.CoreColors
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

data class MediaEntry(val file: File, val displayName: String)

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
                        .graphicsLayer(scaleX = scale, scaleY = scale, translationX = offsetX)
                ) {
                    items(pageCount, key = { it }) { pageIdx ->
                        val cached = pageCache[pageIdx]
                        LaunchedEffect(file.absolutePath, pageIdx) {
                            if (pageCache[pageIdx] == null) {
                                DocumentEngine.renderPdfPage(file, pageIdx, targetWidth = 1280)
                                    .onSuccess {
                                        if (pageCache.size > 16) {
                                            val farthest = pageCache.keys.maxByOrNull { k -> kotlin.math.abs(k - pageIdx) }
                                            if (farthest != null && farthest != pageIdx) pageCache.remove(farthest)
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
                                    modifier = Modifier.fillMaxWidth().aspectRatio(0.707f).background(CoreColors.Surface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = CoreColors.Terracotta, modifier = Modifier.size(26.dp), strokeWidth = 2.dp)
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
fun FullImagePagerScreen(
    entries: List<MediaEntry>,
    initialIndex: Int,
    onBack: () -> Unit,
    onShare: (File) -> Unit
) {
    BackHandler { onBack() }

    val safeInitial = initialIndex.coerceIn(0, (entries.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { entries.size })
    val current = entries.getOrNull(pagerState.currentPage) ?: return
    var pageZoomed by remember { mutableStateOf(false) }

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
                Text(current.displayName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val countLabel = if (entries.size > 1) "${pagerState.currentPage + 1} / ${entries.size} · " else ""
                Text(
                    "$countLabel${FileRepository.formatSize(current.file.length())}",
                    style = MaterialTheme.typography.labelSmall.copy(color = CoreColors.TextSecondary, fontFamily = FontFamily.Monospace)
                )
            }
            IconButton(onClick = { onShare(current.file) }) {
                Icon(Icons.Rounded.Share, contentDescription = "Share", tint = CoreColors.TextSecondary, modifier = Modifier.size(20.dp))
            }
        }
        HorizontalDivider(color = CoreColors.Border, thickness = 1.dp)

        HorizontalPager(
            state = pagerState,
            userScrollEnabled = !pageZoomed,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) { pageIdx ->
            val entry = entries[pageIdx]
            val decoded = remember(entry.file.absolutePath) {
                try {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(entry.file.absolutePath, bounds)
                    var sample = 1
                    while (bounds.outWidth / sample > 2048 || bounds.outHeight / sample > 2048) sample *= 2
                    BitmapFactory.decodeFile(
                        entry.file.absolutePath,
                        BitmapFactory.Options().apply { inSampleSize = sample }
                    )?.asImageBitmap()
                } catch (_: Exception) {
                    null
                }
            }

            var scale by remember(pageIdx) { mutableFloatStateOf(1f) }
            var offsetX by remember(pageIdx) { mutableFloatStateOf(0f) }
            var offsetY by remember(pageIdx) { mutableFloatStateOf(0f) }

            LaunchedEffect(pagerState.currentPage, scale) {
                if (pageIdx == pagerState.currentPage) pageZoomed = scale > 1.05f
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(pageIdx) {
                        detectTapGestures(onDoubleTap = {
                            if (scale > 1.15f) {
                                scale = 1f; offsetX = 0f; offsetY = 0f; pageZoomed = false
                            } else {
                                scale = 2.5f; pageZoomed = true
                            }
                        })
                    }
                    .then(
                        if (scale > 1.05f) {
                            Modifier.pointerInput(pageIdx) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val next = (scale * zoom).coerceIn(1f, 5f)
                                    scale = next
                                    if (next > 1.05f) {
                                        offsetX += pan.x; offsetY += pan.y; pageZoomed = true
                                    } else {
                                        offsetX = 0f; offsetY = 0f; pageZoomed = false
                                    }
                                }
                            }
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (decoded != null) {
                    Image(
                        bitmap = decoded,
                        contentDescription = entry.displayName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(scaleX = scale, scaleY = scale, translationX = offsetX, translationY = offsetY)
                    )
                } else {
                    Text("Unable to decode image", color = CoreColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
fun FullVideoPagerScreen(
    entries: List<MediaEntry>,
    initialIndex: Int,
    onBack: () -> Unit,
    onShare: (File) -> Unit
) {
    BackHandler { onBack() }

    val safeInitial = initialIndex.coerceIn(0, (entries.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { entries.size })
    val current = entries.getOrNull(pagerState.currentPage) ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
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
                Text(current.displayName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val countLabel = if (entries.size > 1) "${pagerState.currentPage + 1} / ${entries.size} · " else ""
                Text(
                    "$countLabel${FileRepository.formatSize(current.file.length())}",
                    style = MaterialTheme.typography.labelSmall.copy(color = CoreColors.TextSecondary, fontFamily = FontFamily.Monospace)
                )
            }
            IconButton(onClick = { onShare(current.file) }) {
                Icon(Icons.Rounded.Share, contentDescription = "Share", tint = CoreColors.TextSecondary, modifier = Modifier.size(20.dp))
            }
        }
        HorizontalDivider(color = CoreColors.Border, thickness = 1.dp)

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) { pageIdx ->
            val entry = entries[pageIdx]
            val isActive = pagerState.currentPage == pageIdx
            Box(modifier = Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            val mc = MediaController(ctx)
                            mc.setAnchorView(this)
                            setMediaController(mc)
                            setVideoURI(Uri.fromFile(entry.file))
                            setOnPreparedListener { mp ->
                                mp.isLooping = false
                                if (isActive) start()
                            }
                        }
                    },
                    update = { vv ->
                        if (isActive) {
                            if (!vv.isPlaying) vv.start()
                        } else {
                            if (vv.isPlaying) vv.pause()
                        }
                    },
                    onRelease = { vv -> vv.stopPlayback() },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
fun FullAudioPagerScreen(
    entries: List<MediaEntry>,
    initialIndex: Int,
    onBack: () -> Unit,
    onShare: (File) -> Unit
) {
    BackHandler { onBack() }

    val safeInitial = initialIndex.coerceIn(0, (entries.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { entries.size })
    val current = entries.getOrNull(pagerState.currentPage) ?: return

    var isPlaying by remember { mutableStateOf(false) }
    var durationMs by remember { mutableIntStateOf(0) }
    var positionMs by remember { mutableIntStateOf(0) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(current.file.absolutePath) {
        val mp = MediaPlayer()
        try {
            mp.setDataSource(current.file.absolutePath)
            mp.prepare()
            durationMs = mp.duration.coerceAtLeast(1)
            positionMs = 0
            mp.setOnCompletionListener { isPlaying = false; positionMs = 0 }
            mp.start()
            isPlaying = true
        } catch (_: Exception) {
            isPlaying = false
        }
        player = mp
        onDispose {
            try { mp.stop() } catch (_: Exception) {}
            mp.release()
            player = null
        }
    }

    LaunchedEffect(isPlaying, player) {
        while (isPlaying && player != null) {
            positionMs = try { player?.currentPosition ?: 0 } catch (_: Exception) { 0 }
            delay(250)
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
                Text(current.displayName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val countLabel = if (entries.size > 1) "${pagerState.currentPage + 1} / ${entries.size} · " else ""
                Text(
                    "$countLabel${FileRepository.formatSize(current.file.length())}",
                    style = MaterialTheme.typography.labelSmall.copy(color = CoreColors.TextSecondary, fontFamily = FontFamily.Monospace)
                )
            }
            IconButton(onClick = { onShare(current.file) }) {
                Icon(Icons.Rounded.Share, contentDescription = "Share", tint = CoreColors.TextSecondary, modifier = Modifier.size(20.dp))
            }
        }
        HorizontalDivider(color = CoreColors.Border, thickness = 1.dp)

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) { pageIdx ->
            val entry = entries[pageIdx]
            Column(
                modifier = Modifier.fillMaxSize().padding(28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(CoreColors.Surface)
                        .border(1.dp, CoreColors.Border, RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = CoreColors.Terracotta, modifier = Modifier.size(64.dp))
                }
                Spacer(Modifier.height(24.dp))
                Text(
                    entry.displayName,
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 18.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (entries.size > 1) "Swipe left or right for next track" else FileRepository.formatSize(entry.file.length()),
                    style = MaterialTheme.typography.labelSmall.copy(color = CoreColors.TextMuted)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CoreColors.Surface)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Slider(
                value = if (durationMs > 0) positionMs.toFloat() / durationMs.toFloat() else 0f,
                onValueChange = { frac ->
                    val target = (frac * durationMs).toInt()
                    positionMs = target
                    try { player?.seekTo(target) } catch (_: Exception) {}
                },
                colors = SliderDefaults.colors(
                    thumbColor = CoreColors.Terracotta,
                    activeTrackColor = CoreColors.Terracotta,
                    inactiveTrackColor = CoreColors.SurfaceHighlight
                )
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatMs(positionMs), style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
                Text(formatMs(durationMs), style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
            }
            Spacer(Modifier.height(8.dp))
            IconButton(
                onClick = {
                    val mp = player ?: return@IconButton
                    if (mp.isPlaying) {
                        mp.pause(); isPlaying = false
                    } else {
                        mp.start(); isPlaying = true
                    }
                },
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(CoreColors.Terracotta)
            ) {
                Icon(
                    if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = Color(0xFF141210),
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}

private fun formatMs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    return String.format(Locale.US, "%d:%02d", totalSec / 60, totalSec % 60)
}
