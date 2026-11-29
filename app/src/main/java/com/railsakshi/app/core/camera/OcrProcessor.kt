package com.railsakshi.app.core.camera

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.railsakshi.app.domain.usecase.PnrUtsExtractor
import com.railsakshi.app.domain.usecase.TicketExtractionResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

data class ProductOcrResult(
    val rawText: String,
    val productName: String? = null,
    val brand: String? = null,
    val packageSize: String? = null,
    val printedMrp: Double? = null,
    val ticketCandidate: String? = null,
    val error: String? = null
)

@Singleton
class OcrProcessor @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    suspend fun processImageFile(file: File): ProductOcrResult {
        if (!file.exists() || file.length() == 0L) {
            return ProductOcrResult(rawText = "", error = "Image file is missing or empty.")
        }
        return processInputImage(InputImage.fromFilePath(context, Uri.fromFile(file)))
    }

    suspend fun processUri(uri: Uri): ProductOcrResult {
        return runCatching {
            InputImage.fromFilePath(context, uri)
        }.fold(
            onSuccess = { processInputImage(it) },
            onFailure = { ProductOcrResult(rawText = "", error = "Unable to decode selected image.") }
        )
    }

    private suspend fun processInputImage(inputImage: InputImage): ProductOcrResult =
        suspendCancellableCoroutine { continuation ->
            recognizer.process(inputImage)
                .addOnSuccessListener { visionText ->
                    val raw = visionText.text
                    if (continuation.isActive) {
                        continuation.resume(parseProductText(raw))
                    }
                }
                .addOnFailureListener {
                    if (continuation.isActive) {
                        continuation.resume(
                            ProductOcrResult(
                                rawText = "",
                                error = "On-device text recognition could not read this image. Enter details manually."
                            )
                        )
                    }
                }
        }

    companion object {
        fun parseProductText(rawText: String): ProductOcrResult {
            val cleaned = rawText.trim()
            if (cleaned.isBlank()) {
                return ProductOcrResult(rawText = "")
            }

            val mrpRegex = Regex(
                "(?:M\\.?R\\.?P\\.?|Max\\.?\\s*Retail\\s*Price|Rs\\.?|₹|INR)\\s*[:\\-]?\\s*(\\d{1,4}(?:\\.\\d{1,2})?)",
                RegexOption.IGNORE_CASE
            )
            val printedMrp = mrpRegex.find(cleaned)
                ?.groupValues?.getOrNull(1)
                ?.toDoubleOrNull()
                ?.takeIf { it in 1.0..10000.0 }

            val sizeRegex = Regex("\\b(\\d+(?:\\.\\d+)?\\s*(?:ml|l|ltr|litre|g|gm|grams|kg|pcs))\\b", RegexOption.IGNORE_CASE)
            val packageSize = sizeRegex.find(cleaned)?.groupValues?.getOrNull(1)

            val knownBrands = listOf("Rail Neer", "Bisleri", "Kinley", "Aquafina", "IRCTC", "Britannia", "Parle", "Amul", "Haldiram", "Lays")
            val detectedBrand = knownBrands.firstOrNull { cleaned.contains(it, ignoreCase = true) }

            val lines = cleaned.lines().map { it.trim() }.filter { it.length >= 3 }
            val probableProduct = lines.firstOrNull { line ->
                !line.contains("mrp", ignoreCase = true) &&
                    !line.contains("incl", ignoreCase = true) &&
                    !line.matches(Regex("^[\\d\\W]+$"))
            }

            val ticketMatch = when (val ticket = PnrUtsExtractor.extractFromSpeechOrText(cleaned)) {
                is TicketExtractionResult.Valid -> ticket.identifier
                is TicketExtractionResult.Uncertain -> ticket.candidateDigits.takeIf { it.length >= 8 }
                is TicketExtractionResult.Invalid -> null
            }

            return ProductOcrResult(
                rawText = cleaned,
                productName = probableProduct,
                brand = detectedBrand,
                packageSize = packageSize,
                printedMrp = printedMrp,
                ticketCandidate = ticketMatch
            )
        }
    }
}
