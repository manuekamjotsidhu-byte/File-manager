package com.corefiles.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.corefiles.app.data.DocumentEngine
import com.corefiles.app.ui.theme.CoreColors
import java.io.File

@Composable
fun PdfViewerDialog(
    file: File,
    onDismiss: () -> Unit
) {
    var pageCount by remember(file.absolutePath) { mutableIntStateOf(0) }
    var currentPage by remember(file.absolutePath) { mutableIntStateOf(0) }
    var pageBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(file.absolutePath) {
        DocumentEngine.getPdfPageCount(file)
            .onSuccess { pageCount = it }
            .onFailure { errorMsg = it.message ?: "Unable to open PDF" }
    }

    LaunchedEffect(file.absolutePath, currentPage, pageCount) {
        if (pageCount > 0) {
            pageBitmap = null
            DocumentEngine.renderPdfPage(file, currentPage)
                .onSuccess { pageBitmap = it }
                .onFailure { errorMsg = it.message ?: "Page render error" }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CoreColors.SurfaceElevated,
        title = {
            Column {
                Text(file.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                if (pageCount > 0) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Page ${currentPage + 1} / $pageCount",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = CoreColors.Terracotta,
                            fontFamily = FontFamily.Monospace
                        )
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 200.dp, max = 380.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CoreColors.Bg)
                        .border(1.dp, CoreColors.Border, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        errorMsg != null -> Text(errorMsg!!, style = MaterialTheme.typography.labelMedium, color = CoreColors.Danger, modifier = Modifier.padding(12.dp))
                        pageBitmap != null -> Image(
                            bitmap = pageBitmap!!,
                            contentDescription = "PDF Page ${currentPage + 1}",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                        )
                        else -> CircularProgressIndicator(color = CoreColors.Terracotta)
                    }
                }

                if (pageCount > 1) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { if (currentPage > 0) currentPage-- }, enabled = currentPage > 0) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous", tint = CoreColors.TextPrimary)
                        }
                        Text("${currentPage + 1} / $pageCount", style = MaterialTheme.typography.labelMedium)
                        IconButton(onClick = { if (currentPage < pageCount - 1) currentPage++ }, enabled = currentPage < pageCount - 1) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next", tint = CoreColors.TextPrimary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = CoreColors.Terracotta) }
        }
    )
}
