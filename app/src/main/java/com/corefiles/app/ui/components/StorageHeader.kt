package com.corefiles.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.corefiles.app.data.FileRepository
import com.corefiles.app.data.StorageStats
import com.corefiles.app.ui.theme.CoreColors

data class QuickLocation(val label: String, val subPath: String, val icon: ImageVector, val tint: Color)

@Composable
fun StorageDashboardCard(
    stats: StorageStats,
    onQuickJump: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val pct by animateFloatAsState(
        targetValue = stats.usedFraction,
        animationSpec = tween(durationMillis = 260),
        label = "storageBar"
    )

    val quickLocations = listOf(
        QuickLocation("Home", "", Icons.Rounded.Home, CoreColors.Terracotta),
        QuickLocation("Downloads", "Download", Icons.Rounded.Download, CoreColors.Sage),
        QuickLocation("Documents", "Documents", Icons.Rounded.Description, CoreColors.Steel),
        QuickLocation("Pictures", "Pictures", Icons.Rounded.Image, CoreColors.Plum),
        QuickLocation("Music", "Music", Icons.Rounded.MusicNote, CoreColors.Terracotta),
        QuickLocation("Archives", "Download", Icons.Rounded.FolderZip, CoreColors.Ochre)
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CoreColors.Surface)
            .border(1.dp, CoreColors.Border, RoundedCornerShape(14.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text(
                    "Storage",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = CoreColors.TextSecondary,
                        fontFamily = FontFamily.SansSerif
                    )
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "${FileRepository.formatSize(stats.freeBytes)} available",
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 19.sp)
                )
            }
            Text(
                "${(pct * 100).toInt()}% used",
                style = MaterialTheme.typography.labelMedium.copy(color = CoreColors.Terracotta)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(CoreColors.SurfaceHighlight)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(pct.coerceIn(0.02f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(CoreColors.Terracotta)
            )
        }

        Text(
            "${FileRepository.formatSize(stats.usedBytes)} of ${FileRepository.formatSize(stats.totalBytes)}",
            style = MaterialTheme.typography.labelSmall.copy(color = CoreColors.TextMuted)
        )

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            quickLocations.forEach { loc ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(CoreColors.SurfaceElevated)
                        .border(1.dp, CoreColors.Border, RoundedCornerShape(8.dp))
                        .clickable { onQuickJump(loc.subPath) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(loc.icon, contentDescription = null, tint = loc.tint, modifier = Modifier.size(13.dp))
                    Text(
                        loc.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = CoreColors.TextPrimary,
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp
                        )
                    )
                }
            }
        }
    }
}
