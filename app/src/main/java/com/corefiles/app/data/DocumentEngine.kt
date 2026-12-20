package com.corefiles.app.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object ThumbnailCache {
    private val cache = LruCache<String, ImageBitmap>(40)

    fun get(path: String): ImageBitmap? = cache.get(path)

    fun loadOrDecode(path: String, sampleSize: Int = 8): ImageBitmap? {
        cache.get(path)?.let { return it }
        return try {
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeFile(path, opts)?.asImageBitmap()?.also {
                cache.put(path, it)
            }
        } catch (_: Exception) {
            null
        }
    }
}

object DocumentEngine {

    suspend fun getPdfPageCount(file: File): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer -> renderer.pageCount }
            }
        }
    }

    suspend fun renderPdfPage(file: File, pageIndex: Int, targetWidth: Int = 1080): Result<ImageBitmap> =
        withContext(Dispatchers.IO) {
            runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val idx = pageIndex.coerceIn(0, (renderer.pageCount - 1).coerceAtLeast(0))
                        renderer.openPage(idx).use { page ->
                            val scale = targetWidth.toFloat() / page.width.coerceAtLeast(1)
                            val w = targetWidth
                            val h = (page.height * scale).toInt().coerceAtLeast(1)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bmp.asImageBitmap()
                        }
                    }
                }
            }
        }

    suspend fun scanImageFileToPdf(imageFile: File, destDir: File): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                destDir.mkdirs()
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                val raw = BitmapFactory.decodeFile(imageFile.absolutePath, opts)
                    ?: error("Could not decode captured image")

                val enhanced = Bitmap.createBitmap(raw.width, raw.height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(enhanced)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                // Clean document contrast + subtle grayscale boost
                val contrast = 1.45f
                val brightness = -28f
                val cm = ColorMatrix().apply {
                    setSaturation(0.12f)
                    postConcat(
                        ColorMatrix(
                            floatArrayOf(
                                contrast, 0f, 0f, 0f, brightness,
                                0f, contrast, 0f, 0f, brightness,
                                0f, 0f, contrast, 0f, brightness,
                                0f, 0f, 0f, 1f, 0f
                            )
                        )
                    )
                }
                paint.colorFilter = ColorMatrixColorFilter(cm)
                canvas.drawBitmap(raw, 0f, 0f, paint)
                raw.recycle()

                val pdfFile = File(destDir, "Scan_${System.currentTimeMillis()}.pdf")
                val doc = PdfDocument()
                val pageInfo = PdfDocument.PageInfo.Builder(enhanced.width, enhanced.height, 1).create()
                val page = doc.startPage(pageInfo)
                page.canvas.drawBitmap(enhanced, 0f, 0f, null)
                doc.finishPage(page)
                FileOutputStream(pdfFile).use { doc.writeTo(it) }
                doc.close()
                enhanced.recycle()
                pdfFile
            }
        }
}
