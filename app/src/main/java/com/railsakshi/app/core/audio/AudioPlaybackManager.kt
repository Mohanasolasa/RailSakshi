package com.railsakshi.app.core.audio

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class PlaybackState(
    val activeFilePath: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val error: String? = null
)

@Singleton
class AudioPlaybackManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var player: ExoPlayer? = null
    private var progressJob: Job? = null

    private val _playbackState = MutableStateFlow(PlaybackState())
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    fun togglePlayPause(filePath: String) {
        val current = _playbackState.value
        if (current.activeFilePath == filePath && player != null) {
            val p = player ?: return
            if (p.isPlaying) {
                p.pause()
            } else {
                if (p.playbackState == Player.STATE_ENDED) {
                    p.seekTo(0L)
                }
                p.play()
            }
            return
        }

        val file = File(filePath)
        if (!file.exists() || file.length() == 0L) {
            _playbackState.value = PlaybackState(
                activeFilePath = filePath,
                error = "Audio file is unavailable on device."
            )
            return
        }

        stop()
        val exo = ExoPlayer.Builder(context).build().apply {
            addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    _playbackState.value = _playbackState.value.copy(
                        isPlaying = isPlaying,
                        durationMs = duration.coerceAtLeast(0L)
                    )
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        _playbackState.value = _playbackState.value.copy(
                            isPlaying = false,
                            positionMs = duration.coerceAtLeast(0L)
                        )
                    } else if (playbackState == Player.STATE_READY) {
                        _playbackState.value = _playbackState.value.copy(
                            durationMs = duration.coerceAtLeast(0L),
                            error = null
                        )
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    _playbackState.value = _playbackState.value.copy(
                        isPlaying = false,
                        error = "Unable to play recording."
                    )
                }
            })
            setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
            prepare()
            play()
        }
        player = exo
        _playbackState.value = PlaybackState(activeFilePath = filePath, isPlaying = true)

        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive && player != null) {
                val p = player ?: break
                _playbackState.value = _playbackState.value.copy(
                    positionMs = p.currentPosition.coerceAtLeast(0L),
                    durationMs = p.duration.coerceAtLeast(0L),
                    isPlaying = p.isPlaying
                )
                delay(200L)
            }
        }
    }

    fun seekTo(positionMs: Long) {
        player?.seekTo(positionMs.coerceAtLeast(0L))
    }

    fun stop() {
        progressJob?.cancel()
        progressJob = null
        runCatching {
            player?.stop()
            player?.release()
        }
        player = null
        _playbackState.value = PlaybackState()
    }
}
