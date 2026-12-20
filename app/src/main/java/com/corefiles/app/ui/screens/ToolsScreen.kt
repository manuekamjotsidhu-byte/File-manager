package com.corefiles.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AppSettingsAlt
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.corefiles.app.data.CleanupReport
import com.corefiles.app.data.FileRepository
import com.corefiles.app.ui.theme.CoreColors

@Composable
fun ToolsHubScreen(
    cleanupReport: CleanupReport?,
    activeTool: String?,
    onSelectTool: (String?) -> Unit,
    onLaunchScanner: () -> Unit,
    onOpenDocuments: () -> Unit,
    onNewCodeFile: () -> Unit,
    onOpenDefaultAppsSettings: () -> Unit,
    onRunCleanupScan: () -> Unit,
    onCleanJunk: () -> Unit,
    onOpenArchiveBrowse: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                "Tools",
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 23.sp),
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        item { ToolCard("New file", "Text, JSON, or code", Icons.Rounded.Code, CoreColors.Steel, CoreColors.SteelSoft, false, onNewCodeFile) }
        item { ToolCard("Scan document", "Camera to PDF", Icons.Rounded.DocumentScanner, CoreColors.Terracotta, CoreColors.TerracottaSoft, false, onLaunchScanner) }
        item { ToolCard("Documents", "PDF and text files", Icons.Rounded.PictureAsPdf, CoreColors.Danger, CoreColors.DangerSoft, false, onOpenDocuments) }
        item {
            ToolCard(
                "Clean up",
                cleanupReport?.let { "${it.junkFiles.size} temporary · ${it.emptyFolders.size} empty folders" }
                    ?: "Temporary, empty, and large files",
                Icons.Rounded.CleaningServices, CoreColors.Sage, CoreColors.SageSoft, activeTool == "cleanup"
            ) { onSelectTool(if (activeTool == "cleanup") null else "cleanup"); onRunCleanupScan() }
        }
        item { ToolCard("Archives", "Browse and extract ZIP", Icons.Rounded.FolderZip, CoreColors.Ochre, CoreColors.OchreSoft, false, onOpenArchiveBrowse) }
        item { ToolCard("Default apps", "File associations", Icons.Rounded.AppSettingsAlt, CoreColors.TextSecondary, CoreColors.SurfaceHighlight, false, onOpenDefaultAppsSettings) }

        if (activeTool == "cleanup" && cleanupReport != null) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CoreColors.Surface).border(1.dp, CoreColors.Border, RoundedCornerShape(12.dp)).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Scan summary", style = MaterialTheme.typography.titleMedium)
                    Text("Temporary & empty files: ${cleanupReport.junkFiles.size} (${FileRepository.formatSize(cleanupReport.junkBytes)})", style = MaterialTheme.typography.labelMedium)
                    Text("Empty folders: ${cleanupReport.emptyFolders.size}", style = MaterialTheme.typography.labelMedium)
                    Text("Large files (>50 MB): ${cleanupReport.largeFiles.size} (${FileRepository.formatSize(cleanupReport.largeBytes)})", style = MaterialTheme.typography.labelMedium)
                    if (cleanupReport.junkFiles.isNotEmpty() || cleanupReport.emptyFolders.isNotEmpty()) {
                        Button(
                            onClick = onCleanJunk,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CoreColors.Sage, contentColor = Color(0xFF0E1410)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Remove temporary & empty", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolCard(title: String, subtitle: String, icon: ImageVector, tint: Color, bg: Color, active: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) CoreColors.SurfaceElevated else CoreColors.Surface)
            .border(1.dp, if (active) tint.copy(alpha = 0.55f) else CoreColors.Border, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(9.dp)).background(bg), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp))
            Spacer(Modifier.height(1.dp))
            Text(subtitle, style = MaterialTheme.typography.labelSmall.copy(color = CoreColors.TextMuted))
        }
    }
}
