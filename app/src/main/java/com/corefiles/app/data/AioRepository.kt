package com.corefiles.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.Locale

enum class FileCategory(val label: String, val extensions: Set<String>) {
    IMAGES("Images", setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "bmp", "svg")),
    VIDEOS("Videos", setOf("mp4", "mkv", "mov", "webm", "avi", "3gp")),
    AUDIO("Audio", setOf("mp3", "flac", "wav", "ogg", "m4a", "aac", "opus")),
    DOCUMENTS("Documents", setOf("pdf", "doc", "docx", "txt", "md", "xls", "xlsx", "csv", "ppt", "pptx", "json", "xml", "log")),
    ARCHIVES("Archives", setOf("zip", "rar", "7z", "tar", "gz", "xz", "bz2")),
    APKS("APKs", setOf("apk", "xapk", "apks"))
}

data class CategorySummary(
    val category: FileCategory,
    val count: Int,
    val totalBytes: Long
)

data class HomeSnapshot(
    val stats: StorageStats,
    val recentFiles: List<FileItem>,
    val categories: List<CategorySummary>,
    val allCategorized: Map<FileCategory, List<FileItem>>
)

data class CleanupReport(
    val junkFiles: List<FileItem>,
    val largeFiles: List<FileItem>,
    val emptyFolders: List<File>
) {
    val junkBytes: Long get() = junkFiles.sumOf { it.sizeBytes }
    val largeBytes: Long get() = largeFiles.sumOf { it.sizeBytes }
}

object AioRepository {

    private val JUNK_EXTS = setOf("tmp", "temp", "cache", "bak", "old", "part")
    private const val LARGE_THRESHOLD = 50L * 1024L * 1024L // 50 MB

    fun getTrashDir(context: Context): File =
        File(context.filesDir, ".corefiles_trash").apply { mkdirs() }

    fun getVaultDir(context: Context): File =
        File(context.filesDir, ".corefiles_vault").apply { mkdirs() }

    fun hasVaultPin(context: Context): Boolean =
        context.getSharedPreferences("corefiles_vault", Context.MODE_PRIVATE)
            .getString("pin_hash", null) != null

    fun setVaultPin(context: Context, pin: String) {
        context.getSharedPreferences("corefiles_vault", Context.MODE_PRIVATE)
            .edit().putString("pin_hash", sha256(pin)).apply()
    }

