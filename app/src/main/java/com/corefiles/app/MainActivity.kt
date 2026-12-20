package com.corefiles.app

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.corefiles.app.data.AioRepository
import com.corefiles.app.data.ArchiveEntryInfo
import com.corefiles.app.data.CleanupReport
import com.corefiles.app.data.FileCategory
import com.corefiles.app.data.FileItem
import com.corefiles.app.data.FileRepository
import com.corefiles.app.data.HomeSnapshot
import com.corefiles.app.data.SortMode
import com.corefiles.app.data.StorageStats
import com.corefiles.app.ui.components.ArchiveInspectorDialog
import com.corefiles.app.ui.components.FileGridCard
import com.corefiles.app.ui.components.FileRowCard
import com.corefiles.app.ui.components.ImagePreviewDialog
import com.corefiles.app.ui.components.TextInputDialog
import com.corefiles.app.ui.components.TextPreviewDialog
import com.corefiles.app.ui.screens.HomeDashboardScreen
import com.corefiles.app.ui.screens.ToolsHubScreen
import com.corefiles.app.ui.theme.CoreColors
import com.corefiles.app.ui.theme.CoreFilesTheme
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

private enum class AppTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    FILES("Files", Icons.Rounded.Folder),
    TOOLS("Tools", Icons.Rounded.Build)
}

class MainActivity : ComponentActivity() {
    private val hasPermissionState = mutableStateOf(false)

