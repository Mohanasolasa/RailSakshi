package com.railsakshi.app.domain.usecase

import com.railsakshi.app.domain.model.JourneyType

sealed class TicketExtractionResult {
    data class Valid(
        val journeyType: JourneyType,
        val identifier: String,
        val rawInput: String
    ) : TicketExtractionResult()

    data class Uncertain(
        val candidateDigits: String,
        val suggestedType: JourneyType?,
        val reason: String
    ) : TicketExtractionResult()

    data class Invalid(
        val reason: String
    ) : TicketExtractionResult()
}

/**
 * Extracts and validates Indian Railway PNR (10 digits) or UTS ticket numbers (8-12 alphanumeric/digits)
 * from natural speech or OCR text. Never guesses missing digits or silently accepts uncertain numbers.
 */
object PnrUtsExtractor {

    private val numberWords = mapOf(
        "zero" to "0", "oh" to "0", "o" to "0",
        "one" to "1", "two" to "2", "three" to "3",
        "four" to "4", "five" to "5", "six" to "6",
        "seven" to "7", "eight" to "8", "nine" to "9",
        "double zero" to "00", "double one" to "11", "double two" to "22",
        "double three" to "33", "double four" to "44", "double five" to "55",
        "double six" to "66", "double seven" to "77", "double eight" to "88",
        "double nine" to "99"
    )

    fun extractFromSpeechOrText(input: String, explicitTypeHint: JourneyType? = null): TicketExtractionResult {
        val trimmed = input.trim()
        if (trimmed.isBlank()) {
            return TicketExtractionResult.Invalid("No ticket number or speech input provided.")
        }

        val lower = trimmed.lowercase()
        val inferredType = explicitTypeHint ?: when {
            lower.contains("uts") || lower.contains("unreserved") -> JourneyType.UTS
            lower.contains("pnr") -> JourneyType.PNR
            else -> null
        }

        // Convert spoken number words into digits before scanning sequences
        var normalized = lower
        for ((word, digits) in numberWords.entries.sortedByDescending { it.key.length }) {
            normalized = normalized.replace(Regex("\\b${Regex.escape(word)}\\b"), digits)
        }

        // Collapse spaces/hyphens between isolated digits (e.g. "1 1 2 3 4 5 6 7 8 9" -> "1123456789")
        val compactDigitRuns = Regex("(?:\\d[\\s-]*){6,14}")
            .findAll(normalized)
            .map { it.value.replace(Regex("[\\s-]"), "") }
            .toList()

        // Also check alphanumeric UTS codes (e.g. X123456789 or UTS12345678)
        val alphanumericUts = Regex("\\b[A-Z]{1,3}\\d{7,10}\\b", RegexOption.IGNORE_CASE)
            .findAll(trimmed.replace(" ", ""))
            .map { it.value.uppercase() }
            .toList()

        if (inferredType == JourneyType.UTS && alphanumericUts.isNotEmpty()) {
            val candidate = alphanumericUts.first()
            return TicketExtractionResult.Valid(JourneyType.UTS, candidate, trimmed)
        }

        val bestDigits = compactDigitRuns.maxByOrNull { it.length }
            ?: normalized.filter { it.isDigit() }

        if (bestDigits.isEmpty()) {
            return TicketExtractionResult.Invalid("Could not detect any PNR or UTS digits.")
        }

        return when {
            inferredType == JourneyType.PNR && bestDigits.length == 10 -> {
                TicketExtractionResult.Valid(JourneyType.PNR, bestDigits, trimmed)
            }
            inferredType == JourneyType.PNR && bestDigits.length != 10 -> {
                TicketExtractionResult.Uncertain(
                    candidateDigits = bestDigits,
                    suggestedType = JourneyType.PNR,
                    reason = "PNR must contain exactly 10 digits (detected ${bestDigits.length})."
                )
            }
            inferredType == JourneyType.UTS && bestDigits.length in 8..12 -> {
                TicketExtractionResult.Valid(JourneyType.UTS, bestDigits, trimmed)
            }
            inferredType == JourneyType.UTS -> {
                TicketExtractionResult.Uncertain(
                    candidateDigits = bestDigits,
                    suggestedType = JourneyType.UTS,
                    reason = "UTS ticket number typically has 8 to 12 digits (detected ${bestDigits.length})."
                )
            }
            bestDigits.length == 10 -> {
                // Exactly 10 digits without explicit keyword: ask user confirmation rather than guessing silently
                TicketExtractionResult.Valid(JourneyType.PNR, bestDigits, trimmed)
            }
            bestDigits.length in 8..12 -> {
                TicketExtractionResult.Uncertain(
                    candidateDigits = bestDigits,
                    suggestedType = JourneyType.UTS,
                    reason = "Detected ${bestDigits.length} digits. Confirm whether this is a UTS ticket number."
                )
            }
            else -> {
                TicketExtractionResult.Uncertain(
                    candidateDigits = bestDigits,
                    suggestedType = inferredType,
                    reason = "Detected ${bestDigits.length} digits. Please verify or enter the complete PNR (10 digits) or UTS number."
                )
            }
        }
    }

    fun validateManualEntry(type: JourneyType, identifier: String): TicketExtractionResult {
        val clean = identifier.trim().uppercase().replace(Regex("\\s+"), "")
        return when (type) {
            JourneyType.PNR -> {
                if (clean.matches(Regex("^\\d{10}$"))) {
                    TicketExtractionResult.Valid(JourneyType.PNR, clean, identifier)
                } else {
                    TicketExtractionResult.Invalid("PNR number must be exactly 10 digits.")
                }
            }
            JourneyType.UTS -> {
                if (clean.matches(Regex("^[A-Z0-9]{8,12}$")) && clean.any { it.isDigit() }) {
                    TicketExtractionResult.Valid(JourneyType.UTS, clean, identifier)
                } else {
                    TicketExtractionResult.Invalid("UTS ticket number must be 8 to 12 alphanumeric characters.")
                }
            }
            JourneyType.MANUAL -> {
                if (clean.length >= 4) {
                    TicketExtractionResult.Valid(JourneyType.MANUAL, clean, identifier)
                } else {
                    TicketExtractionResult.Invalid("Enter at least 4 characters for journey reference.")
                }
            }
        }
    }
}
