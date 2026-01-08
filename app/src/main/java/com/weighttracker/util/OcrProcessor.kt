package com.weighttracker.util

import android.graphics.Bitmap
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class OcrProcessor {
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.Builder().build())

    suspend fun extractWeight(bitmap: Bitmap): OcrResult {
        Log.d("OcrProcessor", "Starting OCR on bitmap ${bitmap.width}x${bitmap.height}")

        if (bitmap.isRecycled) {
            Log.e("OcrProcessor", "Bitmap is recycled!")
            return OcrResult(rawText = "", extractedWeight = null)
        }

        return suspendCancellableCoroutine { continuation ->
            try {
                val image = InputImage.fromBitmap(bitmap, 0)

                recognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        if (continuation.isActive) {
                            val fullText = visionText.text
                            Log.d("OcrProcessor", "Full OCR text: $fullText")

                            val weight = extractWeightFromText(fullText)
                            continuation.resume(
                                OcrResult(
                                    rawText = fullText,
                                    extractedWeight = weight
                                )
                            )
                        }
                    }
                    .addOnFailureListener { e ->
                        Log.e("OcrProcessor", "OCR failed", e)
                        if (continuation.isActive) {
                            continuation.resumeWithException(e)
                        }
                    }
            } catch (e: Exception) {
                Log.e("OcrProcessor", "Error creating InputImage", e)
                if (continuation.isActive) {
                    continuation.resumeWithException(e)
                }
            }
        }
    }

    private fun extractWeightFromText(text: String): Float? {
        // Common patterns for weight readings on scales
        // Handles formats like: "156.2", "72.5 kg", "165 lbs", "85,3", etc.

        val patterns = listOf(
            // Decimal numbers with optional unit (e.g., "156.2 kg", "72.5 lbs")
            """(\d{2,3}[.,]\d{1,2})\s*(?:kg|lbs?|pounds?|kilos?)?""".toRegex(RegexOption.IGNORE_CASE),
            // Whole numbers with unit (e.g., "156 kg", "165 lbs")
            """(\d{2,3})\s*(?:kg|lbs?|pounds?|kilos?)""".toRegex(RegexOption.IGNORE_CASE),
            // Just decimal numbers in typical weight range (30-400)
            """(\d{2,3}[.,]\d{1,2})""".toRegex(),
            // Whole numbers in typical weight range
            """(\d{2,3})""".toRegex()
        )

        // Clean up the text - remove extra whitespace, newlines
        val cleanedText = text.replace("\n", " ").trim()

        for (pattern in patterns) {
            val matches = pattern.findAll(cleanedText).toList()
            for (match in matches) {
                val numberStr = match.groupValues[1].replace(",", ".")
                val number = numberStr.toFloatOrNull()

                // Validate it's in a reasonable weight range (30-500)
                if (number != null && number in 30f..500f) {
                    Log.d("OcrProcessor", "Extracted weight: $number from '${match.value}'")
                    return number
                }
            }
        }

        // Try to find any number if patterns didn't match
        val anyNumberPattern = """[\d]+[.,]?[\d]*""".toRegex()
        anyNumberPattern.findAll(cleanedText).forEach { match ->
            val numberStr = match.value.replace(",", ".")
            val number = numberStr.toFloatOrNull()
            if (number != null && number in 30f..500f) {
                Log.d("OcrProcessor", "Fallback extracted weight: $number")
                return number
            }
        }

        return null
    }

    fun close() {
        recognizer.close()
    }
}

data class OcrResult(
    val rawText: String,
    val extractedWeight: Float?
)
