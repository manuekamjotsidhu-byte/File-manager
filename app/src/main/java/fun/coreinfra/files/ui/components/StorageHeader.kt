package `fun`.coreinfra.files.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `fun`.coreinfra.files.data.FileRepository
import `fun`.coreinfra.files.data.StorageStats
import `fun`.coreinfra.files.ui.theme.CoreColors

data class QuickLocation(val label: String, val subPath: String, val icon: ImageVector, val tint: Color)

@Composable
fun StorageDashboardCard(
    stats: StorageStats,
    onQuickJump: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedFraction by animateFloatAsState(
        targetValue = stats.usedFraction,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "storageRing"
    )
    val percent = (animatedFraction * 100).toInt()

    val quickLocations = listOf(
        QuickLocation("Home", "", Icons.Rounded.Home, CoreColors.Terracotta),
        QuickLocation("Downloads", "Download", Icons.Rounded.Download, CoreColors.Sage),
        QuickLocation("Docs", "Documents", Icons.Rounded.Description, CoreColors.Steel),
        QuickLocation("Pictures", "Pictures", Icons.Rounded.Image, CoreColors.Plum),
        QuickLocation("DCIM", "DCIM", Icons.Rounded.Image, CoreColors.Ochre),
        QuickLocation("Music", "Music", Icons.Rounded.MusicNote, CoreColors.Terracotta),
        QuickLocation("Archives", "Download", Icons.Rounded.FolderZip, CoreColors.Ochre)
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF151820), Color(0xFF101217))
                )
            )
            .border(1.dp, CoreColors.Border, RoundedCornerShape(22.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(64.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(64.dp)) {
                    val stroke = 7.dp.toPx()
                    val pad = stroke / 2f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(
                        color = Color(0x1FFFFFFF),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(CoreColors.Terracotta, CoreColors.Ochre, CoreColors.Terracotta)
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * animatedFraction,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = CoreColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                )
            }

            Spacer(Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "INTERNAL STORAGE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = CoreColors.Terracotta,
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${FileRepository.formatSize(stats.freeBytes)} free",
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${FileRepository.formatSize(stats.usedBytes)} / ${FileRepository.formatSize(stats.totalBytes)} used",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace)
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickLocations.forEach { loc ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(CoreColors.SurfaceHighlight)
                        .border(1.dp, CoreColors.Border, RoundedCornerShape(12.dp))
                        .clickable { onQuickJump(loc.subPath) }
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = loc.icon,
                        contentDescription = null,
                        tint = loc.tint,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = loc.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = CoreColors.TextPrimary,
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 12.sp
                        )
                    )
                }
            }
        }
    }
}
