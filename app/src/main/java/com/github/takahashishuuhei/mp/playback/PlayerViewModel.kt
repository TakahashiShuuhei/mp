package com.github.takahashishuuhei.mp.playback

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import android.os.Bundle
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.github.takahashishuuhei.mp.ui.PlayerUiState
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val POSITION_POLL_INTERVAL_MS = 250L
private const val MIN_SPEED = 0.4f
private const val MAX_SPEED = 2.0f

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private val _player = MutableStateFlow<Player?>(null)
    val player: StateFlow<Player?> = _player.asStateFlow()

    private var controller: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var positionPollJob: Job? = null

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _uiState.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _uiState.update { it.copy(playbackState = playbackState) }
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            _uiState.update { it.copy(speed = playbackParameters.speed) }
        }

        override fun onPlayerError(error: PlaybackException) {
            _uiState.update { it.copy(errorMessage = error.message) }
        }
    }

    init {
        val context = getApplication<Application>()
        val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener({
            val connected = future.get()
            controller = connected
            connected.addListener(playerListener)
            _player.value = connected
            _uiState.update { it.copy(isConnected = true) }
            startPositionPolling()
        }, MoreExecutors.directExecutor())
    }

    private fun startPositionPolling() {
        positionPollJob?.cancel()
        positionPollJob = viewModelScope.launch {
            while (true) {
                controller?.let { c ->
                    _uiState.update {
                        it.copy(
                            currentPositionMs = c.currentPosition.coerceAtLeast(0L),
                            durationMs = c.duration.takeIf { d -> d != C.TIME_UNSET } ?: it.durationMs,
                        )
                    }
                }
                delay(POSITION_POLL_INTERVAL_MS)
            }
        }
    }

    fun openVideo(uri: Uri) {
        val c = controller ?: return
        _uiState.update {
            it.copy(videoUri = uri, pointAMs = null, pointBMs = null, durationMs = 0L, errorMessage = null)
        }
        sendAbPointsToService(null, null)
        c.setMediaItem(MediaItem.fromUri(uri))
        c.prepare()
        c.play()
    }

    fun playPause() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else c.play()
    }

    fun seekTo(ms: Long) {
        controller?.seekTo(ms)
    }

    fun setPointA() {
        val position = controller?.currentPosition ?: return
        _uiState.update { it.copy(pointAMs = position) }
        sendAbPointsToService(position, _uiState.value.pointBMs)
    }

    fun setPointB() {
        val position = controller?.currentPosition ?: return
        _uiState.update { it.copy(pointBMs = position) }
        sendAbPointsToService(_uiState.value.pointAMs, position)
    }

    fun clearAb() {
        _uiState.update { it.copy(pointAMs = null, pointBMs = null) }
        sendAbPointsToService(null, null)
    }

    fun setSpeed(speed: Float) {
        val c = controller ?: return
        val clamped = speed.coerceIn(MIN_SPEED, MAX_SPEED)
        c.setPlaybackParameters(PlaybackParameters(clamped, 1.0f))
    }

    private fun sendAbPointsToService(pointAMs: Long?, pointBMs: Long?) {
        val c = controller ?: return
        val args = Bundle().apply {
            putLong(PlaybackService.EXTRA_POINT_A, pointAMs ?: -1L)
            putLong(PlaybackService.EXTRA_POINT_B, pointBMs ?: -1L)
        }
        c.sendCustomCommand(SessionCommand(PlaybackService.COMMAND_SET_AB_POINTS, Bundle.EMPTY), args)
    }

    override fun onCleared() {
        positionPollJob?.cancel()
        controller?.removeListener(playerListener)
        controller?.release()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }
}
