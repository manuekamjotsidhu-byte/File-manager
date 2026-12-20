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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AppSettingsAlt
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.corefiles.app.data.CleanupReport
import com.corefiles.app.data.FileItem
import com.corefiles.app.data.FileRepository
import com.corefiles.app.ui.theme.CoreColors

@Composable
fun ToolsHubScreen(
    trashCount: Int,
    cleanupReport: CleanupReport?,
    trashItems: List<FileItem>,
    activeTool: String?,
    onSelectTool: (String?) -> Unit,
    onLaunchScanner: () -> Unit,
    onOpenDocuments: () -> Unit,
    onNewCodeFile: () -> Unit,
    onOpenDefaultAppsSettings: () -> Unit,
    onRunCleanupScan: () -> Unit,
    onCleanJunk: () -> Unit,
    onEmptyTrash: () -> Unit,
    onRestoreTrash: (FileItem) -> Unit,
    onOpenArchiveBrowse: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Column(modifier = Modifier.padding(bottom = 4.dp)) {
                Text("Tools", style = MaterialTheme.typography.headlineSmall.copy(fontSize = 23.sp))
                Text("EDITOR · SCANNER · PDF · CLEANER · TRASH", style = MaterialTheme.typography.labelSmall.copy(color = CoreColors.TextMuted, letterSpacing = 1.sp))
            }
        }
        item { ToolCard("New Code / Text File", "Create & edit with syntax highlighting, wrap, find & line numbers", Icons.Rounded.Code, CoreColors.Steel, CoreColors.SteelSoft, false, onNewCodeFile) }
        item { ToolCard("Document Scanner", "Capture page → contrast enhance → save PDF", Icons.Rounded.DocumentScanner, CoreColors.Terracotta, CoreColors.TerracottaSoft, false, onLaunchScanner) }
        item { ToolCard("Documents & PDFs", "Full-screen zoomable PDF viewer & editable text files", Icons.Rounded.PictureAsPdf, CoreColors.Danger, CoreColors.DangerSoft, false, onOpenDocuments) }
        item {
            ToolCard(
                "Clean Up",
                cleanupReport?.let { "${it.junkFiles.size} junk (${FileRepository.formatSize(it.junkBytes)}) · ${it.emptyFolders.size} empty folders" }
                    ?: "Find junk, 0-byte, temp & large files (>50 MB)",
                Icons.Rounded.CleaningServices, CoreColors.Sage, CoreColors.SageSoft, activeTool == "cleanup"
            ) { onSelectTool("cleanup"); onRunCleanupScan() }
        }
        item { ToolCard("Trash Folder", "$trashCount recoverable item(s)", Icons.Rounded.DeleteOutline, CoreColors.Danger, CoreColors.DangerSoft, activeTool == "trash") { onSelectTool(if (activeTool == "trash") null else "trash") } }
        item { ToolCard("Archive Engine", "Inspect & extract ZIP/JAR/APK/GZ, fast BEST_SPEED ZIP", Icons.Rounded.FolderZip, CoreColors.Ochre, CoreColors.OchreSoft, false, onOpenArchiveBrowse) }
        item { ToolCard("System Default Settings", "Registered for text, code, JSON, PDF, images & ZIPs", Icons.Rounded.AppSettingsAlt, CoreColors.TextSecondary, CoreColors.SurfaceHighlight, false, onOpenDefaultAppsSettings) }

        if (activeTool == "cleanup" && cleanupReport != null) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(CoreColors.Surface).border(1.dp, CoreColors.Border, RoundedCornerShape(10.dp)).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Scan Results", style = MaterialTheme.typography.titleMedium)
                    Text("Junk / 0-byte: ${cleanupReport.junkFiles.size} (${FileRepository.formatSize(cleanupReport.junkBytes)})", style = MaterialTheme.typography.labelMedium)
                    Text("Empty folders: ${cleanupReport.emptyFolders.size}", style = MaterialTheme.typography.labelMedium)
                    Text("Large files (>50 MB): ${cleanupReport.largeFiles.size} (${FileRepository.formatSize(cleanupReport.largeBytes)})", style = MaterialTheme.typography.labelMedium)
                    if (cleanupReport.junkFiles.isNotEmpty() || cleanupReport.emptyFolders.isNotEmpty()) {
                        Button(onClick = onCleanJunk, shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.buttonColors(containerColor = CoreColors.Sage, contentColor = Color(0xFF0E1410)), modifier = Modifier.fillMaxWidth()) {
                            Text("Clean Junk & Empty Folders", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        if (activeTool == "trash") {
            item {
                Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Recoverable Items", style = MaterialTheme.typography.titleMedium)
                    if (trashItems.isNotEmpty()) {
                        Button(onClick = onEmptyTrash, shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.buttonColors(containerColor = CoreColors.Danger, contentColor = Color(0xFF141010)), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Empty", fontSize = 12.sp)
                        }
                    }
                }
            }
            items(trashItems, key = { it.path }) { item ->
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(CoreColors.Surface).border(1.dp, CoreColors.Border, RoundedCornerShape(10.dp)).padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(FileRepository.formatSize(item.sizeBytes), style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(onClick = { onRestoreTrash(item) }) { Icon(Icons.Rounded.RestoreFromTrash, contentDescription = "Restore", tint = CoreColors.Sage) }
                }
            }
        }
    }
}

@Composable
private fun ToolCard(title: String, subtitle: String, icon: ImageVector, tint: Color, bg: Color, active: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (active) CoreColors.SurfaceElevated else CoreColors.Surface)
            .border(1.dp, if (active) tint.copy(alpha = 0.6f) else CoreColors.Border, RoundedCornerShape(10.dp)).clickable { onClick() }.padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(9.dp)).background(bg), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp))
            Spacer(Modifier.height(1.dp))
            Text(subtitle, style = MaterialTheme.typography.labelSmall.copy(color = CoreColors.TextMuted))
        }
    }
}
