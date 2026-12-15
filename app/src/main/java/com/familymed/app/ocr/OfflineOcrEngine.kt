package com.familymed.app.ocr

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * 100% on-device offline Chinese OCR powered by bundled ML Kit Chinese model.
 * No internet connection or Google Play Services required.
 */
object OfflineOcrEngine {
    private val recognizer by lazy {
        TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
    }

    suspend fun recognizeBitmap(bitmap: Bitmap): Result<String> =
        suspendCancellableCoroutine { cont ->
            try {
                val image = InputImage.fromBitmap(bitmap, 0)
                recognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        if (cont.isActive) {
                            // Sort blocks top-to-bottom for cleaner medical document reading order
                            val sortedText = visionText.textBlocks
                                .sortedWith(compareBy({ it.boundingBox?.top ?: 0 }, { it.boundingBox?.left ?: 0 }))
                                .joinToString("\n") { it.text.trim() }
                                .trim()
                            cont.resume(Result.success(sortedText.ifEmpty { visionText.text.trim() }))
                        }
                    }
                    .addOnFailureListener { e ->
                        if (cont.isActive) {
                            cont.resume(Result.failure(e))
                        }
                    }
            } catch (t: Throwable) {
                if (cont.isActive) {
                    cont.resume(Result.failure(t))
                }
            }
        }
}
