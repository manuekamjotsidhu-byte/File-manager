package com.corefiles.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditOff
import androidx.compose.material.icons.rounded.KeyboardTab
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.WrapText
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.corefiles.app.data.FileRepository
import com.corefiles.app.ui.theme.CoreColors

private val CODE_KEYWORDS = Regex(
    "\\b(fun|val|var|class|object|interface|enum|return|if|else|when|for|while|do|break|continue|try|catch|finally|throw|import|package|private|public|protected|internal|override|suspend|async|await|def|lambda|from|as|with|yield|const|let|function|export|default|struct|impl|fn|mut|pub|use|match|mod|type|func|defer|go|select|case|switch|new|this|super|static|final|void|int|long|float|double|bool|boolean|string|String|SELECT|FROM|WHERE|INSERT|UPDATE|DELETE|JOIN|CREATE|TABLE|DROP|AND|OR|NOT|IN|ORDER|BY|LIMIT)\\b"
)
private val CODE_LITERALS = Regex("\\b(true|false|null|nil|None|True|False|undefined|\\d+(\\.\\d+)?)\\b")
private val CODE_STRINGS = Regex("\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])*'|`[^`]*`")
private val CODE_COMMENTS = Regex("//[^\\n]*|#[^\\n]*|--[^\\n]*|/\\*[\\s\\S]*?\\*/")
private val JSON_KEYS = Regex("\"([^\"\\\\]+)\"\\s*:")
private val XML_TAGS = Regex("</?[A-Za-z][A-Za-z0-9:._-]*|/?>")

private class SyntaxVisualTransformation(
    private val extension: String,
    private val searchQuery: String
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.length > 120_000) {
            return TransformedText(text, OffsetMapping.Identity)
        }
        val builder = AnnotatedString.Builder(raw)

        // Numbers & booleans
        for (m in CODE_LITERALS.findAll(raw)) {
            builder.addStyle(SpanStyle(color = CoreColors.Ochre), m.range.first, m.range.last + 1)
        }
        // Keywords
        if (extension !in setOf("txt", "log", "csv", "md")) {
            for (m in CODE_KEYWORDS.findAll(raw)) {
                builder.addStyle(SpanStyle(color = CoreColors.Terracotta, fontWeight = FontWeight.Medium), m.range.first, m.range.last + 1)
            }
        }
        // Strings
        for (m in CODE_STRINGS.findAll(raw)) {
            builder.addStyle(SpanStyle(color = CoreColors.Sage), m.range.first, m.range.last + 1)
        }
        // JSON keys / XML tags
        if (extension == "json") {
            for (m in JSON_KEYS.findAll(raw)) {
                val end = m.range.last // exclude colon
                builder.addStyle(SpanStyle(color = CoreColors.Steel), m.range.first, end)
            }
        } else if (extension == "xml" || extension == "html") {
            for (m in XML_TAGS.findAll(raw)) {
                builder.addStyle(SpanStyle(color = CoreColors.Steel), m.range.first, m.range.last + 1)
            }
        }
        // Comments (last so they override keywords/strings inside comments)
        if (extension != "txt" && extension != "csv" && extension != "json") {
            for (m in CODE_COMMENTS.findAll(raw)) {
                builder.addStyle(SpanStyle(color = CoreColors.TextMuted, fontStyle = FontStyle.Italic), m.range.first, m.range.last + 1)
            }
        }
        // Search query highlight
        if (searchQuery.isNotBlank()) {
            val q = searchQuery.lowercase()
            val hay = raw.lowercase()
            var idx = hay.indexOf(q)
            var count = 0
            while (idx >= 0 && count < 200) {
                builder.addStyle(
                    SpanStyle(background = Color(0xFF5A3D22), color = CoreColors.TextPrimary),
                    idx,
                    idx + q.length
                )
                idx = hay.indexOf(q, idx + q.length)
                count++
            }
        }

        return TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
    }
}

