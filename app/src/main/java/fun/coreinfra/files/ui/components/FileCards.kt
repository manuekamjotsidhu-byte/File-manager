package `fun`.coreinfra.files.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `fun`.coreinfra.files.data.FileItem
import `fun`.coreinfra.files.data.FileRepository
import `fun`.coreinfra.files.ui.theme.CoreColors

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
        "kt", "java", "py", "js", "ts", "tsx", "jsx", "json", "xml", "yaml", "yml", "sh", "c", "cpp", "rs", "go", "html", "css", "sql" ->
            FileVisual(Icons.Rounded.Code, CoreColors.Steel, CoreColors.SteelSoft)
        "txt", "md", "log", "csv", "ini", "conf", "env", "toml" ->
            FileVisual(Icons.Rounded.Description, CoreColors.Steel, CoreColors.SteelSoft)
        else ->
            FileVisual(Icons.Rounded.InsertDriveFile, CoreColors.TextSecondary, CoreColors.SurfaceHighlight)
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
    val bgColor by animateColorAsState(
        if (selected) Color(0xFF1F1A18) else CoreColors.Surface,
        label = "rowBg"
    )
    val borderColor by animateColorAsState(
        if (selected) CoreColors.Terracotta else CoreColors.Border,
        label = "rowBorder"
    )
    val scale by animateFloatAsState(
        if (selected) 0.985f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "rowScale"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(if (selected) CoreColors.Terracotta else visual.bg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (selected) Icons.Rounded.CheckCircle else visual.icon,
                contentDescription = null,
                tint = if (selected) Color(0xFF141210) else visual.fg,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            val meta = if (item.isDirectory) {
                "${item.childCount} items  ·  ${FileRepository.formatDate(item.lastModified)}"
            } else {
                "${FileRepository.formatSize(item.sizeBytes)}  ·  ${FileRepository.formatDate(item.lastModified)}"
            }
            Text(
                text = meta,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (!item.isDirectory && item.extension.isNotBlank()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(CoreColors.SurfaceHighlight)
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = item.extension.take(5).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = visual.fg,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }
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
    val bgColor by animateColorAsState(
        if (selected) Color(0xFF1F1A18) else CoreColors.Surface,
        label = "gridBg"
    )
    val borderColor by animateColorAsState(
        if (selected) CoreColors.Terracotta else CoreColors.Border,
        label = "gridBorder"
    )
    val scale by animateFloatAsState(
        if (selected) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "gridScale"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(18.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (selected) CoreColors.Terracotta else visual.bg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (selected) Icons.Rounded.CheckCircle else visual.icon,
                contentDescription = null,
                tint = if (selected) Color(0xFF141210) else visual.fg,
                modifier = Modifier.size(24.dp)
            )
        }
        Text(
            text = item.name,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = if (item.isDirectory) "${item.childCount} items" else FileRepository.formatSize(item.sizeBytes),
            style = MaterialTheme.typography.labelSmall
        )
    }
}
