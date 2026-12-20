package com.corefiles.app.data

import android.os.Environment
import android.os.StatFs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.Deflater
import java.util.zip.GZIPInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlin.math.log10
import kotlin.math.pow

enum class SortMode(val label: String) {
    NAME("Name"),
    SIZE("Size"),
    DATE("Date"),
    TYPE("Type")
}

data class FileItem(
    val file: File,
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val childCount: Int,
    val lastModified: Long,
    val extension: String
)

data class StorageStats(
    val totalBytes: Long,
    val usedBytes: Long,
    val freeBytes: Long
) {
    val usedFraction: Float
        get() = if (totalBytes > 0) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

data class ArchiveEntryInfo(
    val name: String,
    val size: Long,
    val isDirectory: Boolean
)

object FileRepository {

    val rootDir: File
        get() = Environment.getExternalStorageDirectory()

    fun getStorageStats(): StorageStats {
        return try {
            val stat = StatFs(rootDir.absolutePath)
            val total = stat.totalBytes
            val free = stat.availableBytes
            StorageStats(totalBytes = total, usedBytes = (total - free).coerceAtLeast(0L), freeBytes = free)
        } catch (_: Exception) {
            StorageStats(0L, 0L, 0L)
        }
    }

    suspend fun listDirectory(
        dir: File,
        sortMode: SortMode,
        showHidden: Boolean
    ): List<FileItem> = withContext(Dispatchers.IO) {
        val raw = dir.listFiles()?.toList().orEmpty()
        val filtered = raw.filter { showHidden || !it.name.startsWith(".") }
        val items = filtered.map { f ->
            FileItem(
                file = f,
                name = f.name,
                path = f.absolutePath,
                isDirectory = f.isDirectory,
                sizeBytes = if (f.isFile) f.length() else 0L,
                childCount = if (f.isDirectory) f.list()?.size ?: 0 else 0,
                lastModified = f.lastModified(),
                extension = f.extension.lowercase(Locale.ROOT)
            )
        }
        items.sortedWith(
            compareByDescending<FileItem> { it.isDirectory }.then(
                when (sortMode) {
                    SortMode.NAME -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
                    SortMode.SIZE -> compareByDescending { it.sizeBytes }
                    SortMode.DATE -> compareByDescending { it.lastModified }
                    SortMode.TYPE -> compareBy<FileItem> { it.extension }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
                }
            )
        )
    }

    suspend fun createFolder(parent: File, name: String): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val target = File(parent, name.trim())
            if (target.exists()) error("Already exists")
            if (!target.mkdirs()) error("Could not create folder")
            target
        }
    }

    suspend fun renameFile(file: File, newName: String): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val target = File(file.parentFile, newName.trim())
            if (target.exists()) error("Name already taken")
            if (!file.renameTo(target)) error("Rename failed")
            target
        }
    }

    suspend fun deleteFiles(files: List<File>): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            var count = 0
            for (f in files) {
                val ok = if (f.isDirectory) f.deleteRecursively() else f.delete()
                if (ok) count++
            }
            count
        }
    }

    private fun fastCopyFile(src: File, dst: File) {
        dst.parentFile?.mkdirs()
        if (NativeCore.isLoaded && NativeCore.fastCopy(src.absolutePath, dst.absolutePath)) return
        FileInputStream(src).channel.use { inCh ->
            FileOutputStream(dst).channel.use { outCh ->
                var pos = 0L
                val size = inCh.size()
                while (pos < size) {
                    val transferred = inCh.transferTo(pos, (size - pos).coerceAtMost(8L * 1024L * 1024L), outCh)
                    if (transferred <= 0L) break
                    pos += transferred
                }
            }
        }
    }

    private fun fastCopyRecursive(src: File, dst: File) {
        if (src.isDirectory) {
            dst.mkdirs()
            src.listFiles()?.forEach { child ->
                fastCopyRecursive(child, File(dst, child.name))
            }
        } else {
            fastCopyFile(src, dst)
        }
    }

    suspend fun copyOrMove(sources: List<File>, destDir: File, move: Boolean): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                var count = 0
                for (src in sources) {
                    if (src.parentFile?.absolutePath == destDir.absolutePath && move) continue
                    val target = uniqueTarget(destDir, src.name)
                    if (move && src.renameTo(target)) {
                        count++
                        continue
                    }
                    if (src.isDirectory) {
                        fastCopyRecursive(src, target)
                        if (move) src.deleteRecursively()
                    } else {
                        fastCopyFile(src, target)
                        if (move) src.delete()
                    }
                    count++
                }
                count
            }
        }

    suspend fun createZip(sources: List<File>, destZip: File): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                ZipOutputStream(BufferedOutputStream(FileOutputStream(destZip), 65536)).apply { setLevel(Deflater.BEST_SPEED) }.use { zos ->
                    for (src in sources) {
                        addToZip(zos, src, src.name)
                    }
                }
                destZip
            }
        }

    private fun addToZip(zos: ZipOutputStream, file: File, entryName: String) {
        if (file.isDirectory) {
            val children = file.listFiles().orEmpty()
            if (children.isEmpty()) {
                zos.putNextEntry(ZipEntry("$entryName/"))
                zos.closeEntry()
            } else {
                for (child in children) {
                    addToZip(zos, child, "$entryName/${child.name}")
                }
            }
        } else {
            zos.putNextEntry(ZipEntry(entryName))
            BufferedInputStream(FileInputStream(file), 65536).use { it.copyTo(zos, 65536) }
            zos.closeEntry()
        }
    }

    suspend fun listZipEntries(zipFile: File): Result<List<ArchiveEntryInfo>> =
        withContext(Dispatchers.IO) {
            runCatching {
                ZipFile(zipFile).use { zf ->
                    zf.entries().asSequence()
                        .take(300)
                        .map { ArchiveEntryInfo(it.name, it.size.coerceAtLeast(0L), it.isDirectory) }
                        .toList()
                }
            }
        }

    suspend fun extractArchive(archive: File, destDir: File): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                destDir.mkdirs()
                val canonicalDest = destDir.canonicalPath + File.separator
                val ext = archive.extension.lowercase(Locale.ROOT)
                var extracted = 0
                if (ext == "zip" || ext == "jar" || ext == "apk") {
                    ZipFile(archive).use { zf ->
                        val entries = zf.entries()
                        while (entries.hasMoreElements()) {
                            val entry = entries.nextElement()
                            val outFile = File(destDir, entry.name)
                            if (!outFile.canonicalPath.startsWith(canonicalDest)) {
                                error("Blocked unsafe archive path: ${entry.name}")
                            }
                            if (entry.isDirectory) {
                                outFile.mkdirs()
                            } else {
                                outFile.parentFile?.mkdirs()
                                zf.getInputStream(entry).use { input ->
                                    BufferedOutputStream(FileOutputStream(outFile), 65536).use { output ->
                                        input.copyTo(output, 65536)
                                    }
                                }
                                extracted++
                            }
                        }
                    }
                } else if (ext == "gz") {
                    val outName = archive.name.removeSuffix(".gz").ifBlank { "extracted" }
                    val outFile = File(destDir, outName)
                    GZIPInputStream(BufferedInputStream(FileInputStream(archive))).use { input ->
                        BufferedOutputStream(FileOutputStream(outFile), 65536).use { output ->
                            input.copyTo(output, 65536)
                        }
                    }
                    extracted = 1
                } else {
                    error("Unsupported archive type: .$ext")
                }
                extracted
            }
        }

    suspend fun readTextPreview(file: File, maxBytes: Int = 65536): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val len = file.length().coerceAtMost(maxBytes.toLong()).toInt()
                val buf = ByteArray(len)
                FileInputStream(file).use { it.read(buf) }
                val text = String(buf, Charsets.UTF_8)
                if (file.length() > maxBytes) "$text\n\n… [truncated at 64 KB]" else text
            }
        }

    private fun uniqueTarget(dir: File, name: String): File {
        var candidate = File(dir, name)
        if (!candidate.exists()) return candidate
        val dot = name.lastIndexOf(".")
        val base = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var i = 1
        while (candidate.exists()) {
            candidate = File(dir, "$base ($i)$ext")
            i++
        }
        return candidate
    }

    fun formatSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val idx = (log10(bytes.toDouble()) / log10(1024.0)).toInt().coerceIn(0, units.lastIndex)
        return String.format(Locale.US, if (idx == 0) "%.0f %s" else "%.1f %s", bytes / 1024.0.pow(idx), units[idx])
    }

    fun formatDate(ms: Long): String =
        SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(ms))
}
