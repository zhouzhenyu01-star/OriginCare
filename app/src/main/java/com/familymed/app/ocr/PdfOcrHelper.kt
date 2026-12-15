package com.familymed.app.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class PdfExtractedResult(
    val fileName: String,
    val pageCount: Int,
    val fullText: String,
    val firstPageBitmap: Bitmap?
)

object PdfOcrHelper {
    private const val MAX_OCR_PAGES = 25

    fun resolveDisplayName(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = c.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "PDF检查报告.pdf" } ?: "PDF检查报告.pdf"
    }

    fun isPdfUri(context: Context, uri: Uri): Boolean {
        val mime = context.contentResolver.getType(uri)?.lowercase().orEmpty()
        if (mime == "application/pdf") return true
        val name = resolveDisplayName(context, uri).lowercase()
        return name.endsWith(".pdf")
    }

    /**
     * Renders PDF pages locally using Android's built-in PdfRenderer and runs offline Chinese OCR
     * on each page (up to MAX_OCR_PAGES). Safe against OOM by recycling each page bitmap immediately.
     */
    suspend fun extractTextFromPdfUri(
        context: Context,
        uri: Uri,
        keepFirstPageBitmap: Boolean = false
    ): Result<PdfExtractedResult> = withContext(Dispatchers.IO) {
        runCatching {
            val tempFile = File(context.cacheDir, "tmp_ocr_${System.currentTimeMillis()}.pdf")
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    tempFile.outputStream().use { output -> input.copyTo(output) }
                } ?: error("无法读取选中的 PDF 文件")

                extractTextFromPdfFile(
                    file = tempFile,
                    displayName = resolveDisplayName(context, uri),
                    keepFirstPageBitmap = keepFirstPageBitmap
                )
            } finally {
                tempFile.delete()
            }
        }
    }

    suspend fun extractTextFromPdfFile(
        file: File,
        displayName: String = file.name,
        keepFirstPageBitmap: Boolean = false
    ): PdfExtractedResult = withContext(Dispatchers.IO) {
        val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                val totalPages = renderer.pageCount
                val pagesToProcess = totalPages.coerceAtMost(MAX_OCR_PAGES)
                val sb = StringBuilder()
                var firstPage: Bitmap? = null

                for (i in 0 until pagesToProcess) {
                    renderer.openPage(i).use { page ->
                        val targetWidth = 1400
                        val scale = (targetWidth.toFloat() / page.width.coerceAtLeast(1)).coerceIn(1f, 2.5f)
                        val w = (page.width * scale).toInt().coerceAtLeast(1)
                        val h = (page.height * scale).toInt().coerceAtLeast(1)

                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        Canvas(bmp).drawColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                        val pageText = OfflineOcrEngine.recognizeBitmap(bmp).getOrDefault("").trim()
                        if (pageText.isNotBlank()) {
                            sb.append("--- 第 ").append(i + 1).append(" 页 ---\n")
                            sb.append(pageText).append("\n\n")
                        }

                        if (i == 0 && keepFirstPageBitmap) {
                            firstPage = bmp
                        } else {
                            bmp.recycle()
                        }
                    }
                }

                PdfExtractedResult(
                    fileName = displayName,
                    pageCount = totalPages,
                    fullText = sb.toString().trim(),
                    firstPageBitmap = firstPage
                )
            }
        }
    }
}
