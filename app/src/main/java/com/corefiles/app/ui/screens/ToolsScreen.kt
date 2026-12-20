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
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Lock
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
    vaultUnlocked: Boolean,
    cleanupReport: CleanupReport?,
    trashItems: List<FileItem>,
    vaultItems: List<FileItem>,
    activeTool: String?,
    onSelectTool: (String?) -> Unit,
    onRunCleanupScan: () -> Unit,
    onCleanJunk: () -> Unit,
    onEmptyTrash: () -> Unit,
    onRestoreTrash: (FileItem) -> Unit,
    onUnlockVault: () -> Unit,
    onOpenArchiveBrowse: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Column {
                Text("AIO Tools", style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp))
                Text(
                    "VAULT · CLEANER · TRASH · ARCHIVES",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = CoreColors.Terracotta,
                        letterSpacing = 1.4.sp
                    )
                )
            }
        }

        item {
            ToolCard(
                title = "Secure Vault",
                subtitle = if (vaultUnlocked) "${vaultItems.size} private item(s) unlocked" else "PIN-locked private storage",
                icon = Icons.Rounded.Lock,
                tint = CoreColors.Steel,
                bg = CoreColors.SteelSoft,
                active = activeTool == "vault",
                onClick = {
                    if (!vaultUnlocked) onUnlockVault()
                    else onSelectTool(if (activeTool == "vault") null else "vault")
                }
            )
        }

        item {
            ToolCard(
                title = "Clean Up",
                subtitle = cleanupReport?.let {
                    "${it.junkFiles.size} junk (${FileRepository.formatSize(it.junkBytes)}) · ${it.emptyFolders.size} empty folders"
                } ?: "Scan for junk, temp files & large files >50 MB",
                icon = Icons.Rounded.CleaningServices,
                tint = CoreColors.Sage,
                bg = CoreColors.SageSoft,
                active = activeTool == "cleanup",
                onClick = {
                    onSelectTool("cleanup")
                    onRunCleanupScan()
                }
            )
        }

        item {
            ToolCard(
                title = "Trash Folder",
                subtitle = "$trashCount item(s) recoverable",
                icon = Icons.Rounded.DeleteOutline,
                tint = CoreColors.Danger,
                bg = CoreColors.DangerSoft,
                active = activeTool == "trash",
                onClick = { onSelectTool(if (activeTool == "trash") null else "trash") }
            )
        }

        item {
            ToolCard(
                title = "Archive Engine",
                subtitle = "Inspect & extract ZIP/JAR/APK/GZ, create ZIP",
                icon = Icons.Rounded.FolderZip,
                tint = CoreColors.Ochre,
                bg = CoreColors.OchreSoft,
                active = false,
                onClick = onOpenArchiveBrowse
            )
        }

        // Expanded Tool Panel
        if (activeTool == "cleanup" && cleanupReport != null) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(CoreColors.Surface)
                        .border(1.dp, CoreColors.Border, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Scan Results", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Junk / 0-byte: ${cleanupReport.junkFiles.size} (${FileRepository.formatSize(cleanupReport.junkBytes)})",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Text(
                        "Empty folders: ${cleanupReport.emptyFolders.size}",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Text(
                        "Large files (>50 MB): ${cleanupReport.largeFiles.size} (${FileRepository.formatSize(cleanupReport.largeBytes)})",
                        style = MaterialTheme.typography.labelMedium
                    )
                    if (cleanupReport.junkFiles.isNotEmpty() || cleanupReport.emptyFolders.isNotEmpty()) {
                        Button(
                            onClick = onCleanJunk,
                            colors = ButtonDefaults.buttonColors(containerColor = CoreColors.Sage, contentColor = Color(0xFF0E1410)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Clean Junk & Empty Folders", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        if (activeTool == "trash") {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Recoverable Items", style = MaterialTheme.typography.titleMedium)
                    if (trashItems.isNotEmpty()) {
                        Button(
                            onClick = onEmptyTrash,
                            colors = ButtonDefaults.buttonColors(containerColor = CoreColors.Danger, contentColor = Color(0xFF141010)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Empty", fontSize = 12.sp)
                        }
                    }
                }
            }
            items(trashItems, key = { it.path }) { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(CoreColors.Surface)
                        .border(1.dp, CoreColors.Border, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(FileRepository.formatSize(item.sizeBytes), style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(onClick = { onRestoreTrash(item) }) {
                        Icon(Icons.Rounded.RestoreFromTrash, contentDescription = "Restore", tint = CoreColors.Sage)
                    }
                }
            }
        }

        if (activeTool == "vault" && vaultUnlocked) {
            item {
                Text("Vault Files (${vaultItems.size})", style = MaterialTheme.typography.titleMedium)
            }
            if (vaultItems.isEmpty()) {
                item {
                    Text(
                        "Long-press files in the Files tab to lock them into your private vault.",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            } else {
                items(vaultItems, key = { it.path }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(CoreColors.Surface)
                            .border(1.dp, CoreColors.Border, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = CoreColors.Steel, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(FileRepository.formatSize(item.sizeBytes), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    bg: Color,
    active: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (active) CoreColors.SurfaceElevated else CoreColors.Surface)
            .border(1.dp, if (active) tint.copy(alpha = 0.6f) else CoreColors.Border, RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.labelSmall.copy(color = CoreColors.TextSecondary))
        }
    }
}
