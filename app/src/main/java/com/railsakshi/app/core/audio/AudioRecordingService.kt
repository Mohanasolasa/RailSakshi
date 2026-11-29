package com.railsakshi.app.core.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.LifecycleService
import com.railsakshi.app.MainActivity
import com.railsakshi.app.R
import com.railsakshi.app.core.security.SafeLogger
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

enum class RecordingPhase {
    IDLE,
    RECORDING,
    SAVED,
    ERROR
}

data class ActiveRecordingState(
    val phase: RecordingPhase = RecordingPhase.IDLE,
    val incidentId: String? = null,
    val evidenceTag: String? = null,
    val filePath: String? = null,
    val elapsedSeconds: Long = 0L,
    val amplitudeNormalized: Float = 0f,
    val waveformHistory: List<Float> = emptyList(),
    val errorMessage: String? = null
)

@Singleton
class RecordingStateBus @Inject constructor() {
    private val _state = MutableStateFlow(ActiveRecordingState())
    val state: StateFlow<ActiveRecordingState> = _state.asStateFlow()

    fun update(transform: (ActiveRecordingState) -> ActiveRecordingState) {
        _state.value = transform(_state.value)
    }

    fun reset() {
        _state.value = ActiveRecordingState()
    }
}

/**
 * Foreground service dedicated to explicit, passenger-initiated audio recording.
 * Displays a persistent notification while active so recording is never covert and
 * survives brief app interruptions cleanly without losing the recorded .m4a file.
 */
@AndroidEntryPoint
class AudioRecordingService : LifecycleService() {

    @Inject
    lateinit var stateBus: RecordingStateBus

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaRecorder: MediaRecorder? = null
    private var meterJob: Job? = null
    private var activeFile: File? = null
    private var startTimestampMs: Long = 0L

    override fun onBind(intent: Intent): IBinder? {
        super.onBind(intent)
        return null
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_START -> {
                val path = intent.getStringExtra(EXTRA_FILE_PATH)
                val incidentId = intent.getStringExtra(EXTRA_INCIDENT_ID)
                val tag = intent.getStringExtra(EXTRA_EVIDENCE_TAG)
                if (!path.isNullOrBlank()) {
                    startRecordingInternal(File(path), incidentId, tag)
                }
            }
            ACTION_STOP -> {
                stopRecordingInternal(discard = false)
            }
            ACTION_DISCARD -> {
                stopRecordingInternal(discard = true)
            }
        }
        return START_NOT_STICKY
    }

    private fun startRecordingInternal(outputFile: File, incidentId: String?, tag: String?) {
        if (mediaRecorder != null) {
            stopRecordingInternal(discard = false)
        }
        ensureNotificationChannel()
        val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(), fgType)

        try {
            outputFile.parentFile?.mkdirs()
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(this)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96_000)
                setAudioSamplingRate(44_100)
                setOutputFile(outputFile.absolutePath)
                prepare()
                start()
            }

            mediaRecorder = recorder
            activeFile = outputFile
            startTimestampMs = System.currentTimeMillis()

            stateBus.update {
                ActiveRecordingState(
                    phase = RecordingPhase.RECORDING,
                    incidentId = incidentId,
                    evidenceTag = tag,
                    filePath = outputFile.absolutePath,
                    elapsedSeconds = 0L,
                    amplitudeNormalized = 0f,
                    waveformHistory = emptyList()
                )
            }

            meterJob?.cancel()
            meterJob = serviceScope.launch {
                while (isActive && mediaRecorder != null) {
                    val amp = runCatching { mediaRecorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                    val normalized = (amp.toFloat() / 32767f).coerceIn(0.03f, 1f)
                    val elapsed = (System.currentTimeMillis() - startTimestampMs) / 1000L
                    stateBus.update { current ->
                        val updatedHistory = (current.waveformHistory + normalized).takeLast(48)
                        current.copy(
                            elapsedSeconds = elapsed,
                            amplitudeNormalized = normalized,
                            waveformHistory = updatedHistory
                        )
                    }
                    delay(120L)
                }
            }
            SafeLogger.d("AudioRecordingService", "Recording started")
        } catch (ex: Exception) {
            SafeLogger.e("AudioRecordingService", "Failed to start recording", ex)
            cleanupRecorder(deleteFile = true)
            stateBus.update {
                it.copy(
                    phase = RecordingPhase.ERROR,
                    errorMessage = "Could not start audio recording. Verify microphone availability."
                )
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun stopRecordingInternal(discard: Boolean) {
        meterJob?.cancel()
        meterJob = null
        val file = activeFile
        var stopFailed = false

        try {
            mediaRecorder?.apply {
                stop()
                release()
            }
        } catch (ex: Exception) {
            SafeLogger.e("AudioRecordingService", "Error stopping recorder cleanly", ex)
            stopFailed = true
            runCatching { mediaRecorder?.release() }
        } finally {
            mediaRecorder = null
        }

        if (discard || (stopFailed && (file == null || !file.exists() || file.length() == 0L))) {
            runCatching { file?.delete() }
            stateBus.reset()
        } else if (file != null && file.exists() && file.length() > 0L) {
            stateBus.update {
                it.copy(
                    phase = RecordingPhase.SAVED,
                    filePath = file.absolutePath,
                    amplitudeNormalized = 0f
                )
            }
        } else {
            stateBus.update {
                it.copy(
                    phase = RecordingPhase.ERROR,
                    errorMessage = "Recording file was empty or interrupted."
                )
            }
        }

        activeFile = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun cleanupRecorder(deleteFile: Boolean) {
        runCatching { mediaRecorder?.release() }
        mediaRecorder = null
        if (deleteFile) {
            runCatching { activeFile?.delete() }
        }
        activeFile = null
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Preserve already-recorded audio safely when user swipes app away during recording.
        if (mediaRecorder != null) {
            stopRecordingInternal(discard = false)
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        if (mediaRecorder != null) {
            stopRecordingInternal(discard = false)
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.recording_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.recording_channel_description)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.recording_notification_title))
            .setContentText(getString(R.string.recording_notification_body))
            .setOngoing(true)
            .setContentIntent(openAppIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    companion object {
        const val ACTION_START = "com.railsakshi.app.action.START_RECORDING"
        const val ACTION_STOP = "com.railsakshi.app.action.STOP_RECORDING"
        const val ACTION_DISCARD = "com.railsakshi.app.action.DISCARD_RECORDING"
        const val EXTRA_FILE_PATH = "extra_file_path"
        const val EXTRA_INCIDENT_ID = "extra_incident_id"
        const val EXTRA_EVIDENCE_TAG = "extra_evidence_tag"
        private const val CHANNEL_ID = "railsakshi_recording"
        private const val NOTIFICATION_ID = 4102
    }
}