@Composable
fun CodeEditorScreen(
    fileName: String,
    extension: String,
    initialContent: String,
    totalBytes: Long,
    truncated: Boolean,
    canWrite: Boolean,
    onBack: () -> Unit,
    onSave: (String) -> Unit,
    onShare: () -> Unit
) {
    var tfv by remember(fileName, initialContent) { mutableStateOf(TextFieldValue(initialContent)) }
    var savedContent by remember(fileName, initialContent) { mutableStateOf(initialContent) }
    var readOnly by remember(truncated, canWrite) { mutableStateOf(truncated || !canWrite) }
    var wordWrap by remember { mutableStateOf(true) }
    var fontSizeSp by remember { mutableIntStateOf(13) }
    var showFind by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val isDirty = tfv.text != savedContent
    val lineCount = remember(tfv.text) {
        var c = 1
        for (ch in tfv.text) if (ch == '\n') c++
        c
    }
    val lineNumbers = remember(lineCount) { (1..lineCount).joinToString("\n") }
    val matchCount = remember(tfv.text, findQuery) {
        if (findQuery.isBlank()) 0
        else {
            val q = findQuery.lowercase()
            val hay = tfv.text.lowercase()
            var i = hay.indexOf(q)
            var n = 0
            while (i >= 0 && n < 999) { n++; i = hay.indexOf(q, i + q.length) }
            n
        }
    }

    val vScroll = rememberScrollState()
    val hScroll = rememberScrollState()
    val visualTransformation = remember(extension, findQuery) {
        SyntaxVisualTransformation(extension, findQuery)
    }

    fun requestClose() {
        if (isDirty) showDiscardDialog = true else onBack()
    }

    BackHandler { requestClose() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CoreColors.Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Editor Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CoreColors.Surface)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { requestClose() }) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = CoreColors.TextPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        fileName,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isDirty) {
                        Text("•", color = CoreColors.Terracotta, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
                Text(
                    "${extension.uppercase().ifBlank { "TEXT" }} · $lineCount lines · ${FileRepository.formatSize(totalBytes)}" +
                        when {
                            truncated -> " · read-only (>512 KB)"
                            !canWrite -> " · read-only"
                            readOnly -> " · view"
                            else -> " · edit"
                        },
                    style = MaterialTheme.typography.labelSmall.copy(color = CoreColors.TextSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = { showFind = !showFind; if (!showFind) findQuery = "" }) {
                Icon(
                    if (showFind) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = "Find",
                    tint = if (showFind) CoreColors.Terracotta else CoreColors.TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onShare) {
                Icon(Icons.Rounded.Share, contentDescription = "Share", tint = CoreColors.TextSecondary, modifier = Modifier.size(20.dp))
            }
            if (!truncated && canWrite) {
                Row(
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isDirty) CoreColors.Terracotta else CoreColors.SurfaceHighlight)
                        .clickable {
                            onSave(tfv.text)
                            savedContent = tfv.text
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Rounded.Save,
                        contentDescription = "Save",
                        tint = if (isDirty) Color(0xFF141210) else CoreColors.TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        "Save",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (isDirty) Color(0xFF141210) else CoreColors.TextSecondary,
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp
                        )
                    )
                }
            }
        }
        HorizontalDivider(color = CoreColors.Border, thickness = 1.dp)

        // Find Bar
        AnimatedVisibility(visible = showFind) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CoreColors.Surface)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = findQuery,
                        onValueChange = { findQuery = it },
                        placeholder = { Text("Find in file…", color = CoreColors.TextMuted, fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CoreColors.Terracotta,
                            unfocusedBorderColor = CoreColors.Border,
                            focusedContainerColor = CoreColors.Bg,
                            unfocusedContainerColor = CoreColors.Bg
                        ),
                        textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = CoreColors.TextPrimary),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "$matchCount",
                        style = MaterialTheme.typography.labelMedium.copy(color = if (matchCount > 0) CoreColors.Terracotta else CoreColors.TextMuted)
                    )
                }
                HorizontalDivider(color = CoreColors.Border, thickness = 1.dp)
            }
        }

        // Code Canvas (Gutter + Editable Monospace Surface)
        val lineHeightSp = (fontSizeSp + 6).sp
        val codeTextStyle = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontSize = fontSizeSp.sp,
            lineHeight = lineHeightSp,
            color = CoreColors.TextPrimary
        )
        val gutterWidth = (lineCount.toString().length * 9 + 18).coerceAtLeast(36).dp

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(CoreColors.Bg)
                .verticalScroll(vScroll)
        ) {
            Text(
                text = lineNumbers,
                style = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = fontSizeSp.sp,
                    lineHeight = lineHeightSp,
                    color = CoreColors.TextMuted,
                    textAlign = TextAlign.End
                ),
                modifier = Modifier
                    .width(gutterWidth)
                    .fillMaxHeight()
                    .background(Color(0xFF141412))
                    .padding(horizontal = 6.dp, vertical = 12.dp)
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(CoreColors.Border)
            )
            val editorMod = Modifier
                .weight(1f)
                .then(if (wordWrap) Modifier else Modifier.horizontalScroll(hScroll))
                .padding(horizontal = 12.dp, vertical = 12.dp)

            BasicTextField(
                value = tfv,
                onValueChange = { if (!readOnly) tfv = it },
                readOnly = readOnly,
                textStyle = codeTextStyle,
                cursorBrush = SolidColor(CoreColors.Terracotta),
                visualTransformation = visualTransformation,
                modifier = editorMod
            )
        }

        // Bottom Editor Utility Bar
        HorizontalDivider(color = CoreColors.Border, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CoreColors.Surface)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!truncated && canWrite) {
                    EditorChip(
                        icon = if (readOnly) Icons.Rounded.EditOff else Icons.Rounded.Edit,
                        label = if (readOnly) "View" else "Edit",
                        active = !readOnly
                    ) { readOnly = !readOnly }
                }
                if (!readOnly) {
                    EditorChip(
                        icon = Icons.Rounded.KeyboardTab,
                        label = "Tab",
                        active = false
                    ) {
                        val sel = tfv.selection
                        val start = sel.min.coerceIn(0, tfv.text.length)
                        val end = sel.max.coerceIn(0, tfv.text.length)
                        val inserted = tfv.text.replaceRange(start, end, "  ")
                        tfv = TextFieldValue(inserted, TextRange(start + 2))
                    }
                }
                EditorChip(
                    icon = Icons.Rounded.WrapText,
                    label = if (wordWrap) "Wrap" else "Scroll",
                    active = wordWrap
                ) { wordWrap = !wordWrap }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = { fontSizeSp = (fontSizeSp - 1).coerceAtLeast(10) }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.TextDecrease, contentDescription = "Smaller", tint = CoreColors.TextSecondary, modifier = Modifier.size(18.dp))
                }
                Text("${fontSizeSp}sp", style = MaterialTheme.typography.labelSmall)
                IconButton(onClick = { fontSizeSp = (fontSizeSp + 1).coerceAtMost(22) }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.TextIncrease, contentDescription = "Larger", tint = CoreColors.TextSecondary, modifier = Modifier.size(18.dp))
                }
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            containerColor = CoreColors.SurfaceElevated,
            title = { Text("Unsaved Changes", color = CoreColors.TextPrimary) },
            text = { Text("Discard edits to $fileName?", style = MaterialTheme.typography.bodyMedium.copy(color = CoreColors.TextSecondary)) },
            confirmButton = {
                TextButton(onClick = { showDiscardDialog = false; onBack() }) {
                    Text("Discard", color = CoreColors.Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    onSave(tfv.text)
                    savedContent = tfv.text
                    onBack()
                }) {
                    Text("Save & Exit", color = CoreColors.Terracotta)
                }
            }
        )
    }
}

@Composable
private fun EditorChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(if (active) CoreColors.TerracottaSoft else Color.Transparent)
            .border(1.dp, if (active) CoreColors.Terracotta.copy(alpha = 0.5f) else CoreColors.Border, RoundedCornerShape(7.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = if (active) CoreColors.Terracotta else CoreColors.TextSecondary, modifier = Modifier.size(14.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = if (active) CoreColors.TextPrimary else CoreColors.TextSecondary,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium
            )
        )
    }
}
