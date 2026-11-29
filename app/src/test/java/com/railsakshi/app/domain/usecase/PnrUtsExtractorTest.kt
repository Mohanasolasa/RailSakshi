package com.railsakshi.app.domain.usecase

import com.railsakshi.app.domain.model.JourneyType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PnrUtsExtractorTest {

    @Test
    fun `extracts 10 digit PNR from natural speech`() {
        val result = PnrUtsExtractor.extractFromSpeechOrText(
            "I am travelling with PNR number 1123456789."
        )
        assertTrue(result is TicketExtractionResult.Valid)
        val valid = result as TicketExtractionResult.Valid
        assertEquals(JourneyType.PNR, valid.journeyType)
        assertEquals("1123456789", valid.identifier)
    }

    @Test
    fun `extracts UTS number from spoken words and digits`() {
        val result = PnrUtsExtractor.extractFromSpeechOrText(
            "My UTS ticket number is 123456789"
        )
        assertTrue(result is TicketExtractionResult.Valid)
        val valid = result as TicketExtractionResult.Valid
        assertEquals(JourneyType.UTS, valid.journeyType)
        assertEquals("123456789", valid.identifier)
    }

    @Test
    fun `extracts spaced spoken number words for PNR`() {
        val result = PnrUtsExtractor.extractFromSpeechOrText(
            "PNR is one one two three four five six seven eight nine"
        )
        assertTrue(result is TicketExtractionResult.Valid)
        assertEquals("1123456789", (result as TicketExtractionResult.Valid).identifier)
    }

    @Test
    fun `rejects incomplete PNR without guessing missing digits`() {
        val result = PnrUtsExtractor.extractFromSpeechOrText("My PNR is 1234567")
        assertTrue(result is TicketExtractionResult.Uncertain)
        assertEquals("1234567", (result as TicketExtractionResult.Uncertain).candidateDigits)
    }

    @Test
    fun `manual validation enforces exact 10 digits for PNR`() {
        val invalid = PnrUtsExtractor.validateManualEntry(JourneyType.PNR, "12345")
        assertTrue(invalid is TicketExtractionResult.Invalid)

        val valid = PnrUtsExtractor.validateManualEntry(JourneyType.PNR, "2456789012")
        assertTrue(valid is TicketExtractionResult.Valid)
    }
}
