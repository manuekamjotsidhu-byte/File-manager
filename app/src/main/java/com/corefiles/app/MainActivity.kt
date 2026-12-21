package com.corefiles.app

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.FileObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.corefiles.app.data.AioRepository
import com.corefiles.app.data.ArchiveEntryInfo
import com.corefiles.app.data.CleanupReport
import com.corefiles.app.data.DocumentEngine
import com.corefiles.app.data.FileCategory
import com.corefiles.app.data.FileItem
import com.corefiles.app.data.FileRepository
import com.corefiles.app.data.HomeSnapshot
import com.corefiles.app.data.SortMode
import com.corefiles.app.data.StorageStats
import com.corefiles.app.ui.components.ArchiveInspectorDialog
import com.corefiles.app.ui.components.FileGridCard
import com.corefiles.app.ui.components.FileRowCard
import com.corefiles.app.ui.components.TextInputDialog
import com.corefiles.app.ui.screens.CodeEditorScreen
import com.corefiles.app.ui.screens.FullAudioPagerScreen
import com.corefiles.app.ui.screens.FullImagePagerScreen
import com.corefiles.app.ui.screens.FullVideoPagerScreen
import com.corefiles.app.ui.screens.MediaEntry
import com.corefiles.app.ui.screens.FullPdfViewerScreen
import com.corefiles.app.ui.screens.HomeDashboardScreen
import com.corefiles.app.ui.screens.ToolsHubScreen
import com.corefiles.app.ui.screens.TrashScreen
import com.corefiles.app.ui.theme.CoreColors
import com.corefiles.app.ui.theme.CoreFilesTheme
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

private enum class AppTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    FILES("Files", Icons.Rounded.Folder),
    TRASH("Trash", Icons.Rounded.DeleteOutline),
    TOOLS("Tools", Icons.Rounded.Build)
}

private data class EditorSession(
    val file: File?,
    val uri: Uri?,
    val name: String,
    val extension: String,
    val content: String,
    val totalBytes: Long,
    val truncated: Boolean,
    val canWrite: Boolean
)

private data class ExternalViewerTarget(
    val uri: Uri,
    val mimeType: String?
)

class MainActivity : ComponentActivity() {
    private val hasPermissionState = mutableStateOf(false)
    private val externalTargetState = mutableStateOf<ExternalViewerTarget?>(null)

    private val legacyPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { hasPermissionState.value = checkStoragePermission() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hasPermissionState.value = checkStoragePermission()
        handleIncomingIntent(intent)

        setContent {
            CoreFilesTheme {
                val hasPerm by hasPermissionState
                val externalTarget by externalTargetState
                if (hasPerm || externalTarget != null) {
                    CoreFilesApp(
                        externalTarget = externalTarget,
                        onExternalTargetHandled = { externalTargetState.value = null },
                        hasStoragePermission = hasPerm,
                        onRequestPermission = { requestStoragePermission() }
                    )
                } else {
                    PermissionOnboardingScreen(onGrant = { requestStoragePermission() })
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        hasPermissionState.value = checkStoragePermission()
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_VIEW || action == Intent.ACTION_EDIT) {
            val data = intent.data ?: return
            externalTargetState.value = ExternalViewerTarget(data, intent.type)
        }
    }

    private fun checkStoragePermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Environment.isExternalStorageManager() else true

    private fun requestStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                startActivity(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:$packageName")
                })
            } catch (_: Exception) {
                startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            }
        } else {
            legacyPermLauncher.launch(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE))
        }
    }
}

@Composable
private fun PermissionOnboardingScreen(onGrant: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(CoreColors.Bg).statusBarsPadding().navigationBarsPadding().padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)).background(CoreColors.TerracottaSoft).border(1.dp, CoreColors.Terracotta.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = CoreColors.Terracotta, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text("CoreFiles", style = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp))
        Spacer(Modifier.height(14.dp))
        Text(
            "Allow storage access to browse files, edit text and code, view PDFs, and manage archives.",
            style = MaterialTheme.typography.bodyMedium.copy(color = CoreColors.TextSecondary)
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onGrant,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CoreColors.Terracotta, contentColor = Color(0xFF141210)),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) { Text("Allow Storage Access", fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp) }
    }
}

private val TEXT_EXTENSIONS = setOf(
    "txt", "md", "log", "json", "xml", "yaml", "yml", "ini", "conf", "env", "toml",
    "sh", "py", "kt", "kts", "java", "js", "mjs", "ts", "tsx", "jsx", "css", "scss", "html", "htm",
    "sql", "c", "h", "cpp", "hpp", "rs", "go", "php", "rb", "lua", "csv", "properties", "gradle"
)
private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "bmp", "gif")
private val VIDEO_EXTENSIONS = setOf("mp4", "mkv", "mov", "webm", "avi", "3gp")
private val AUDIO_EXTENSIONS = setOf("mp3", "flac", "wav", "ogg", "m4a", "aac", "opus")
private val ARCHIVE_EXTENSIONS = setOf("zip", "jar", "apk", "gz")

