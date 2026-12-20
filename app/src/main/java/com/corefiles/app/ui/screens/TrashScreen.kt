package com.corefiles.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.corefiles.app.data.FileItem
import com.corefiles.app.data.FileRepository
import com.corefiles.app.ui.components.resolveFileVisual
import com.corefiles.app.ui.theme.CoreColors

@Composable
fun TrashScreen(
    trashItems: List<FileItem>,
    onRestore: (FileItem) -> Unit,
    onDeletePermanently: (FileItem) -> Unit,
    onEmptyTrash: () -> Unit
) {
    var confirmEmpty by remember { mutableStateOf(false) }
    val totalBytes = remember(trashItems) { trashItems.sumOf { it.sizeBytes } }
    val countLabel = when (trashItems.size) {
        0 -> "Empty"
        1 -> "1 item · ${FileRepository.formatSize(totalBytes)}"
        else -> "${trashItems.size} items · ${FileRepository.formatSize(totalBytes)}"
    }

    Column(modifier = Modifier.fillMaxSize().background(CoreColors.Bg)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CoreColors.Surface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Trash", style = MaterialTheme.typography.headlineSmall.copy(fontSize = 21.sp))
                Text(countLabel, style = MaterialTheme.typography.labelSmall.copy(color = CoreColors.TextMuted))
            }
            if (trashItems.isNotEmpty()) {
                Button(
                    onClick = { confirmEmpty = true },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoreColors.DangerSoft,
                        contentColor = CoreColors.Danger
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Empty", fontSize = 12.5.sp)
                }
            }
        }
        HorizontalDivider(color = CoreColors.Border, thickness = 1.dp)

        if (trashItems.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = CoreColors.TextMuted,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Trash is empty",
                    style = MaterialTheme.typography.titleMedium.copy(color = CoreColors.TextSecondary)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Deleted files appear here for recovery",
                    style = MaterialTheme.typography.labelSmall.copy(color = CoreColors.TextMuted)
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(trashItems, key = { it.path }) { item ->
                    val visual = resolveFileVisual(item)
                    Column(modifier = Modifier.fillMaxWidth().animateItem()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(visual.bg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(visual.icon, contentDescription = null, tint = visual.fg, modifier = Modifier.size(19.dp))
                            }
                            Spacer(Modifier.size(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    item.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${FileRepository.formatSize(item.sizeBytes)} · ${FileRepository.formatDate(item.lastModified)}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = CoreColors.TextMuted,
                                        fontFamily = FontFamily.Monospace
                                    )
                                )
                            }
                            IconButton(onClick = { onRestore(item) }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.RestoreFromTrash, contentDescription = "Restore", tint = CoreColors.Sage, modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { onDeletePermanently(item) }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.DeleteForever, contentDescription = "Delete permanently", tint = CoreColors.Danger, modifier = Modifier.size(19.dp))
                            }
                        }
                        HorizontalDivider(
                            color = CoreColors.Border.copy(alpha = 0.6f),
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(start = 66.dp)
                        )
                    }
                }
            }
        }
    }

    if (confirmEmpty) {
        AlertDialog(
            onDismissRequest = { confirmEmpty = false },
            containerColor = CoreColors.SurfaceElevated,
            title = { Text("Empty Trash?", color = CoreColors.TextPrimary) },
            text = {
                Text(
                    "Permanently delete ${trashItems.size} item(s)? This cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = CoreColors.TextSecondary)
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmEmpty = false; onEmptyTrash() }) {
                    Text("Delete all", color = CoreColors.Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmEmpty = false }) {
                    Text("Cancel", color = CoreColors.TextSecondary)
                }
            }
        )
    }
}