    fun verifyVaultPin(context: Context, pin: String): Boolean {
        val stored = context.getSharedPreferences("corefiles_vault", Context.MODE_PRIVATE)
            .getString("pin_hash", null) ?: return false
        return stored == sha256(pin)
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    suspend fun scanHome(): HomeSnapshot = withContext(Dispatchers.IO) {
        val root = FileRepository.rootDir
        val stats = FileRepository.getStorageStats()
        val recent = mutableListOf<FileItem>()
        val buckets = FileCategory.entries.associateWith { mutableListOf<FileItem>() }
        var visited = 0
        val maxVisit = 2500

        fun walk(dir: File, depth: Int) {
            if (depth > 4 || visited >= maxVisit) return
            val name = dir.name
            if (name == "Android" && depth == 1) return
            if (name.startsWith(".") && depth > 0) return
            val children = dir.listFiles() ?: return
            for (f in children) {
                if (visited >= maxVisit) break
                if (f.name.startsWith(".")) continue
                visited++
                if (f.isDirectory) {
                    walk(f, depth + 1)
                } else {
                    val ext = f.extension.lowercase(Locale.ROOT)
                    val item = FileItem(
                        file = f,
                        name = f.name,
                        path = f.absolutePath,
                        isDirectory = false,
                        sizeBytes = f.length(),
                        childCount = 0,
                        lastModified = f.lastModified(),
                        extension = ext
                    )
                    recent.add(item)
                    for (cat in FileCategory.entries) {
                        if (ext in cat.extensions) {
                            buckets[cat]?.add(item)
                            break
                        }
                    }
                }
            }
        }

        walk(root, 0)

        val topRecent = recent.sortedByDescending { it.lastModified }.take(14)
        val summaries = FileCategory.entries.map { cat ->
            val list = buckets[cat].orEmpty()
            CategorySummary(cat, list.size, list.sumOf { it.sizeBytes })
        }
        HomeSnapshot(
            stats = stats,
            recentFiles = topRecent,
            categories = summaries,
            allCategorized = buckets.mapValues { e -> e.value.sortedByDescending { it.lastModified } }
        )
    }

    suspend fun scanCleanup(): CleanupReport = withContext(Dispatchers.IO) {
        val root = FileRepository.rootDir
        val junk = mutableListOf<FileItem>()
        val large = mutableListOf<FileItem>()
        val emptyDirs = mutableListOf<File>()
        var visited = 0

        fun walk(dir: File, depth: Int) {
            if (depth > 4 || visited > 2500) return
            if (dir.name == "Android" && depth == 1) return
            if (dir.name.startsWith(".") && depth > 0) return
            val children = dir.listFiles() ?: return
            if (depth > 0 && children.isEmpty()) {
                emptyDirs.add(dir)
                return
            }
            for (f in children) {
                if (visited++ > 2500) break
                if (f.name.startsWith(".")) continue
                if (f.isDirectory) {
                    walk(f, depth + 1)
                } else {
                    val ext = f.extension.lowercase(Locale.ROOT)
                    val sz = f.length()
                    val item = FileItem(f, f.name, f.absolutePath, false, sz, 0, f.lastModified(), ext)
                    if (ext in JUNK_EXTS || (sz == 0L && ext != "nomedia")) junk.add(item)
                    if (sz >= LARGE_THRESHOLD) large.add(item)
                }
            }
        }

        walk(root, 0)
        CleanupReport(
            junkFiles = junk.sortedByDescending { it.sizeBytes },
            largeFiles = large.sortedByDescending { it.sizeBytes },
            emptyFolders = emptyDirs
        )
    }

    suspend fun moveToTrash(context: Context, files: List<File>): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val trash = getTrashDir(context)
                var moved = 0
                for (f in files) {
                    val dest = File(trash, "${System.currentTimeMillis()}_${f.name}")
                    if (f.renameTo(dest)) {
                        moved++
                    } else {
                        if (f.isDirectory) {
                            f.copyRecursively(dest, overwrite = true)
                            f.deleteRecursively()
                        } else {
                            f.copyTo(dest, overwrite = true)
                            f.delete()
                        }
                        moved++
                    }
                }
                moved
            }
        }

    suspend fun listTrash(context: Context): List<FileItem> = withContext(Dispatchers.IO) {
        getTrashDir(context).listFiles().orEmpty()
            .sortedByDescending { it.lastModified() }
            .map { f ->
                FileItem(
                    file = f,
                    name = f.name.substringAfter("_", f.name),
                    path = f.absolutePath,
                    isDirectory = f.isDirectory,
                    sizeBytes = if (f.isFile) f.length() else 0L,
                    childCount = if (f.isDirectory) f.list()?.size ?: 0 else 0,
                    lastModified = f.lastModified(),
                    extension = f.extension.lowercase(Locale.ROOT)
                )
            }
    }

    suspend fun restoreFromTrash(file: File): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanName = file.name.substringAfter("_", file.name)
            val dest = File(File(FileRepository.rootDir, "Download").apply { mkdirs() }, cleanName)
            if (!file.renameTo(dest)) {
                file.copyTo(dest, overwrite = true)
                file.delete()
            }
            dest
        }
    }

    suspend fun emptyTrash(context: Context): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            var count = 0
            getTrashDir(context).listFiles().orEmpty().forEach {
                val ok = if (it.isDirectory) it.deleteRecursively() else it.delete()
                if (ok) count++
            }
            count
        }
    }

    suspend fun listVault(context: Context): List<FileItem> = withContext(Dispatchers.IO) {
        getVaultDir(context).listFiles().orEmpty()
            .sortedByDescending { it.lastModified() }
            .map { f ->
                FileItem(f, f.name, f.absolutePath, f.isDirectory, if (f.isFile) f.length() else 0L, 0, f.lastModified(), f.extension.lowercase(Locale.ROOT))
            }
    }

    suspend fun lockIntoVault(context: Context, files: List<File>): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val vault = getVaultDir(context)
                var count = 0
                for (f in files) {
                    if (f.isFile) {
                        val dest = File(vault, f.name)
                        if (!f.renameTo(dest)) {
                            f.copyTo(dest, overwrite = true)
                            f.delete()
                        }
                        count++
                    }
                }
                count
            }
        }
}