@Composable
private fun CoreFilesApp(
    externalTarget: ExternalViewerTarget?,
    onExternalTargetHandled: () -> Unit,
    hasStoragePermission: Boolean,
    onRequestPermission: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val rootDir = remember { FileRepository.rootDir }
    var activeTab by remember { mutableStateOf(AppTab.HOME) }
    var activeCategory by remember { mutableStateOf<FileCategory?>(null) }
    var activeTool by remember { mutableStateOf<String?>(null) }

    var homeSnapshot by remember { mutableStateOf(HomeSnapshot(StorageStats(0L, 0L, 0L), emptyList(), emptyList(), emptyMap())) }
    var cleanupReport by remember { mutableStateOf<CleanupReport?>(null) }
    var trashItems by remember { mutableStateOf<List<FileItem>>(emptyList()) }

    var editorSession by remember { mutableStateOf<EditorSession?>(null) }
    var pdfSession by remember { mutableStateOf<Pair<File, String>?>(null) }
    var imageSession by remember { mutableStateOf<Pair<List<MediaEntry>, Int>?>(null) }
    var videoSession by remember { mutableStateOf<Pair<List<MediaEntry>, Int>?>(null) }
    var audioSession by remember { mutableStateOf<Pair<List<MediaEntry>, Int>?>(null) }
    var pendingScanFile by remember { mutableStateOf<File?>(null) }

    var currentDir by remember { mutableStateOf(rootDir) }
    var items by remember { mutableStateOf<List<FileItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    var sortMode by remember { mutableStateOf(SortMode.NAME) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showCreateMenu by remember { mutableStateOf(false) }
    var showHidden by remember { mutableStateOf(false) }
    var isGrid by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    var selectedPaths by remember { mutableStateOf<Set<String>>(emptySet()) }
    var clipboardFiles by remember { mutableStateOf<List<File>>(emptyList()) }
    var clipboardMove by remember { mutableStateOf(false) }

    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<FileItem?>(null) }
    var showZipDialog by remember { mutableStateOf(false) }
    var inspectArchive by remember { mutableStateOf<FileItem?>(null) }
    var archiveEntries by remember { mutableStateOf<List<ArchiveEntryInfo>>(emptyList()) }

    fun shareFile(file: File) {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                type = "*/*"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }, "Share ${file.name}"))
        } catch (_: Exception) {}
    }

    fun openTextEditorForFile(file: File) {
        scope.launch {
            FileRepository.readTextFile(file)
                .onSuccess { res ->
                    editorSession = EditorSession(
                        file = file,
                        uri = null,
                        name = file.name,
                        extension = file.extension.lowercase(Locale.ROOT),
                        content = res.content,
                        totalBytes = res.totalBytes,
                        truncated = res.truncated,
                        canWrite = file.canWrite()
                    )
                }
                .onFailure { snackbarHostState.showSnackbar("Open failed: ${it.message}") }
        }
    }


    fun removeItemsOptimistically(paths: Set<String>) {
        items = items.filterNot { it.path in paths }
        val updatedCats = homeSnapshot.allCategorized.mapValues { e -> e.value.filterNot { it.path in paths } }
        val updatedSummaries = homeSnapshot.categories.map { cs ->
            val list = updatedCats[cs.category].orEmpty()
            cs.copy(count = list.size, totalBytes = list.sumOf { it.sizeBytes })
        }
        homeSnapshot = homeSnapshot.copy(
            recentFiles = homeSnapshot.recentFiles.filterNot { it.path in paths },
            categories = updatedSummaries,
            allCategorized = updatedCats
        )
    }

    fun plural(n: Int, singular: String): String = if (n == 1) "1 $singular" else "$n ${singular}s"

    fun refreshAll(showBar: Boolean = false) {
        if (!hasStoragePermission) return
        scope.launch {
            if (showBar) isLoading = true
            homeSnapshot = AioRepository.scanHome(context)
            trashItems = AioRepository.listTrash(context)
            items = if (activeCategory != null) homeSnapshot.allCategorized[activeCategory].orEmpty()
            else FileRepository.listDirectory(currentDir, sortMode, showHidden)
            isLoading = false
        }
    }

    LaunchedEffect(externalTarget) {
        val target = externalTarget ?: return@LaunchedEffect
        val uri = target.uri
        val name = FileRepository.queryDisplayName(context, uri)
        val ext = name.substringAfterLast(".", "").lowercase(Locale.ROOT)
        val mime = target.mimeType?.lowercase(Locale.ROOT).orEmpty()
        onExternalTargetHandled()

        when {
            mime == "application/pdf" || ext == "pdf" -> {
                if (uri.scheme == "file" && uri.path != null) {
                    pdfSession = File(uri.path!!) to name
                } else {
                    FileRepository.copyUriToCacheFile(context, uri, name)
                        .onSuccess { pdfSession = it to name }
                        .onFailure { snackbarHostState.showSnackbar("PDF open failed: ${it.message}") }
                }
            }
            mime.startsWith("video/") || ext in VIDEO_EXTENSIONS -> {
                if (uri.scheme == "file" && uri.path != null) {
                    videoSession = listOf(MediaEntry(File(uri.path!!), name)) to 0
                } else {
                    FileRepository.copyUriToCacheFile(context, uri, name)
                        .onSuccess { videoSession = listOf(MediaEntry(it, name)) to 0 }
                        .onFailure { snackbarHostState.showSnackbar("Video open failed: ${it.message}") }
                }
            }
            mime.startsWith("audio/") || ext in AUDIO_EXTENSIONS -> {
                if (uri.scheme == "file" && uri.path != null) {
                    audioSession = listOf(MediaEntry(File(uri.path!!), name)) to 0
                } else {
                    FileRepository.copyUriToCacheFile(context, uri, name)
                        .onSuccess { audioSession = listOf(MediaEntry(it, name)) to 0 }
                        .onFailure { snackbarHostState.showSnackbar("Audio open failed: ${it.message}") }
                }
            }
            mime.startsWith("image/") || ext in IMAGE_EXTENSIONS -> {
                if (uri.scheme == "file" && uri.path != null) {
                    imageSession = listOf(MediaEntry(File(uri.path!!), name)) to 0
                } else {
                    FileRepository.copyUriToCacheFile(context, uri, name)
                        .onSuccess { imageSession = listOf(MediaEntry(it, name)) to 0 }
                        .onFailure { snackbarHostState.showSnackbar("Image open failed: ${it.message}") }
                }
            }
            mime.contains("zip") || mime.contains("gzip") || mime.contains("java-archive") || ext in ARCHIVE_EXTENSIONS -> {
                val cached = if (uri.scheme == "file" && uri.path != null) Result.success(File(uri.path!!))
                else FileRepository.copyUriToCacheFile(context, uri, name)
                cached.onSuccess { f ->
                    inspectArchive = FileItem(f, name, f.absolutePath, false, f.length(), 0, f.lastModified(), ext)
                    archiveEntries = emptyList()
                    if (ext != "gz") FileRepository.listZipEntries(f).onSuccess { archiveEntries = it }
                }.onFailure { snackbarHostState.showSnackbar("Archive open failed: ${it.message}") }
            }
            else -> {
                val localFile = if (uri.scheme == "file" && uri.path != null) File(uri.path!!) else null
                if (localFile != null && localFile.exists()) {
                    openTextEditorForFile(localFile)
                } else {
                    FileRepository.readTextFromUri(context, uri)
                        .onSuccess { res ->
                            editorSession = EditorSession(
                                file = null,
                                uri = uri,
                                name = name,
                                extension = ext.ifBlank { if (mime.contains("json")) "json" else "txt" },
                                content = res.content,
                                totalBytes = res.totalBytes,
                                truncated = res.truncated,
                                canWrite = true
                            )
                        }
                        .onFailure { snackbarHostState.showSnackbar("Open failed: ${it.message}") }
                }
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, hasStoragePermission) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && hasStoragePermission) {
                refreshAll(showBar = false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Live filesystem watcher so new downloads/edits appear without reopening the app
    DisposableEffect(currentDir.absolutePath, hasStoragePermission) {
        if (!hasStoragePermission) {
            onDispose {}
        } else {
            val handler = Handler(Looper.getMainLooper())
            val pendingRefresh = Runnable { refreshAll(showBar = false) }
            val mask = FileObserver.CREATE or FileObserver.DELETE or
                FileObserver.MOVED_FROM or FileObserver.MOVED_TO or
                FileObserver.CLOSE_WRITE or FileObserver.ATTRIB
            val onChange: (Int, String?) -> Unit = { _, _ ->
                handler.removeCallbacks(pendingRefresh)
                handler.postDelayed(pendingRefresh, 300L)
            }
            val fileObserver = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                object : FileObserver(currentDir, mask) {
                    override fun onEvent(event: Int, path: String?) = onChange(event, path)
                }
            } else {
                @Suppress("DEPRECATION")
                object : FileObserver(currentDir.absolutePath, mask) {
                    override fun onEvent(event: Int, path: String?) = onChange(event, path)
                }
            }
            try { fileObserver.startWatching() } catch (_: Exception) {}
            onDispose {
                handler.removeCallbacks(pendingRefresh)
                try { fileObserver.stopWatching() } catch (_: Exception) {}
            }
        }
    }

    LaunchedEffect(hasStoragePermission) { if (hasStoragePermission) refreshAll() }
    LaunchedEffect(currentDir, sortMode, showHidden, activeCategory, hasStoragePermission) {
        if (!hasStoragePermission) return@LaunchedEffect
        isLoading = true
        items = if (activeCategory != null) homeSnapshot.allCategorized[activeCategory].orEmpty()
        else FileRepository.listDirectory(currentDir, sortMode, showHidden)
        isLoading = false
    }

    val scanLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val raw = pendingScanFile
        pendingScanFile = null
        if (ok && raw != null && raw.exists()) {
            scope.launch {
                val outDir = File(rootDir, "Documents/CoreFiles_Scans")
                DocumentEngine.scanImageFileToPdf(raw, outDir)
                    .onSuccess { pdf ->
                        raw.delete()
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        pdfSession = pdf to pdf.name
                        snackbarHostState.showSnackbar("Saved ${pdf.name}")
                        refreshAll()
                    }
                    .onFailure {
                        raw.delete()
                        snackbarHostState.showSnackbar("Scan failed: ${it.message}")
                    }
            }
        } else {
            raw?.delete()
        }
    }

    fun launchDocumentScanner() {
        try {
            val tmp = File(context.cacheDir, "scan_${System.currentTimeMillis()}.jpg")
            pendingScanFile = tmp
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tmp)
            scanLauncher.launch(uri)
        } catch (e: Exception) {
            scope.launch { snackbarHostState.showSnackbar("Camera unavailable: ${e.message}") }
        }
    }

    editorSession?.let { session ->
        CodeEditorScreen(
            fileName = session.name,
            extension = session.extension,
            initialContent = session.content,
            totalBytes = session.totalBytes,
            truncated = session.truncated,
            canWrite = session.canWrite,
            onBack = { editorSession = null; refreshAll() },
            onSave = { newText ->
                scope.launch {
                    val res = when {
                        session.file != null -> FileRepository.writeTextFile(session.file, newText)
                        session.uri != null -> FileRepository.writeTextToUri(context, session.uri, newText)
                        else -> Result.failure(IllegalStateException("No target"))
                    }
                    res.onSuccess {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        snackbarHostState.showSnackbar("Saved ${session.name}")
                        refreshAll()
                    }.onFailure {
                        snackbarHostState.showSnackbar("Save failed: ${it.message}")
                    }
                }
            },
            onShare = {
                session.file?.let { shareFile(it) } ?: session.uri?.let { u ->
                    try {
                        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_STREAM, u)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }, "Share ${session.name}"))
                    } catch (_: Exception) {}
                }
            }
        )
        return
    }

    pdfSession?.let { (pdf, name) ->
        FullPdfViewerScreen(file = pdf, displayName = name, onBack = { pdfSession = null }, onShare = { shareFile(pdf) })
        return
    }

    imageSession?.let { (list, idx) ->
        FullImagePagerScreen(entries = list, initialIndex = idx, onBack = { imageSession = null }, onShare = { shareFile(it) })
        return
    }

    videoSession?.let { (list, idx) ->
        FullVideoPagerScreen(entries = list, initialIndex = idx, onBack = { videoSession = null }, onShare = { shareFile(it) })
        return
    }

    audioSession?.let { (list, idx) ->
        FullAudioPagerScreen(entries = list, initialIndex = idx, onBack = { audioSession = null }, onShare = { shareFile(it) })
        return
    }

    if (!hasStoragePermission) {
        PermissionOnboardingScreen(onGrant = onRequestPermission)
        return
    }

    val isAtRoot = currentDir.absolutePath == rootDir.absolutePath
    BackHandler(enabled = selectedPaths.isNotEmpty() || showSearch || activeCategory != null || activeTab != AppTab.HOME || !isAtRoot) {
        when {
            selectedPaths.isNotEmpty() -> selectedPaths = emptySet()
            showSearch -> { showSearch = false; searchQuery = "" }
            activeTab == AppTab.FILES && activeCategory != null -> { activeCategory = null; activeTab = AppTab.HOME }
            activeTab == AppTab.FILES && !isAtRoot -> currentDir.parentFile?.let { currentDir = it }
            activeTab != AppTab.HOME -> activeTab = AppTab.HOME
        }
    }

    val visibleItems = remember(items, searchQuery) {
        if (searchQuery.isBlank()) items
        else items.filter { it.name.contains(searchQuery.trim(), ignoreCase = true) }
    }

    fun openItem(item: FileItem) {
        if (selectedPaths.isNotEmpty()) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            selectedPaths = if (item.path in selectedPaths) selectedPaths - item.path else selectedPaths + item.path
            return
        }
        if (item.isDirectory) {
            activeCategory = null
            currentDir = item.file
            searchQuery = ""
            activeTab = AppTab.FILES
            return
        }
        when {
            item.extension in ARCHIVE_EXTENSIONS -> {
                inspectArchive = item
                archiveEntries = emptyList()
                if (item.extension != "gz") {
                    scope.launch { FileRepository.listZipEntries(item.file).onSuccess { archiveEntries = it } }
                }
            }
            item.extension == "pdf" -> pdfSession = item.file to item.name
            item.extension in IMAGE_EXTENSIONS -> {
                val pool = (if (visibleItems.any { it.path == item.path }) visibleItems else homeSnapshot.allCategorized[FileCategory.IMAGES].orEmpty())
                    .filter { !it.isDirectory && it.extension in IMAGE_EXTENSIONS }
                    .map { MediaEntry(it.file, it.name) }
                val finalPool = pool.ifEmpty { listOf(MediaEntry(item.file, item.name)) }
                val startIdx = finalPool.indexOfFirst { it.file.absolutePath == item.path }.coerceAtLeast(0)
                imageSession = finalPool to startIdx
            }
            item.extension in VIDEO_EXTENSIONS -> {
                val pool = (if (visibleItems.any { it.path == item.path }) visibleItems else homeSnapshot.allCategorized[FileCategory.VIDEOS].orEmpty())
                    .filter { !it.isDirectory && it.extension in VIDEO_EXTENSIONS }
                    .map { MediaEntry(it.file, it.name) }
                val finalPool = pool.ifEmpty { listOf(MediaEntry(item.file, item.name)) }
                val startIdx = finalPool.indexOfFirst { it.file.absolutePath == item.path }.coerceAtLeast(0)
                videoSession = finalPool to startIdx
            }
            item.extension in AUDIO_EXTENSIONS -> {
                val pool = (if (visibleItems.any { it.path == item.path }) visibleItems else homeSnapshot.allCategorized[FileCategory.AUDIO].orEmpty())
                    .filter { !it.isDirectory && it.extension in AUDIO_EXTENSIONS }
                    .map { MediaEntry(it.file, it.name) }
                val finalPool = pool.ifEmpty { listOf(MediaEntry(item.file, item.name)) }
                val startIdx = finalPool.indexOfFirst { it.file.absolutePath == item.path }.coerceAtLeast(0)
                audioSession = finalPool to startIdx
            }
            item.extension in TEXT_EXTENSIONS -> openTextEditorForFile(item.file)
            else -> {
                if (item.sizeBytes in 0..FileRepository.MAX_EDIT_BYTES.toLong()) {
                    openTextEditorForFile(item.file)
                } else {
                    try {
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", item.file)
                        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, "*/*")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }, "Open ${item.name}"))
                    } catch (_: Exception) {
                        scope.launch { snackbarHostState.showSnackbar("No app to open ${item.name}") }
                    }
                }
            }
        }
    }

    fun toggleSelect(item: FileItem) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        selectedPaths = if (item.path in selectedPaths) selectedPaths - item.path else selectedPaths + item.path
    }

    Scaffold(
        containerColor = CoreColors.Bg,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = CoreColors.SurfaceElevated,
                    contentColor = CoreColors.TextPrimary,
                    actionColor = CoreColors.Terracotta,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.border(1.dp, CoreColors.BorderStrong, RoundedCornerShape(10.dp))
                )
            }
        },
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth().background(Color(0xFF141412)).navigationBarsPadding()) {
                HorizontalDivider(color = CoreColors.Border, thickness = 1.dp)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable { activeTab = tab }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) CoreColors.TerracottaSoft else Color.Transparent)
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(tab.icon, contentDescription = tab.label, tint = if (selected) CoreColors.Terracotta else CoreColors.TextMuted, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (selected) CoreColors.TextPrimary else CoreColors.TextMuted,
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                    fontSize = 11.sp
                                )
                            )
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            if (activeTab == AppTab.FILES && activeCategory == null && selectedPaths.isEmpty() && clipboardFiles.isEmpty()) {
                Box {
                    FloatingActionButton(
                        onClick = { showCreateMenu = true },
                        containerColor = CoreColors.Terracotta,
                        contentColor = Color(0xFF141210),
                        shape = RoundedCornerShape(14.dp)
                    ) { Icon(Icons.Rounded.Add, contentDescription = "Create") }
                    DropdownMenu(expanded = showCreateMenu, onDismissRequest = { showCreateMenu = false }, containerColor = CoreColors.SurfaceElevated) {
                        DropdownMenuItem(
                            text = { Text("New file", color = CoreColors.TextPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.NoteAdd, contentDescription = null, tint = CoreColors.Steel) },
                            onClick = { showCreateMenu = false; showNewFileDialog = true }
                        )
                        DropdownMenuItem(
                            text = { Text("New Folder", color = CoreColors.TextPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, tint = CoreColors.Terracotta) },
                            onClick = { showCreateMenu = false; showNewFolderDialog = true }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            AnimatedContent(targetState = activeTab, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "tab", modifier = Modifier.fillMaxSize()) { tab ->
                when (tab) {
                    AppTab.HOME -> HomeDashboardScreen(
                        snapshot = homeSnapshot,
                        onOpenSearch = { activeCategory = null; activeTab = AppTab.FILES; showSearch = true },
                        onOpenBrowse = { sub ->
                            activeCategory = null
                            val t = if (sub.isEmpty()) rootDir else File(rootDir, sub)
                            currentDir = if (t.exists()) t else rootDir
                            activeTab = AppTab.FILES
                        },
                        onOpenCategory = { cat -> activeCategory = cat; activeTab = AppTab.FILES },
                        onOpenRecentFile = { item -> openItem(item) },
                        onOpenTool = { tool ->
                            when (tool) {
                                "scanner" -> launchDocumentScanner()
                                "trash" -> {
                                    activeTab = AppTab.TRASH
                                    refreshAll(showBar = false)
                                }
                                "cleanup" -> {
                                    activeTool = "cleanup"
                                    activeTab = AppTab.TOOLS
                                    scope.launch { cleanupReport = AioRepository.scanCleanup() }
                                }
                                else -> {
                                    activeTool = tool
                                    activeTab = AppTab.TOOLS
                                }
                            }
                        }
                    )

                    AppTab.FILES -> Column(modifier = Modifier.fillMaxSize()) {
                        Row(modifier = Modifier.fillMaxWidth().background(CoreColors.Surface).padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (!isAtRoot || activeCategory != null) {
                                IconButton(onClick = {
                                    if (activeCategory != null) { activeCategory = null; activeTab = AppTab.HOME }
                                    else currentDir.parentFile?.let { currentDir = it }
                                }) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = CoreColors.TextPrimary) }
                            }
                            Column(modifier = Modifier.weight(1f).padding(start = if (isAtRoot && activeCategory == null) 6.dp else 0.dp)) {
                                Text(activeCategory?.label ?: if (isAtRoot) "Storage" else currentDir.name, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 19.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${plural(visibleItems.size, "item")} · ${sortMode.label}", style = MaterialTheme.typography.labelSmall.copy(color = CoreColors.TextMuted))
                            }
                            IconButton(onClick = { showSearch = !showSearch; if (!showSearch) searchQuery = "" }) {
                                Icon(if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search, contentDescription = "Search", tint = CoreColors.TextSecondary)
                            }
                            IconButton(onClick = { isGrid = !isGrid }) {
                                Icon(if (isGrid) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView, contentDescription = "View", tint = CoreColors.TextSecondary)
                            }
                            Box {
                                IconButton(onClick = { showSortMenu = true }) { Icon(Icons.Rounded.Sort, contentDescription = "Sort", tint = CoreColors.TextSecondary) }
                                DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }, containerColor = CoreColors.SurfaceElevated) {
                                    SortMode.entries.forEach { mode ->
                                        DropdownMenuItem(text = { Text(mode.label, color = if (mode == sortMode) CoreColors.Terracotta else CoreColors.TextPrimary) }, onClick = { sortMode = mode; showSortMenu = false })
                                    }
                                    DropdownMenuItem(
                                        text = { Text(if (showHidden) "Hide dotfiles" else "Show dotfiles", color = CoreColors.TextSecondary) },
                                        leadingIcon = { Icon(if (showHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = null, tint = CoreColors.TextSecondary) },
                                        onClick = { showHidden = !showHidden; showSortMenu = false }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Refresh", color = CoreColors.TextSecondary) },
                                        leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null, tint = CoreColors.TextSecondary) },
                                        onClick = { refreshAll(); showSortMenu = false }
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = CoreColors.Border, thickness = 1.dp)

                        AnimatedVisibility(visible = showSearch) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Filter items…", color = CoreColors.TextMuted) },
                                singleLine = true,
                                shape = RoundedCornerShape(9.dp),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CoreColors.Terracotta, unfocusedBorderColor = CoreColors.Border, focusedContainerColor = CoreColors.Surface, unfocusedContainerColor = CoreColors.Surface),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }

                        if (activeCategory == null) {
                            BreadcrumbRow(rootDir = rootDir, currentDir = currentDir, onJump = { currentDir = it })
                            HorizontalDivider(color = CoreColors.Border.copy(alpha = 0.5f), thickness = 0.5.dp)
                        }
                        if (isLoading) {
                            LinearProgressIndicator(color = CoreColors.Terracotta, trackColor = Color.Transparent, modifier = Modifier.fillMaxWidth().height(2.dp))
                        }

                        if (visibleItems.isEmpty() && !isLoading) {
                            Column(modifier = Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = CoreColors.TextMuted, modifier = Modifier.size(44.dp))
                                Spacer(Modifier.height(10.dp))
                                Text("Empty", style = MaterialTheme.typography.titleMedium.copy(color = CoreColors.TextSecondary))
                            }
                        } else if (isGrid) {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(148.dp),
                                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 84.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                gridItems(visibleItems, key = { it.path }) { item ->
                                    FileGridCard(item = item, selected = item.path in selectedPaths, onClick = { openItem(item) }, onLongClick = { toggleSelect(item) })
                                }
                            }
                        } else {
                            LazyColumn(contentPadding = PaddingValues(bottom = 84.dp), modifier = Modifier.fillMaxSize()) {
                                items(visibleItems, key = { it.path }) { item ->
                                    FileRowCard(item = item, selected = item.path in selectedPaths, onClick = { openItem(item) }, onLongClick = { toggleSelect(item) }, modifier = Modifier.animateItem())
                                }
                            }
                        }
                    }

                    AppTab.TRASH -> TrashScreen(
                        trashItems = trashItems,
                        onRestore = { item ->
                            trashItems = trashItems.filterNot { it.path == item.path }
                            scope.launch {
                                AioRepository.restoreFromTrash(item.file)
                                    .onSuccess { snackbarHostState.showSnackbar("Restored to Download/${it.name}") }
                                    .onFailure { snackbarHostState.showSnackbar("Could not restore item") }
                                refreshAll(showBar = false)
                            }
                        },
                        onDeletePermanently = { item ->
                            trashItems = trashItems.filterNot { it.path == item.path }
                            scope.launch {
                                FileRepository.deleteFiles(listOf(item.file))
                                    .onSuccess { snackbarHostState.showSnackbar("Deleted permanently") }
                                refreshAll(showBar = false)
                            }
                        },
                        onEmptyTrash = {
                            trashItems = emptyList()
                            scope.launch {
                                AioRepository.emptyTrash(context)
                                    .onSuccess { snackbarHostState.showSnackbar("Removed ${plural(it, "item")}") }
                                refreshAll(showBar = false)
                            }
                        }
                    )

                    AppTab.TOOLS -> ToolsHubScreen(
                        cleanupReport = cleanupReport,
                        activeTool = activeTool,
                        onSelectTool = { activeTool = it },
                        onLaunchScanner = { launchDocumentScanner() },
                        onOpenDocuments = { activeCategory = FileCategory.DOCUMENTS; activeTab = AppTab.FILES },
                        onNewCodeFile = { showNewFileDialog = true },
                        onOpenDefaultAppsSettings = {
                            try {
                                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                })
                            } catch (_: Exception) {}
                        },
                        onRunCleanupScan = { scope.launch { cleanupReport = AioRepository.scanCleanup() } },
                        onCleanJunk = {
                            val r = cleanupReport ?: return@ToolsHubScreen
                            scope.launch {
                                FileRepository.deleteFiles(r.junkFiles.map { it.file } + r.emptyFolders)
                                    .onSuccess { snackbarHostState.showSnackbar("Cleaned ${plural(it, "item")}") }
                                cleanupReport = AioRepository.scanCleanup()
                                refreshAll()
                            }
                        },
                        onOpenArchiveBrowse = { activeCategory = FileCategory.ARCHIVES; activeTab = AppTab.FILES }
                    )
                }
            }

            AnimatedVisibility(visible = selectedPaths.isNotEmpty(), modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp, start = 12.dp, end = 12.dp)) {
                val selectedItems = items.filter { it.path in selectedPaths }
                Row(
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(CoreColors.SurfaceElevated).border(1.dp, CoreColors.BorderStrong, RoundedCornerShape(12.dp)).horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text("${selectedItems.size}", style = MaterialTheme.typography.titleMedium.copy(color = CoreColors.Terracotta, fontFamily = FontFamily.Monospace), modifier = Modifier.padding(horizontal = 8.dp))
                    ActionIcon(Icons.Rounded.ContentCopy, "Copy") { clipboardFiles = selectedItems.map { it.file }; clipboardMove = false; selectedPaths = emptySet() }
                    ActionIcon(Icons.Rounded.DriveFileMove, "Move") { clipboardFiles = selectedItems.map { it.file }; clipboardMove = true; selectedPaths = emptySet() }
                    if (selectedItems.size == 1) ActionIcon(Icons.Rounded.DriveFileRenameOutline, "Rename") { renameTarget = selectedItems.first() }
                    ActionIcon(Icons.Rounded.FolderZip, "Zip") { showZipDialog = true }
                    ActionIcon(Icons.Rounded.Share, "Share") { selectedItems.firstOrNull()?.file?.takeIf { it.isFile }?.let { shareFile(it) } }
                    ActionIcon(Icons.Rounded.Delete, "Trash", tint = CoreColors.Danger) {
                        val targetFiles = selectedItems.map { it.file }
                        val targetPaths = selectedItems.map { it.path }.toSet()
                        selectedPaths = emptySet()
                        removeItemsOptimistically(targetPaths)
                        scope.launch {
                            AioRepository.moveToTrash(context, targetFiles)
                                .onSuccess { snackbarHostState.showSnackbar("Moved ${plural(it, "item")} to Trash") }
                                .onFailure { snackbarHostState.showSnackbar("Could not move to Trash") }
                            refreshAll()
                        }
                    }
                    ActionIcon(Icons.Rounded.Close, "Cancel") { selectedPaths = emptySet() }
                }
            }

            AnimatedVisibility(visible = clipboardFiles.isNotEmpty() && selectedPaths.isEmpty() && activeTab == AppTab.FILES, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp)) {
                Row(
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(CoreColors.SurfaceElevated).border(1.dp, CoreColors.Terracotta.copy(alpha = 0.6f), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("${if (clipboardMove) "Move" else "Copy"} ${clipboardFiles.size}", style = MaterialTheme.typography.labelMedium.copy(color = CoreColors.TextPrimary))
                    Button(
                        onClick = {
                            scope.launch {
                                FileRepository.copyOrMove(clipboardFiles, currentDir, clipboardMove)
                                    .onSuccess { snackbarHostState.showSnackbar("${if (clipboardMove) "Moved" else "Copied"} ${plural(it, "item")}") }
                                clipboardFiles = emptyList()
                                refreshAll()
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CoreColors.Terracotta, contentColor = Color(0xFF141210)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) { Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(4.dp)); Text("Paste", fontSize = 12.sp) }
                    IconButton(onClick = { clipboardFiles = emptyList() }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = CoreColors.TextSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }

    if (showNewFolderDialog) {
        TextInputDialog("New Folder", "Folder name", "", "Create", { showNewFolderDialog = false }) { name ->
            showNewFolderDialog = false
            scope.launch {
                FileRepository.createFolder(currentDir, name).onSuccess { snackbarHostState.showSnackbar("Created $name") }.onFailure { snackbarHostState.showSnackbar("Error: ${it.message}") }
                refreshAll()
            }
        }
    }

    if (showNewFileDialog) {
        TextInputDialog("New file", "File name (e.g. notes.md)", "untitled.txt", "Create & Edit", { showNewFileDialog = false }) { name ->
            showNewFileDialog = false
            scope.launch {
                val targetDir = if (activeTab == AppTab.FILES && activeCategory == null) currentDir else File(rootDir, "Documents").apply { mkdirs() }
                FileRepository.createEmptyFile(targetDir, name).onSuccess { file ->
                    refreshAll()
                    openTextEditorForFile(file)
                }.onFailure { snackbarHostState.showSnackbar("Error: ${it.message}") }
            }
        }
    }

    renameTarget?.let { target ->
        TextInputDialog("Rename", "New name", target.name, "Save", { renameTarget = null }) { newName ->
            renameTarget = null
            selectedPaths = emptySet()
            scope.launch {
                FileRepository.renameFile(target.file, newName).onSuccess { renamed ->
                    items = items.map { if (it.path == target.path) it.copy(file = renamed, name = renamed.name, path = renamed.absolutePath, extension = renamed.extension.lowercase(Locale.ROOT)) else it }
                    snackbarHostState.showSnackbar("Renamed to $newName")
                }.onFailure { snackbarHostState.showSnackbar("Error: ${it.message}") }
                refreshAll()
            }
        }
    }

    if (showZipDialog) {
        val selectedFiles = items.filter { it.path in selectedPaths }.map { it.file }
        TextInputDialog("Create ZIP Archive", "Archive name", "archive.zip", "Compress", { showZipDialog = false }) { name ->
            showZipDialog = false
            val zipName = if (name.lowercase(Locale.ROOT).endsWith(".zip")) name else "$name.zip"
            scope.launch {
                FileRepository.createZip(selectedFiles, File(currentDir, zipName)).onSuccess {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    snackbarHostState.showSnackbar("Created $zipName")
                }.onFailure { snackbarHostState.showSnackbar("ZIP error: ${it.message}") }
                selectedPaths = emptySet()
                refreshAll()
            }
        }
    }

    inspectArchive?.let { arch ->
        ArchiveInspectorDialog(arch.name, archiveEntries, { inspectArchive = null }) {
            inspectArchive = null
            val destName = arch.name.substringBeforeLast(".").ifBlank { "extracted" }
            val destParent = arch.file.parentFile?.takeIf { it.canWrite() && it != context.cacheDir } ?: File(rootDir, "Download").apply { mkdirs() }
            scope.launch {
                FileRepository.extractArchive(arch.file, File(destParent, destName)).onSuccess {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    snackbarHostState.showSnackbar("Extracted ${plural(it, "file")} to $destName/")
                }.onFailure { snackbarHostState.showSnackbar("Extract failed: ${it.message}") }
                refreshAll()
            }
        }
    }
}

@Composable
private fun ActionIcon(icon: ImageVector, contentDescription: String, tint: Color = CoreColors.TextPrimary, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(36.dp)) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun BreadcrumbRow(rootDir: File, currentDir: File, onJump: (File) -> Unit) {
    val segments = remember(currentDir.absolutePath) {
        val list = mutableListOf<Pair<String, File>>()
        val rel = currentDir.absolutePath.removePrefix(rootDir.absolutePath).trimStart('/')
        list.add("Storage" to rootDir)
        if (rel.isNotEmpty()) {
            var acc = rootDir
            for (part in rel.split('/')) {
                acc = File(acc, part)
                list.add(part to acc)
            }
        }
        list
    }
    Row(modifier = Modifier.fillMaxWidth().background(CoreColors.Bg).horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        segments.forEachIndexed { idx, (label, file) ->
            val isLast = idx == segments.lastIndex
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(color = if (isLast) CoreColors.Terracotta else CoreColors.TextSecondary, fontWeight = if (isLast) FontWeight.SemiBold else FontWeight.Normal),
                modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(if (isLast) CoreColors.TerracottaSoft else Color.Transparent).clickable { onJump(file) }.padding(horizontal = 7.dp, vertical = 3.dp)
            )
            if (!isLast) Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = CoreColors.TextMuted, modifier = Modifier.size(14.dp))
        }
    }
}
