package com.familymed.app.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class NormPoint(val x: Float, val y: Float)

enum class ScanFilterMode(val label: String) {
    ORIGINAL("原色拉平"),
    ENHANCED_COLOR("增亮去阴影"),
    DOCUMENT_BW("高清黑白")
}

/**
 * Zero-dependency offline document scanner engine:
 * - Automatic 4-corner paper detection (pure Kotlin Sobel + contrast contour heuristic)
 * - Exact orthographic perspective warp via Android native Skia Matrix.setPolyToPoly
 * - Fast shadow-removal color enhance & adaptive B/W document filter
 */
object DocumentScannerEngine {

    fun loadNormalizedBitmap(context: Context, uri: Uri, maxSide: Int = 2200): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        val origW = boundsOpts.outWidth
        val origH = boundsOpts.outHeight
        if (origW <= 0 || origH <= 0) return null

        var sampleSize = 1
        while (max(origW / sampleSize, origH / sampleSize) > maxSide) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val rawBitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return null

        val orientation = context.contentResolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            else -> return rawBitmap
        }

        val rotated = Bitmap.createBitmap(
            rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true
        )
        if (rotated != rawBitmap) {
            rawBitmap.recycle()
        }
        return rotated
    }

    /**
     * Detects 4 corners of a paper document in normalized [0..1] coordinates:
     * [Top-Left, Top-Right, Bottom-Right, Bottom-Left].
     */
    fun detectDocumentCorners(bitmap: Bitmap, @Suppress("UNUSED_PARAMETER") openCvReady: Boolean): List<NormPoint> {
        val fallback = listOf(
            NormPoint(0.08f, 0.08f),
            NormPoint(0.92f, 0.08f),
            NormPoint(0.92f, 0.92f),
            NormPoint(0.08f, 0.92f)
        )
        return try {
            val maxWorkW = 240
            val scale = if (bitmap.width > maxWorkW) maxWorkW.toFloat() / bitmap.width else 1f
            val w = max(32, (bitmap.width * scale).roundToInt())
            val h = max(32, (bitmap.height * scale).roundToInt())
            val small = Bitmap.createScaledBitmap(bitmap, w, h, true)
            val pixels = IntArray(w * h)
            small.getPixels(pixels, 0, w, 0, 0, w, h)
            small.recycle()

            val luma = IntArray(w * h)
            var sumLuma = 0L
            for (i in pixels.indices) {
                val c = pixels[i]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                val y = (r * 77 + g * 150 + b * 29) shr 8
                luma[i] = y
                sumLuma += y
            }
            val meanLuma = (sumLuma / pixels.size).toInt()

            // Sobel edge magnitude + bright-paper mask
            val edgePoints = ArrayList<Pair<Int, Int>>(1024)
            val brightThreshold = max(110, meanLuma + 12)
            for (y in 2 until h - 2) {
                val row = y * w
                for (x in 2 until w - 2) {
                    val idx = row + x
                    val gx = -luma[idx - w - 1] + luma[idx - w + 1] -
                        2 * luma[idx - 1] + 2 * luma[idx + 1] -
                        luma[idx + w - 1] + luma[idx + w + 1]
                    val gy = -luma[idx - w - 1] - 2 * luma[idx - w] - luma[idx - w + 1] +
                        luma[idx + w - 1] + 2 * luma[idx + w] + luma[idx + w + 1]
                    val mag = abs(gx) + abs(gy)
                    if (mag > 140 || luma[idx] >= brightThreshold) {
                        edgePoints.add(x to y)
                    }
                }
            }

            if (edgePoints.size < (w * h * 0.08)) return fallback

            // Robust 4-corner estimation using 2nd/98th percentile of diagonal projections
            val sortedSum = edgePoints.sortedBy { it.first + it.second }
            val sortedDiff = edgePoints.sortedBy { it.second - it.first }
            val trim = (edgePoints.size * 0.015).toInt().coerceIn(0, edgePoints.size / 10)

            val tl = sortedSum[trim]
            val br = sortedSum[sortedSum.size - 1 - trim]
            val tr = sortedDiff[trim]
            val bl = sortedDiff[sortedDiff.size - 1 - trim]

            val pts = listOf(tl, tr, br, bl).map {
                NormPoint(
                    (it.first.toFloat() / w).coerceIn(0.02f, 0.98f),
                    (it.second.toFloat() / h).coerceIn(0.02f, 0.98f)
                )
            }

            val area = polygonArea(pts)
            if (area < 0.15f || area > 0.97f) fallback else pts
        } catch (_: Throwable) {
            fallback
        }
    }

    /**
     * Warps the 4 corners into a flat orthographic (正投影) rectangle and applies selected filter.
     */
    fun warpDocumentToFlat(
        source: Bitmap,
        corners: List<NormPoint>,
        filterMode: ScanFilterMode,
        @Suppress("UNUSED_PARAMETER") openCvReady: Boolean
    ): Bitmap {
        require(corners.size == 4)
        val w = source.width.toFloat()
        val h = source.height.toFloat()
        val rawPts = corners.map { Pair(it.x * w, it.y * h) }
        val ordered = orderPoints(rawPts)
        val tl = ordered[0]
        val tr = ordered[1]
        val br = ordered[2]
        val bl = ordered[3]

        val widthTop = hypot(tr.first - tl.first, tr.second - tl.second)
        val widthBottom = hypot(br.first - bl.first, br.second - bl.second)
        val outW = max(widthTop, widthBottom).roundToInt().coerceIn(200, 2200)

        val heightLeft = hypot(bl.first - tl.first, bl.second - tl.second)
        val heightRight = hypot(br.first - tr.first, br.second - tr.second)
        val outH = max(heightLeft, heightRight).roundToInt().coerceIn(200, 2800)

        val warped = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(warped)
        val matrix = Matrix()
        val srcArr = floatArrayOf(
            tl.first, tl.second,
            tr.first, tr.second,
            br.first, br.second,
            bl.first, bl.second
        )
        val dstArr = floatArrayOf(
            0f, 0f,
            outW.toFloat(), 0f,
            outW.toFloat(), outH.toFloat(),
            0f, outH.toFloat()
        )
        matrix.setPolyToPoly(srcArr, 0, dstArr, 0, 4)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, matrix, paint)

        return when (filterMode) {
            ScanFilterMode.ORIGINAL -> warped
            ScanFilterMode.ENHANCED_COLOR -> applyColorEnhance(warped).also { warped.recycle() }
            ScanFilterMode.DOCUMENT_BW -> applyBlackWhiteDocument(warped).also { warped.recycle() }
        }
    }

    /**
     * Fast illumination normalization: estimates smooth paper background via 1/16x bilinear scale
     * and divides each RGB channel so gray shadows become crisp white while colored stamps stay vivid.
     */
    private fun applyColorEnhance(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val bgSmall = Bitmap.createScaledBitmap(src, max(8, w / 24), max(8, h / 24), true)
        val bgFull = Bitmap.createScaledBitmap(bgSmall, w, h, true)
        bgSmall.recycle()

        val srcPx = IntArray(w * h)
        val bgPx = IntArray(w * h)
        src.getPixels(srcPx, 0, w, 0, 0, w, h)
        bgFull.getPixels(bgPx, 0, w, 0, 0, w, h)
        bgFull.recycle()

        val outPx = IntArray(w * h)
        for (i in srcPx.indices) {
            val s = srcPx[i]
            val b = bgPx[i]
            val sr = (s shr 16) and 0xFF
            val sg = (s shr 8) and 0xFF
            val sb = s and 0xFF

            val br = max(32, (b shr 16) and 0xFF)
            val bg = max(32, (b shr 8) and 0xFF)
            val bb = max(32, b and 0xFF)

            val nr = ((sr * 246 / br) * 108 / 100 - 10).coerceIn(0, 255)
            val ng = ((sg * 246 / bg) * 108 / 100 - 10).coerceIn(0, 255)
            val nb = ((sb * 246 / bb) * 108 / 100 - 10).coerceIn(0, 255)
            outPx[i] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
        }

        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(outPx, 0, w, 0, 0, w, h)
        }
    }

    /**
     * Fast local adaptive threshold for crisp black-on-white lab reports.
     */
    private fun applyBlackWhiteDocument(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val bgSmall = Bitmap.createScaledBitmap(src, max(12, w / 28), max(12, h / 28), true)
        val bgFull = Bitmap.createScaledBitmap(bgSmall, w, h, true)
        bgSmall.recycle()

        val srcPx = IntArray(w * h)
        val bgPx = IntArray(w * h)
        src.getPixels(srcPx, 0, w, 0, 0, w, h)
        bgFull.getPixels(bgPx, 0, w, 0, 0, w, h)
        bgFull.recycle()

        val outPx = IntArray(w * h)
        for (i in srcPx.indices) {
            val s = srcPx[i]
            val b = bgPx[i]
            val sy = (((s shr 16) and 0xFF) * 77 + ((s shr 8) and 0xFF) * 150 + (s and 0xFF) * 29) shr 8
            val by = (((b shr 16) and 0xFF) * 77 + ((b shr 8) and 0xFF) * 150 + (b and 0xFF) * 29) shr 8
            val v = if (sy * 100 < by * 87) 20 else 255
            outPx[i] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }

        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(outPx, 0, w, 0, 0, w, h)
        }
    }

    private fun orderPoints(pts: List<Pair<Float, Float>>): List<Pair<Float, Float>> {
        val tl = pts.minBy { it.first + it.second }
        val br = pts.maxBy { it.first + it.second }
        val tr = pts.minBy { it.second - it.first }
        val bl = pts.maxBy { it.second - it.first }
        return listOf(tl, tr, br, bl)
    }

    private fun polygonArea(pts: List<NormPoint>): Float {
        if (pts.size < 3) return 0f
        var sum = 0f
        for (i in pts.indices) {
            val a = pts[i]
            val b = pts[(i + 1) % pts.size]
            sum += a.x * b.y - b.x * a.y
        }
        return abs(sum) / 2f
    }

    fun saveCompressedJpeg(bitmap: Bitmap, destFile: File, quality: Int = 86) {
        destFile.parentFile?.mkdirs()
        FileOutputStream(destFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, fos)
        }
    }
}
