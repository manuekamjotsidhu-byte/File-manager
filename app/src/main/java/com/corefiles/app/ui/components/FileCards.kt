package com.corefiles.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.corefiles.app.data.FileItem
import com.corefiles.app.data.FileRepository
import com.corefiles.app.ui.theme.CoreColors

data class FileVisual(val icon: ImageVector, val fg: Color, val bg: Color)

fun resolveFileVisual(item: FileItem): FileVisual {
    if (item.isDirectory) {
        return FileVisual(Icons.Rounded.Folder, CoreColors.Terracotta, CoreColors.TerracottaSoft)
    }
    return when (item.extension) {
        "zip", "rar", "7z", "tar", "gz", "xz", "bz2", "jar" ->
            FileVisual(Icons.Rounded.FolderZip, CoreColors.Ochre, CoreColors.OchreSoft)
        "apk", "xapk", "apks" ->
            FileVisual(Icons.Rounded.Android, CoreColors.Sage, CoreColors.SageSoft)
        "jpg", "jpeg", "png", "webp", "gif", "bmp", "svg", "heic" ->
            FileVisual(Icons.Rounded.Image, CoreColors.Plum, CoreColors.PlumSoft)
        "mp4", "mkv", "mov", "webm", "avi" ->
            FileVisual(Icons.Rounded.Movie, CoreColors.Plum, CoreColors.PlumSoft)
        "mp3", "flac", "wav", "ogg", "m4a", "aac" ->
            FileVisual(Icons.Rounded.MusicNote, CoreColors.Terracotta, CoreColors.TerracottaSoft)
        "pdf" ->
            FileVisual(Icons.Rounded.PictureAsPdf, CoreColors.Danger, CoreColors.DangerSoft)
        "kt", "java", "py", "js", "ts", "tsx", "jsx", "json", "xml", "yaml", "yml", "sh", "c", "cpp", "rs", "go", "html", "css", "sql", "toml" ->
            FileVisual(Icons.Rounded.Code, CoreColors.Steel, CoreColors.SteelSoft)
        "txt", "md", "log", "csv", "ini", "conf", "env" ->
            FileVisual(Icons.Rounded.Description, CoreColors.TextSecondary, CoreColors.SurfaceHighlight)
        else ->
            FileVisual(Icons.Rounded.InsertDriveFile, CoreColors.TextMuted, CoreColors.SurfaceHighlight)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileRowCard(
    item: FileItem,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visual = resolveFileVisual(item)
    val bgColor by animateColorAsState(if (selected) Color(0xFF1E1A17) else CoreColors.Bg, label = "rowBg")

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(bgColor)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (selected) CoreColors.Terracotta else visual.bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (selected) Icons.Rounded.Check else visual.icon,
                    contentDescription = null,
                    tint = if (selected) Color(0xFF141210) else visual.fg,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                val meta = if (item.isDirectory) {
                    "${if (item.childCount == 1) "1 item" else if (item.childCount == 1) "1 item" else "${item.childCount} items"} · ${FileRepository.formatDate(item.lastModified)}"
                } else {
                    "${FileRepository.formatSize(item.sizeBytes)} · ${FileRepository.formatDate(item.lastModified)}"
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall.copy(color = CoreColors.TextMuted, fontFamily = FontFamily.Monospace),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!item.isDirectory && item.extension.isNotBlank()) {
                Text(
                    text = item.extension.take(5).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(color = visual.fg, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium),
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(CoreColors.Surface)
                        .border(1.dp, CoreColors.Border, RoundedCornerShape(5.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
        HorizontalDivider(color = CoreColors.Border.copy(alpha = 0.6f), thickness = 0.5.dp, modifier = Modifier.padding(start = 66.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileGridCard(
    item: FileItem,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visual = resolveFileVisual(item)
    val bgColor by animateColorAsState(if (selected) Color(0xFF1E1A17) else CoreColors.Surface, label = "gridBg")
    val borderColor by animateColorAsState(if (selected) CoreColors.Terracotta else CoreColors.Border, label = "gridBorder")

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(9.dp)).background(if (selected) CoreColors.Terracotta else visual.bg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (selected) Icons.Rounded.Check else visual.icon,
                contentDescription = null,
                tint = if (selected) Color(0xFF141210) else visual.fg,
                modifier = Modifier.size(19.dp)
            )
        }
        Text(item.name, style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp), maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(
            if (item.isDirectory) if (item.childCount == 1) "1 item" else "${item.childCount} items" else FileRepository.formatSize(item.sizeBytes),
            style = MaterialTheme.typography.labelSmall.copy(color = CoreColors.TextMuted)
        )
    }
}
