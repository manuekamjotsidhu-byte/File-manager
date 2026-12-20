package `fun`.coreinfra.files.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `fun`.coreinfra.files.data.ArchiveEntryInfo
import `fun`.coreinfra.files.data.FileRepository
import `fun`.coreinfra.files.ui.theme.CoreColors
import java.io.File

@Composable
fun TextInputDialog(
    title: String,
    label: String,
    initialValue: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CoreColors.SurfaceElevated,
        title = { Text(title, color = CoreColors.TextPrimary) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(label) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { if (value.isNotBlank()) onConfirm(value.trim()) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoreColors.Terracotta,
                    contentColor = Color(0xFF141210)
                )
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = CoreColors.TextSecondary) }
        }
    )
}

@Composable
fun ArchiveInspectorDialog(
    archiveName: String,
    entries: List<ArchiveEntryInfo>,
    onDismiss: () -> Unit,
    onExtract: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CoreColors.SurfaceElevated,
        title = {
            Column {
                Text("Archive Inspector", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Text(
                    archiveName,
                    style = MaterialTheme.typography.labelMedium.copy(color = CoreColors.Ochre),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CoreColors.Bg)
                    .border(1.dp, CoreColors.Border, RoundedCornerShape(12.dp))
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (entries.isEmpty()) {
                    item {
                        Text(
                            "No entries previewed. Tap Extract to unpack.",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                } else {
                    items(entries) { entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (entry.isDirectory) Icons.Rounded.Folder else Icons.Rounded.InsertDriveFile,
                                contentDescription = null,
                                tint = if (entry.isDirectory) CoreColors.Terracotta else CoreColors.TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = entry.name,
                                style = MaterialTheme.typography.labelMedium.copy(color = CoreColors.TextPrimary),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!entry.isDirectory) {
                                Text(
                                    text = FileRepository.formatSize(entry.size),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onExtract,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoreColors.Terracotta,
                    contentColor = Color(0xFF141210)
                )
            ) {
                Icon(Icons.Rounded.Unarchive, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text("Extract Here")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = CoreColors.TextSecondary) }
        }
    )
}

@Composable
fun TextPreviewDialog(
    fileName: String,
    content: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CoreColors.SurfaceElevated,
        title = {
            Text(fileName, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
        },
        text = {
            Text(
                text = content,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = CoreColors.TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CoreColors.Bg)
                    .border(1.dp, CoreColors.Border, RoundedCornerShape(12.dp))
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState())
                    .padding(10.dp)
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done", color = CoreColors.Terracotta) }
        }
    )
}

@Composable
fun ImagePreviewDialog(
    file: File,
    onDismiss: () -> Unit
) {
    val bmp = remember(file.absolutePath) {
        try {
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CoreColors.SurfaceElevated,
        title = {
            Text(file.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
        },
        text = {
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = file.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                Text("Unable to decode image preview.", style = MaterialTheme.typography.labelMedium)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = CoreColors.Terracotta) }
        }
    )
}
