package com.railsakshi.app.core.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import com.railsakshi.app.core.security.SafeLogger
import com.railsakshi.app.data.remote.api.RailSakshiApiService
import com.railsakshi.app.domain.model.SupportedLanguage
import com.railsakshi.app.domain.model.TranscriptType
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class SpeechCaptureState(
    val isListening: Boolean = false,
    val partialText: String = "",
    val finalText: String? = null,
    val error: String? = null
)

data class TranscriptionResult(
    val success: Boolean,
    val transcriptText: String,
    val detectedLanguage: String,
    val uncertaintyNote: String? = null,
    val errorMessage: String? = null
)

interface SpeechTranscriptionService {
    suspend fun transcribeRecordedAudio(
        audioFile: File,
        language: SupportedLanguage,
        incidentId: String,
        evidenceId: String,
        transcriptType: TranscriptType
    ): TranscriptionResult
}

@Singleton
class BackendSpeechTranscriptionService @Inject constructor(
    private val apiService: RailSakshiApiService
) : SpeechTranscriptionService {

    override suspend fun transcribeRecordedAudio(
        audioFile: File,
        language: SupportedLanguage,
        incidentId: String,
        evidenceId: String,
        transcriptType: TranscriptType
    ): TranscriptionResult {
        if (!audioFile.exists() || audioFile.length() == 0L) {
            return TranscriptionResult(
                success = false,
                transcriptText = "",
                detectedLanguage = language.code,
                errorMessage = "Audio file is missing on device."
            )
        }

        return runCatching {
            val fileBody = audioFile.asRequestBody("audio/mp4".toMediaType())
            val audioPart = MultipartBody.Part.createFormData("audio", audioFile.name, fileBody)
            val textMedia = "text/plain".toMediaType()
            val response = apiService.transcribeAudio(
                audio = audioPart,
                language = language.code.toRequestBody(textMedia),
                incidentId = incidentId.toRequestBody(textMedia),
                evidenceId = evidenceId.toRequestBody(textMedia),
                transcriptType = transcriptType.name.toRequestBody(textMedia)
            )
            val dto = response.data
            if (response.success && dto != null && dto.transcript.isNotBlank()) {
                TranscriptionResult(
                    success = true,
                    transcriptText = dto.transcript,
                    detectedLanguage = dto.detectedLanguage,
                    uncertaintyNote = dto.uncertaintyNote
                )
            } else {
                TranscriptionResult(
                    success = false,
                    transcriptText = "",
                    detectedLanguage = language.code,
                    errorMessage = response.error?.message
                        ?: "Speech transcription service is unconfigured or unavailable. Recording preserved for retry or manual entry."
                )
            }
        }.getOrElse { ex ->
            SafeLogger.w("SpeechTranscription", "Transcription request failed: ${ex::class.java.simpleName}")
            TranscriptionResult(
                success = false,
                transcriptText = "",
                detectedLanguage = language.code,
                errorMessage = "Network or server transcription unavailable. Your original audio is safely stored; retry later or enter transcript manually."
            )
        }
    }
}

@Singleton
class VoicePromptAndRecognitionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private val _captureState = MutableStateFlow(SpeechCaptureState())
    val captureState: StateFlow<SpeechCaptureState> = _captureState.asStateFlow()

    fun isSpeechRecognitionAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(context)

    fun speakPrompt(text: String, language: SupportedLanguage, enabled: Boolean) {
        if (!enabled || text.isBlank()) return
        if (tts == null) {
            tts = TextToSpeech(context) { status ->
                ttsReady = status == TextToSpeech.SUCCESS
                if (ttsReady) {
                    applyTtsLanguageAndSpeak(text, language)
                }
            }
        } else if (ttsReady) {
            applyTtsLanguageAndSpeak(text, language)
        }
    }

    private fun applyTtsLanguageAndSpeak(text: String, language: SupportedLanguage) {
        val locale = Locale.forLanguageTag(language.speechLocaleTag)
        tts?.language = locale
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "railsakshi_prompt")
    }

    fun stopSpeaking() {
        tts?.stop()
    }

    fun startListening(language: SupportedLanguage) {
        if (!isSpeechRecognitionAvailable()) {
            _captureState.value = SpeechCaptureState(
                error = "Live device speech recognition is unavailable on this device. Please use manual entry."
            )
            return
        }

        stopListening()
        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        speechRecognizer = recognizer

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _captureState.value = SpeechCaptureState(isListening = true)
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                _captureState.value = _captureState.value.copy(isListening = false)
            }

            override fun onError(error: Int) {
                val msg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Audio capture error."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "Voice recognition needs connectivity or offline pack. Use manual entry."
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                        "No speech recognized. Please try again or type manually."
                    else -> "Voice recognition interrupted. Please retry or enter manually."
                }
                _captureState.value = SpeechCaptureState(isListening = false, error = msg)
            }

            override fun onResults(results: Bundle?) {
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                _captureState.value = SpeechCaptureState(
                    isListening = false,
                    finalText = text,
                    partialText = text
                )
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                if (partial.isNotBlank()) {
                    _captureState.value = _captureState.value.copy(partialText = partial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.speechLocaleTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.speechLocaleTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        recognizer.startListening(intent)
    }

    fun stopListening() {
        runCatching {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
        _captureState.value = _captureState.value.copy(isListening = false)
    }

    fun clearCaptureState() {
        _captureState.value = SpeechCaptureState()
    }
}
