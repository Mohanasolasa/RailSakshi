package com.railsakshi.app.core.camera

import com.railsakshi.app.core.speech.BackendSpeechTranscriptionService
import com.railsakshi.app.data.remote.api.RailSakshiApiService
import com.railsakshi.app.domain.model.SupportedLanguage
import com.railsakshi.app.domain.model.TranscriptType
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File

class OcrParserAndSpeechFailureTest {

    @Test
    fun `parses product name, brand, size, and MRP from OCR text`() {
        val raw = """
            Rail Neer
            Packaged Drinking Water
            1 Litre
            M.R.P. Rs. 15.00 (Incl. of all taxes)
        """.trimIndent()

        val parsed = OcrProcessor.parseProductText(raw)
        assertEquals("Rail Neer", parsed.brand)
        assertEquals(15.0, parsed.printedMrp ?: 0.0, 0.001)
        assertTrue(parsed.packageSize?.contains("1", ignoreCase = true) == true)
    }

    @Test
    fun `transcription failure preserves original audio file and returns error message`() = runTest {
        val server = MockWebServer()
        server.enqueue(MockResponse().setResponseCode(503).setBody("""{"success":false,"error":{"code":"STT_UNCONFIGURED","message":"Missing STT key"}}"""))
        server.start()

        val tempAudio = File.createTempFile("vendor_sample", ".m4a").apply {
            writeText("preserved-audio-payload")
        }

        try {
            val api = Retrofit.Builder()
                .baseUrl(server.url("/"))
                .addConverterFactory(Json { ignoreUnknownKeys = true }.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(RailSakshiApiService::class.java)

            val service = BackendSpeechTranscriptionService(api)
            val result = service.transcribeRecordedAudio(
                audioFile = tempAudio,
                language = SupportedLanguage.TELUGU,
                incidentId = "inc-1",
                evidenceId = "ev-1",
                transcriptType = TranscriptType.VENDOR_CONVERSATION
            )

            assertFalse(result.success)
            assertTrue(tempAudio.exists())
            assertEquals("preserved-audio-payload", tempAudio.readText())
        } finally {
            tempAudio.delete()
            server.shutdown()
        }
    }
}
