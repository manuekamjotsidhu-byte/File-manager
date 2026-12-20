package com.corefiles.app.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.corefiles.app.data.CategorySummary
import com.corefiles.app.data.FileCategory
import com.corefiles.app.data.FileItem
import com.corefiles.app.data.FileRepository
import com.corefiles.app.data.HomeSnapshot
import com.corefiles.app.ui.components.StorageDashboardCard
import com.corefiles.app.ui.components.resolveFileVisual
import com.corefiles.app.ui.theme.CoreColors

@Composable
fun HomeDashboardScreen(
    snapshot: HomeSnapshot,
    onOpenSearch: () -> Unit,
    onOpenBrowse: (String) -> Unit,
    onOpenCategory: (FileCategory) -> Unit,
    onOpenRecentFile: (FileItem) -> Unit,
    onOpenTool: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Brand Header + Search Pill
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            "CoreFiles",
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp)
                        )
                        Text(
                            "ALL-IN-ONE · 2026",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = CoreColors.Terracotta,
                                letterSpacing = 1.4.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(CoreColors.SurfaceElevated)
                            .border(1.dp, CoreColors.Border, RoundedCornerShape(12.dp))
                            .clickable { onOpenBrowse("") }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            "Browse →",
                            style = MaterialTheme.typography.labelMedium.copy(color = CoreColors.TextPrimary)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(CoreColors.Surface)
                        .border(1.dp, CoreColors.Border, RoundedCornerShape(16.dp))
                        .clickable { onOpenSearch() }
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = CoreColors.TextMuted, modifier = Modifier.size(19.dp))
                    Text("Search files, archives, APKs…", style = MaterialTheme.typography.bodyMedium.copy(color = CoreColors.TextMuted))
                }
            }
        }

        // Recent Files Carousel
        if (snapshot.recentFiles.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Recent Files",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        snapshot.recentFiles.forEach { item ->
                            RecentFileCard(item = item, onClick = { onOpenRecentFile(item) })
                        }
                    }
                }
            }
        }

        // Storage Card
        item {
            StorageDashboardCard(
                stats = snapshot.stats,
                onQuickJump = { sub -> onOpenBrowse(sub) }
            )
        }

        // AIO Shortcuts Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Shortcuts", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ShortcutTile("Gallery", Icons.Rounded.Image, CoreColors.Plum) { onOpenCategory(FileCategory.IMAGES) }
                    ShortcutTile("Music", Icons.Rounded.MusicNote, CoreColors.Terracotta) { onOpenCategory(FileCategory.AUDIO) }
                    ShortcutTile("Vault", Icons.Rounded.Lock, CoreColors.Steel) { onOpenTool("vault") }
                    ShortcutTile("Clean Up", Icons.Rounded.CleaningServices, CoreColors.Sage) { onOpenTool("cleanup") }
                    ShortcutTile("Trash", Icons.Rounded.DeleteOutline, CoreColors.Danger) { onOpenTool("trash") }
                    ShortcutTile("Archives", Icons.Rounded.FolderZip, CoreColors.Ochre) { onOpenCategory(FileCategory.ARCHIVES) }
                    ShortcutTile("Files", Icons.Rounded.FolderOpen, CoreColors.Terracotta) { onOpenBrowse("") }
                }
            }
        }

        // Categories 2-Column Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Categories", style = MaterialTheme.typography.titleMedium)
                val rows = snapshot.categories.chunked(2)
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { summary ->
                            CategoryCard(
                                summary = summary,
                                onClick = { onOpenCategory(summary.category) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentFileCard(item: FileItem, onClick: () -> Unit) {
    val visual = resolveFileVisual(item)
    val isImg = item.extension in setOf("jpg", "jpeg", "png", "webp")
    val thumb = remember(item.path) {
        if (isImg) {
            try {
                val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
                BitmapFactory.decodeFile(item.path, opts)?.asImageBitmap()
            } catch (_: Exception) { null }
        } else null
    }

    Box(
        modifier = Modifier
            .width(126.dp)
            .height(142.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(CoreColors.Surface)
            .border(1.dp, CoreColors.Border, RoundedCornerShape(18.dp))
            .clickable { onClick() }
    ) {
        if (thumb != null) {
            Image(
                bitmap = thumb,
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xCC090A0D))
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(visual.bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(visual.icon, contentDescription = null, tint = visual.fg, modifier = Modifier.size(21.dp))
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            Text(
                item.name,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 12.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                item.extension.uppercase().ifBlank { "FILE" } + " · " + FileRepository.formatSize(item.sizeBytes),
                style = MaterialTheme.typography.labelSmall.copy(color = CoreColors.TextSecondary, fontSize = 9.5.sp),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ShortcutTile(label: String, icon: ImageVector, tint: Color, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(64.dp)
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(CoreColors.SurfaceElevated)
                .border(1.dp, CoreColors.Border, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall.copy(color = CoreColors.TextPrimary, fontSize = 10.5.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CategoryCard(summary: CategorySummary, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val (icon, fg, bg) = when (summary.category) {
        FileCategory.IMAGES -> Triple(Icons.Rounded.Image, CoreColors.Plum, CoreColors.PlumSoft)
        FileCategory.VIDEOS -> Triple(Icons.Rounded.Movie, CoreColors.Danger, CoreColors.DangerSoft)
        FileCategory.AUDIO -> Triple(Icons.Rounded.MusicNote, CoreColors.Terracotta, CoreColors.TerracottaSoft)
        FileCategory.DOCUMENTS -> Triple(Icons.Rounded.Description, CoreColors.Steel, CoreColors.SteelSoft)
        FileCategory.ARCHIVES -> Triple(Icons.Rounded.FolderZip, CoreColors.Ochre, CoreColors.OchreSoft)
        FileCategory.APKS -> Triple(Icons.Rounded.Android, CoreColors.Sage, CoreColors.SageSoft)
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(CoreColors.Surface)
            .border(1.dp, CoreColors.Border, RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(21.dp))
        }
        Column {
            Text(summary.category.label, style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp))
            Text(
                "${summary.count} · ${FileRepository.formatSize(summary.totalBytes)}",
                style = MaterialTheme.typography.labelSmall.copy(color = CoreColors.TextSecondary)
            )
        }
    }
}
