package com.corefiles.app.data

import android.content.Context
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

enum class FileCategory(val label: String, val extensions: Set<String>) {
    IMAGES("Images", setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "heif", "avif", "dng", "bmp", "svg")),
    VIDEOS("Videos", setOf("mp4", "mkv", "mov", "webm", "avi", "3gp", "flv", "wmv", "m4v", "ts")),
    AUDIO("Audio", setOf("mp3", "flac", "wav", "ogg", "m4a", "aac", "opus", "wma", "amr")),
    DOCUMENTS("Documents", setOf("pdf", "doc", "docx", "txt", "md", "xls", "xlsx", "csv", "ppt", "pptx", "json", "xml", "log", "rtf", "odt", "yaml", "yml", "ini", "conf", "env", "toml", "sh", "py", "kt", "java", "js", "ts", "html", "css", "sql")),
    ARCHIVES("Archives", setOf("zip", "rar", "7z", "tar", "gz", "xz", "bz2", "jar", "zst")),
    APKS("APKs", setOf("apk", "xapk", "apks", "apkm"))
}

data class CategorySummary(val category: FileCategory, val count: Int, val totalBytes: Long)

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
    private const val LARGE_THRESHOLD = 50L * 1024L * 1024L

    fun getTrashDir(context: Context): File =
        File(context.filesDir, ".corefiles_trash").apply { mkdirs() }

    private fun classifyExtension(ext: String): FileCategory? {
        for (cat in FileCategory.entries) {
            if (ext in cat.extensions) return cat
        }
        return null
    }

    private fun queryMediaStoreAll(
        context: Context,
        seenPaths: HashSet<String>,
        recent: ArrayList<FileItem>,
        buckets: Map<FileCategory, ArrayList<FileItem>>
    ) {
        val projection = arrayOf(
            MediaStore.Files.FileColumns.DATA,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.Files.FileColumns.DATE_MODIFIED,
            MediaStore.Files.FileColumns.MIME_TYPE
        )
        val uris = listOf(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            MediaStore.Files.getContentUri("external")
        )

        for (uri in uris) {
            try {
                context.contentResolver.query(
                    uri,
                    projection,
                    null,
                    null,
                    "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"
                )?.use { cursor ->
                    val dataIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA)
                    val nameIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns.SIZE)
                    val dateIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATE_MODIFIED)
                    val mimeIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns.MIME_TYPE)

                    while (cursor.moveToNext()) {
                        val path = if (dataIdx >= 0) cursor.getString(dataIdx) else null
                        if (path.isNullOrBlank()) continue
                        if (!seenPaths.add(path)) continue

                        val f = File(path)
                        if (!f.exists() || f.isDirectory) continue

                        val name = (if (nameIdx >= 0) cursor.getString(nameIdx) else null)?.takeIf { it.isNotBlank() } ?: f.name
                        if (name.startsWith(".")) continue

                        val size = (if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L).let { if (it > 0L) it else f.length() }
                        val modSec = if (dateIdx >= 0) cursor.getLong(dateIdx) else 0L
                        val modMs = if (modSec > 0L) modSec * 1000L else f.lastModified()
                        val ext = f.extension.lowercase(Locale.ROOT)
                        val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx).orEmpty().lowercase(Locale.ROOT) else ""

                        val category = classifyExtension(ext) ?: when {
                            mime.startsWith("image/") -> FileCategory.IMAGES
                            mime.startsWith("video/") -> FileCategory.VIDEOS
                            mime.startsWith("audio/") -> FileCategory.AUDIO
                            mime == "application/pdf" || mime.startsWith("text/") -> FileCategory.DOCUMENTS
                            mime == "application/vnd.android.package-archive" -> FileCategory.APKS
                            mime.contains("zip") || mime.contains("rar") || mime.contains("7z") || mime.contains("tar") || mime.contains("gzip") -> FileCategory.ARCHIVES
                            else -> null
                        }

                        val item = FileItem(f, name, path, false, size, 0, modMs, ext)
                        recent.add(item)
                        if (category != null) {
                            buckets[category]?.add(item)
                        }
                    }
                }
            } catch (_: Exception) {
                // Continue with remaining URIs and filesystem fallback
            }
        }
    }

    suspend fun scanHome(context: Context): HomeSnapshot = withContext(Dispatchers.IO) {
        val root = FileRepository.rootDir
        val stats = FileRepository.getStorageStats()
        val seenPaths = HashSet<String>(4096)
        val recent = ArrayList<FileItem>(2048)
        val buckets = FileCategory.entries.associateWith { ArrayList<FileItem>(256) }

        // 1. Primary: Query Android MediaStore (fast, complete across DCIM, Pictures, Movies, Download, WhatsApp, etc.)
        queryMediaStoreAll(context, seenPaths, recent, buckets)

        // 2. Supplement: Deep filesystem walk including Android/media (skips restricted Android/data & Android/obb)
        var visited = 0
        val maxVisit = 20000
        fun walk(dir: File, depth: Int) {
            if (depth > 6 || visited >= maxVisit) return
            val abs = dir.absolutePath
            if (abs.endsWith("/Android/data") || abs.endsWith("/Android/obb")) return
            if (dir.name.startsWith(".") && depth > 0) return
            val children = dir.listFiles() ?: return
            for (f in children) {
                if (visited >= maxVisit) break
                if (f.name.startsWith(".")) continue
                visited++
                if (f.isDirectory) {
                    walk(f, depth + 1)
                } else {
                    val path = f.absolutePath
                    if (!seenPaths.add(path)) continue
                    val ext = f.extension.lowercase(Locale.ROOT)
                    val item = FileItem(f, f.name, path, false, f.length(), 0, f.lastModified(), ext)
                    recent.add(item)
                    val cat = classifyExtension(ext)
                    if (cat != null) buckets[cat]?.add(item)
                }
            }
        }

        walk(root, 0)

        HomeSnapshot(
            stats = stats,
            recentFiles = recent.sortedByDescending { it.lastModified }.take(16),
            categories = FileCategory.entries.map { cat ->
                val list = buckets[cat].orEmpty()
                CategorySummary(cat, list.size, list.sumOf { it.sizeBytes })
            },
            allCategorized = buckets.mapValues { e -> e.value.sortedByDescending { it.lastModified } }
        )
    }

    suspend fun scanCleanup(): CleanupReport = withContext(Dispatchers.IO) {
        val root = FileRepository.rootDir
        val junk = ArrayList<FileItem>()
        val large = ArrayList<FileItem>()
        val emptyDirs = ArrayList<File>()
        var visited = 0

        fun walk(dir: File, depth: Int) {
            if (depth > 6 || visited > 15000) return
            val abs = dir.absolutePath
            if (abs.endsWith("/Android/data") || abs.endsWith("/Android/obb")) return
            if (dir.name.startsWith(".") && depth > 0) return
            val children = dir.listFiles() ?: return
            if (depth > 0 && children.isEmpty()) {
                emptyDirs.add(dir)
                return
            }
            for (f in children) {
                if (visited++ > 15000) break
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
        CleanupReport(junk.sortedByDescending { it.sizeBytes }, large.sortedByDescending { it.sizeBytes }, emptyDirs)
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
                FileItem(f, f.name.substringAfter("_", f.name), f.absolutePath, f.isDirectory, if (f.isFile) f.length() else 0L, if (f.isDirectory) f.list()?.size ?: 0 else 0, f.lastModified(), f.extension.lowercase(Locale.ROOT))
            }
    }

    suspend fun restoreFromTrash(file: File): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val dest = File(File(FileRepository.rootDir, "Download").apply { mkdirs() }, file.name.substringAfter("_", file.name))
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
}