    private val legacyPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { hasPermissionState.value = checkStoragePermission() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hasPermissionState.value = checkStoragePermission()

        setContent {
            CoreFilesTheme {
                val hasPerm by hasPermissionState
                if (hasPerm) {
                    CoreFilesApp()
                } else {
                    PermissionOnboardingScreen(onGrant = { requestStoragePermission() })
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hasPermissionState.value = checkStoragePermission()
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
        modifier = Modifier
            .fillMaxSize()
            .background(CoreColors.Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(CoreColors.TerracottaSoft)
                .border(1.dp, CoreColors.Terracotta.copy(alpha = 0.45f), RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = CoreColors.Terracotta, modifier = Modifier.size(38.dp))
        }
        Spacer(Modifier.height(22.dp))
        Text("CoreFiles", style = MaterialTheme.typography.headlineSmall.copy(fontSize = 28.sp))
        Spacer(Modifier.height(6.dp))
        Text(
            "ALL-IN-ONE · VAULT · CLEANER · ARCHIVES",
            style = MaterialTheme.typography.labelSmall.copy(color = CoreColors.Terracotta, letterSpacing = 1.4.sp)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            "Grant All Files Access to use the dashboard, smart categories, archive engine, cleaner, trash, and secure vault.",
            style = MaterialTheme.typography.bodyMedium.copy(color = CoreColors.TextSecondary)
        )
        Spacer(Modifier.height(26.dp))
        Button(
            onClick = onGrant,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CoreColors.Terracotta, contentColor = Color(0xFF141210)),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text("Grant Storage Access", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }
    }
}

private val TEXT_EXTENSIONS = setOf(
    "txt", "md", "log", "json", "xml", "yaml", "yml", "ini", "conf", "env", "toml",
    "sh", "py", "kt", "java", "js", "ts", "tsx", "jsx", "css", "html", "sql", "c", "cpp", "rs", "go", "csv"
)
private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "bmp", "gif")
private val ARCHIVE_EXTENSIONS = setOf("zip", "jar", "apk", "gz")

@Composable
private fun CoreFilesApp() {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val rootDir = remember { FileRepository.rootDir }
    var activeTab by remember { mutableStateOf(AppTab.HOME) }
    var activeCategory by remember { mutableStateOf<FileCategory?>(null) }
    var activeTool by remember { mutableStateOf<String?>(null) }

    var homeSnapshot by remember {
        mutableStateOf(HomeSnapshot(StorageStats(0L, 0L, 0L), emptyList(), emptyList(), emptyMap()))
    }
    var cleanupReport by remember { mutableStateOf<CleanupReport?>(null) }
    var trashItems by remember { mutableStateOf<List<FileItem>>(emptyList()) }
    var vaultItems by remember { mutableStateOf<List<FileItem>>(emptyList()) }
    var vaultUnlocked by remember { mutableStateOf(false) }
    var showVaultPinDialog by remember { mutableStateOf(false) }

    var currentDir by remember { mutableStateOf(rootDir) }
    var items by remember { mutableStateOf<List<FileItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    var sortMode by remember { mutableStateOf(SortMode.NAME) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showHidden by remember { mutableStateOf(false) }
    var isGrid by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    var selectedPaths by remember { mutableStateOf<Set<String>>(emptySet()) }
    var clipboardFiles by remember { mutableStateOf<List<File>>(emptyList()) }
    var clipboardMove by remember { mutableStateOf(false) }

    var showNewFolderDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<FileItem?>(null) }
    var showZipDialog by remember { mutableStateOf(false) }
    var inspectArchive by remember { mutableStateOf<FileItem?>(null) }
    var archiveEntries by remember { mutableStateOf<List<ArchiveEntryInfo>>(emptyList()) }
    var previewText by remember { mutableStateOf<Pair<String, String>?>(null) }
    var previewImage by remember { mutableStateOf<File?>(null) }

    fun refreshAll() {
        scope.launch {
            isLoading = true
            homeSnapshot = AioRepository.scanHome()
            trashItems = AioRepository.listTrash(context)
            if (vaultUnlocked) vaultItems = AioRepository.listVault(context)
            items = if (activeCategory != null) {
                homeSnapshot.allCategorized[activeCategory].orEmpty()
            } else {
                FileRepository.listDirectory(currentDir, sortMode, showHidden)
            }
            isLoading = false
        }
    }

    LaunchedEffect(Unit) { refreshAll() }
    LaunchedEffect(currentDir, sortMode, showHidden, activeCategory) {
        isLoading = true
        items = if (activeCategory != null) {
            homeSnapshot.allCategorized[activeCategory].orEmpty()
        } else {
            FileRepository.listDirectory(currentDir, sortMode, showHidden)
        }
        isLoading = false
    }

    val isAtRoot = currentDir.absolutePath == rootDir.absolutePath
    BackHandler(enabled = selectedPaths.isNotEmpty() || showSearch || activeCategory != null || activeTab != AppTab.HOME || !isAtRoot) {
        when {
            selectedPaths.isNotEmpty() -> selectedPaths = emptySet()
            showSearch -> { showSearch = false; searchQuery = "" }
            activeTab == AppTab.FILES && activeCategory != null -> {
                activeCategory = null
                activeTab = AppTab.HOME
            }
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
                    scope.launch {
                        FileRepository.listZipEntries(item.file).onSuccess { archiveEntries = it }
                    }
                }
            }
            item.extension in IMAGE_EXTENSIONS -> previewImage = item.file
            item.extension in TEXT_EXTENSIONS -> {
                scope.launch {
                    FileRepository.readTextPreview(item.file)
                        .onSuccess { previewText = item.name to it }
                        .onFailure { snackbarHostState.showSnackbar("Preview failed: ${it.message}") }
                }
            }
            else -> {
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

    fun toggleSelect(item: FileItem) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        selectedPaths = if (item.path in selectedPaths) selectedPaths - item.path else selectedPaths + item.path
    }

    Scaffold(
        containerColor = CoreColors.Bg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (activeTab == AppTab.FILES && activeCategory == null && selectedPaths.isEmpty()) {
                FloatingActionButton(
                    onClick = { showNewFolderDialog = true },
                    containerColor = CoreColors.Terracotta,
                    contentColor = Color(0xFF141210),
                    shape = CircleShape,
                    modifier = Modifier.padding(bottom = 72.dp)
                ) {
                    Icon(Icons.Rounded.CreateNewFolder, contentDescription = "New Folder")
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "mainTab",
                modifier = Modifier.fillMaxSize()
            ) { tab ->
                when (tab) {
                    AppTab.HOME -> {
                        HomeDashboardScreen(
                            snapshot = homeSnapshot,
                            onOpenSearch = {
                                activeCategory = null
                                activeTab = AppTab.FILES
                                showSearch = true
                            },
                            onOpenBrowse = { sub ->
                                activeCategory = null
                                val target = if (sub.isEmpty()) rootDir else File(rootDir, sub)
                                currentDir = if (target.exists()) target else rootDir
                                activeTab = AppTab.FILES
                            },
                            onOpenCategory = { cat ->
                                activeCategory = cat
                                activeTab = AppTab.FILES
                            },
                            onOpenRecentFile = { item -> openItem(item) },
                            onOpenTool = { tool ->
                                activeTool = tool
                                activeTab = AppTab.TOOLS
                                if (tool == "cleanup") {
                                    scope.launch { cleanupReport = AioRepository.scanCleanup() }
                                } else if (tool == "vault" && !vaultUnlocked) {
                                    showVaultPinDialog = true
                                }
                            }
                        )
                    }

                    AppTab.FILES -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Top Bar
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!isAtRoot || activeCategory != null) {
                                    IconButton(onClick = {
                                        if (activeCategory != null) {
                                            activeCategory = null
                                            activeTab = AppTab.HOME
                                        } else {
                                            currentDir.parentFile?.let { currentDir = it }
                                        }
                                    }) {
                                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = CoreColors.TextPrimary)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activeCategory?.label ?: if (isAtRoot) "Storage" else currentDir.name,
                                        style = MaterialTheme.typography.headlineSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${visibleItems.size} items · ${sortMode.label}",
                                        style = MaterialTheme.typography.labelSmall.copy(color = CoreColors.TextSecondary)
                                    )
                                }
                                IconButton(onClick = { showSearch = !showSearch; if (!showSearch) searchQuery = "" }) {
                                    Icon(if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search, contentDescription = "Search", tint = CoreColors.TextPrimary)
                                }
                                IconButton(onClick = { isGrid = !isGrid }) {
                                    Icon(if (isGrid) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView, contentDescription = "View", tint = CoreColors.TextPrimary)
                                }
                                Box {
                                    IconButton(onClick = { showSortMenu = true }) {
                                        Icon(Icons.Rounded.Sort, contentDescription = "Sort", tint = CoreColors.TextPrimary)
                                    }
                                    DropdownMenu(
                                        expanded = showSortMenu,
                                        onDismissRequest = { showSortMenu = false },
                                        containerColor = CoreColors.SurfaceElevated
                                    ) {
                                        SortMode.entries.forEach { mode ->
                                            DropdownMenuItem(
                                                text = { Text(mode.label, color = if (mode == sortMode) CoreColors.Terracotta else CoreColors.TextPrimary) },
                                                onClick = { sortMode = mode; showSortMenu = false }
                                            )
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

                            AnimatedVisibility(visible = showSearch) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = { Text("Filter items…", color = CoreColors.TextMuted) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = CoreColors.Terracotta,
                                        unfocusedBorderColor = CoreColors.Border,
                                        focusedContainerColor = CoreColors.Surface,
                                        unfocusedContainerColor = CoreColors.Surface
                                    ),
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                                )
                            }

                            if (activeCategory == null) {
                                BreadcrumbRow(rootDir = rootDir, currentDir = currentDir, onJump = { currentDir = it })
                            }

                            if (isLoading) {
                                LinearProgressIndicator(
                                    color = CoreColors.Terracotta,
                                    trackColor = Color.Transparent,
                                    modifier = Modifier.fillMaxWidth().height(2.dp)
                                )
                            }

                            if (visibleItems.isEmpty() && !isLoading) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(32.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = CoreColors.TextMuted, modifier = Modifier.size(48.dp))
                                    Spacer(Modifier.height(10.dp))
                                    Text("No files here", style = MaterialTheme.typography.titleMedium.copy(color = CoreColors.TextSecondary))
                                }
                            } else if (isGrid) {
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(148.dp),
                                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 112.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    gridItems(visibleItems, key = { it.path }) { item ->
                                        FileGridCard(item = item, selected = item.path in selectedPaths, onClick = { openItem(item) }, onLongClick = { toggleSelect(item) })
                                    }
                                }
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 112.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(visibleItems, key = { it.path }) { item ->
                                        FileRowCard(
                                            item = item,
                                            selected = item.path in selectedPaths,
                                            onClick = { openItem(item) },
                                            onLongClick = { toggleSelect(item) },
                                            modifier = Modifier.animateItem()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AppTab.TOOLS -> {
                        ToolsHubScreen(
                            trashCount = trashItems.size,
                            vaultUnlocked = vaultUnlocked,
                            cleanupReport = cleanupReport,
                            trashItems = trashItems,
                            vaultItems = vaultItems,
                            activeTool = activeTool,
                            onSelectTool = { activeTool = it },
                            onRunCleanupScan = {
                                scope.launch { cleanupReport = AioRepository.scanCleanup() }
                            },
                            onCleanJunk = {
                                val report = cleanupReport ?: return@ToolsHubScreen
                                scope.launch {
                                    val files = report.junkFiles.map { it.file } + report.emptyFolders
                                    FileRepository.deleteFiles(files)
                                        .onSuccess { snackbarHostState.showSnackbar("Cleaned $it item(s)") }
                                    cleanupReport = AioRepository.scanCleanup()
                                    refreshAll()
                                }
                            },
                            onEmptyTrash = {
                                scope.launch {
                                    AioRepository.emptyTrash(context)
                                        .onSuccess { snackbarHostState.showSnackbar("Emptied $it item(s)") }
                                    refreshAll()
                                }
                            },
                            onRestoreTrash = { item ->
                                scope.launch {
                                    AioRepository.restoreFromTrash(item.file)
                                        .onSuccess { snackbarHostState.showSnackbar("Restored to Download/${it.name}") }
                                    refreshAll()
                                }
                            },
                            onUnlockVault = { showVaultPinDialog = true },
                            onOpenArchiveBrowse = {
                                activeCategory = FileCategory.ARCHIVES
                                activeTab = AppTab.FILES
                            }
                        )
                    }
                }
            }

            // Floating Multi-Select Action Bar
            AnimatedVisibility(
                visible = selectedPaths.isNotEmpty(),
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 84.dp, start = 12.dp, end = 12.dp)
            ) {
                val selectedItems = items.filter { it.path in selectedPaths }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .background(CoreColors.SurfaceElevated)
                        .border(1.dp, CoreColors.BorderStrong, RoundedCornerShape(22.dp))
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        "${selectedItems.size}",
                        style = MaterialTheme.typography.titleMedium.copy(color = CoreColors.Terracotta, fontFamily = FontFamily.Monospace),
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                    ActionIcon(Icons.Rounded.ContentCopy, "Copy") {
                        clipboardFiles = selectedItems.map { it.file }
                        clipboardMove = false
                        selectedPaths = emptySet()
                    }
                    ActionIcon(Icons.Rounded.DriveFileMove, "Move") {
                        clipboardFiles = selectedItems.map { it.file }
                        clipboardMove = true
                        selectedPaths = emptySet()
                    }
                    if (selectedItems.size == 1) {
                        ActionIcon(Icons.Rounded.DriveFileRenameOutline, "Rename") { renameTarget = selectedItems.first() }
                    }
                    ActionIcon(Icons.Rounded.FolderZip, "Zip") { showZipDialog = true }
                    ActionIcon(Icons.Rounded.Lock, "Vault", tint = CoreColors.Steel) {
                        scope.launch {
                            AioRepository.lockIntoVault(context, selectedItems.map { it.file })
                                .onSuccess { snackbarHostState.showSnackbar("Locked $it file(s) in Vault") }
                            selectedPaths = emptySet()
                            refreshAll()
                        }
                    }
                    ActionIcon(Icons.Rounded.Share, "Share") {
                        val first = selectedItems.firstOrNull()?.file
                        if (first != null && first.isFile) {
                            try {
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", first)
                                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                                    type = "*/*"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }, "Share"))
                            } catch (_: Exception) {}
                        }
                    }
                    ActionIcon(Icons.Rounded.Delete, "Trash", tint = CoreColors.Danger) {
                        scope.launch {
                            AioRepository.moveToTrash(context, selectedItems.map { it.file })
                                .onSuccess { snackbarHostState.showSnackbar("Moved $it item(s) to Trash") }
                                .onFailure { snackbarHostState.showSnackbar("Failed: ${it.message}") }
                            selectedPaths = emptySet()
                            refreshAll()
                        }
                    }
                    ActionIcon(Icons.Rounded.Close, "Cancel") { selectedPaths = emptySet() }
                }
            }

            // Paste Pill
            AnimatedVisibility(
                visible = clipboardFiles.isNotEmpty() && selectedPaths.isEmpty() && activeTab == AppTab.FILES,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 84.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(CoreColors.SurfaceElevated)
                        .border(1.dp, CoreColors.Terracotta.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("${if (clipboardMove) "Move" else "Copy"} ${clipboardFiles.size}", style = MaterialTheme.typography.labelMedium.copy(color = CoreColors.TextPrimary))
                    Button(
                        onClick = {
                            scope.launch {
                                FileRepository.copyOrMove(clipboardFiles, currentDir, clipboardMove)
                                    .onSuccess { snackbarHostState.showSnackbar("${if (clipboardMove) "Moved" else "Copied"} $it item(s)") }
                                clipboardFiles = emptyList()
                                refreshAll()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CoreColors.Terracotta, contentColor = Color(0xFF141210)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Paste", fontSize = 12.sp)
                    }
                    IconButton(onClick = { clipboardFiles = emptyList() }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = CoreColors.TextSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Floating Bottom Navigation Pill
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color(0xEE14161C))
                    .border(1.dp, CoreColors.BorderStrong, RoundedCornerShape(26.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (selected) CoreColors.TerracottaSoft else Color.Transparent)
                            .clickable { activeTab = tab }
                            .padding(horizontal = 18.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) CoreColors.Terracotta else CoreColors.TextSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            tab.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (selected) CoreColors.TextPrimary else CoreColors.TextSecondary,
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                fontSize = 12.5.sp
                            )
                        )
                    }
                }
            }
        }
    }

    // Dialogs
    if (showVaultPinDialog) {
        val hasPin = AioRepository.hasVaultPin(context)
        TextInputDialog(
            title = if (hasPin) "Unlock Vault" else "Set Vault PIN",
            label = if (hasPin) "Enter PIN" else "Create a PIN",
            initialValue = "",
            confirmLabel = if (hasPin) "Unlock" else "Save",
            onDismiss = { showVaultPinDialog = false },
            onConfirm = { pin ->
                showVaultPinDialog = false
                if (!hasPin) {
                    AioRepository.setVaultPin(context, pin)
                    vaultUnlocked = true
                    activeTool = "vault"
                    activeTab = AppTab.TOOLS
                    scope.launch {
                        vaultItems = AioRepository.listVault(context)
                        snackbarHostState.showSnackbar("Vault PIN set & unlocked")
                    }
                } else if (AioRepository.verifyVaultPin(context, pin)) {
                    vaultUnlocked = true
                    activeTool = "vault"
                    activeTab = AppTab.TOOLS
                    scope.launch { vaultItems = AioRepository.listVault(context) }
                } else {
                    scope.launch { snackbarHostState.showSnackbar("Incorrect PIN") }
                }
            }
        )
    }

    if (showNewFolderDialog) {
        TextInputDialog(
            title = "New Folder",
            label = "Folder name",
            initialValue = "",
            confirmLabel = "Create",
            onDismiss = { showNewFolderDialog = false },
            onConfirm = { name ->
                showNewFolderDialog = false
                scope.launch {
                    FileRepository.createFolder(currentDir, name)
                        .onSuccess { snackbarHostState.showSnackbar("Created $name") }
                        .onFailure { snackbarHostState.showSnackbar("Error: ${it.message}") }
                    refreshAll()
                }
            }
        )
    }

    renameTarget?.let { target ->
        TextInputDialog(
            title = "Rename",
            label = "New name",
            initialValue = target.name,
            confirmLabel = "Save",
            onDismiss = { renameTarget = null },
            onConfirm = { newName ->
                renameTarget = null
                selectedPaths = emptySet()
                scope.launch {
                    FileRepository.renameFile(target.file, newName)
                        .onSuccess { snackbarHostState.showSnackbar("Renamed to $newName") }
                        .onFailure { snackbarHostState.showSnackbar("Error: ${it.message}") }
                    refreshAll()
                }
            }
        )
    }

    if (showZipDialog) {
        val selectedFiles = items.filter { it.path in selectedPaths }.map { it.file }
        TextInputDialog(
            title = "Create ZIP Archive",
            label = "Archive name",
            initialValue = "archive.zip",
            confirmLabel = "Compress",
            onDismiss = { showZipDialog = false },
            onConfirm = { name ->
                showZipDialog = false
                val zipName = if (name.lowercase(Locale.ROOT).endsWith(".zip")) name else "$name.zip"
                scope.launch {
                    FileRepository.createZip(selectedFiles, File(currentDir, zipName))
                        .onSuccess {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            snackbarHostState.showSnackbar("Created $zipName")
                        }
                        .onFailure { snackbarHostState.showSnackbar("ZIP error: ${it.message}") }
                    selectedPaths = emptySet()
                    refreshAll()
                }
            }
        )
    }

    inspectArchive?.let { arch ->
        ArchiveInspectorDialog(
            archiveName = arch.name,
            entries = archiveEntries,
            onDismiss = { inspectArchive = null },
            onExtract = {
                inspectArchive = null
                val destName = arch.name.substringBeforeLast(".").ifBlank { "extracted" }
                scope.launch {
                    FileRepository.extractArchive(arch.file, File(currentDir, destName))
                        .onSuccess {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            snackbarHostState.showSnackbar("Extracted $it file(s) to $destName/")
                        }
                        .onFailure { snackbarHostState.showSnackbar("Extract failed: ${it.message}") }
                    refreshAll()
                }
            }
        )
    }

    previewText?.let { (name, content) -> TextPreviewDialog(fileName = name, content = content, onDismiss = { previewText = null }) }
    previewImage?.let { img -> ImagePreviewDialog(file = img, onDismiss = { previewImage = null }) }
}

@Composable
private fun ActionIcon(icon: ImageVector, contentDescription: String, tint: Color = CoreColors.TextPrimary, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(38.dp)) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun BreadcrumbRow(rootDir: File, currentDir: File, onJump: (File) -> Unit) {
    val segments = remember(currentDir.absolutePath) {
        val list = mutableListOf<Pair<String, File>>()
        val rel = currentDir.absolutePath.removePrefix(rootDir.absolutePath).trimStart(/)
        list.add("Storage" to rootDir)
        if (rel.isNotEmpty()) {
            var acc = rootDir
            for (part in rel.split(/)) {
                acc = File(acc, part)
                list.add(part to acc)
            }
        }
        list
    }
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        segments.forEachIndexed { idx, (label, file) ->
            val isLast = idx == segments.lastIndex
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = if (isLast) CoreColors.Terracotta else CoreColors.TextSecondary,
                    fontWeight = if (isLast) FontWeight.SemiBold else FontWeight.Normal
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isLast) CoreColors.TerracottaSoft else Color.Transparent)
                    .clickable { onJump(file) }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
            if (!isLast) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = CoreColors.TextMuted, modifier = Modifier.size(14.dp))
            }
        }
    }
}
