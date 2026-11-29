package com.railsakshi.app.core.audio

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.railsakshi.app.core.storage.EvidenceStorageManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.StateFlow
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AudioRecorderController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val storageManager: EvidenceStorageManager,
    private val stateBus: RecordingStateBus
) {
    val state: StateFlow<ActiveRecordingState> = stateBus.state

    fun startRecording(incidentId: String, evidenceTag: String): Result<File> {
        return runCatching {
            val file = storageManager.createAudioFile(incidentId, evidenceTag)
            val intent = Intent(context, AudioRecordingService::class.java).apply {
                action = AudioRecordingService.ACTION_START
                putExtra(AudioRecordingService.EXTRA_FILE_PATH, file.absolutePath)
                putExtra(AudioRecordingService.EXTRA_INCIDENT_ID, incidentId)
                putExtra(AudioRecordingService.EXTRA_EVIDENCE_TAG, evidenceTag)
            }
            ContextCompat.startForegroundService(context, intent)
            file
        }.onFailure { err ->
            stateBus.update {
                it.copy(
                    phase = RecordingPhase.ERROR,
                    errorMessage = err.message ?: "Unable to initialize recording storage."
                )
            }
        }
    }

    fun stopRecording() {
        val intent = Intent(context, AudioRecordingService::class.java).apply {
            action = AudioRecordingService.ACTION_STOP
        }
        context.startService(intent)
    }

    fun discardActiveRecording() {
        val intent = Intent(context, AudioRecordingService::class.java).apply {
            action = AudioRecordingService.ACTION_DISCARD
        }
        context.startService(intent)
    }

    fun resetState() {
        stateBus.reset()
    }
}
