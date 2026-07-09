package com.github.takahashishuuhei.mp.playback

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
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
private const val MIN_GAP_MS = 200L

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private val _player = MutableStateFlow<Player?>(null)
    val player: StateFlow<Player?> = _player.asStateFlow()

    private var controller: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var positionPollJob: Job? = null

    private val playerListener = object : Player.Listener {
        // Using playWhenReady (the user's play/pause intent) instead of isPlaying:
        // isPlaying also depends on buffering state, which briefly flips to false on
        // every AB-loop seek and makes the button label flicker. STATE_ENDED is treated
        // as "not playing" too, even though playWhenReady stays true after a natural end,
        // so the button correctly offers to restart instead of looking stuck on "pause".
        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            refreshIsPlaying()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _uiState.update { it.copy(playbackState = playbackState) }
            refreshIsPlaying()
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
            it.copy(
                videoUri = uri,
                fileName = queryFileName(uri),
                pointAMs = null,
                pointBMs = null,
                durationMs = 0L,
                errorMessage = null,
            )
        }
        sendAbPointsToService(null, null)
        c.setMediaItem(MediaItem.fromUri(uri))
        c.prepare()
        c.play()
    }

    private fun queryFileName(uri: Uri): String? {
        val resolver = getApplication<Application>().contentResolver
        return resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIndex >= 0 && cursor.moveToFirst()) cursor.getString(nameIndex) else null
        }
    }

    fun playPause() {
        val c = controller ?: return
        if (c.playbackState == Player.STATE_ENDED) {
            c.seekTo(0)
            c.play()
            return
        }
        if (c.playWhenReady) c.pause() else c.play()
    }

    private fun refreshIsPlaying() {
        val c = controller ?: return
        _uiState.update { it.copy(isPlaying = c.playWhenReady && c.playbackState != Player.STATE_ENDED) }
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
        val pointA = _uiState.value.pointAMs
        if (pointA != null && position - pointA < MIN_GAP_MS) return
        _uiState.update { it.copy(pointBMs = position) }
        sendAbPointsToService(_uiState.value.pointAMs, position)
    }

    fun clearAb() {
        _uiState.update { it.copy(pointAMs = null, pointBMs = null) }
        sendAbPointsToService(null, null)
    }

    fun nudgeA(deltaMs: Long) {
        val state = _uiState.value
        val current = state.pointAMs ?: return
        val upperBound = (state.pointBMs ?: state.durationMs) - MIN_GAP_MS
        val newA = (current + deltaMs).coerceIn(0L, upperBound.coerceAtLeast(0L))
        _uiState.update { it.copy(pointAMs = newA) }
        sendAbPointsToService(newA, state.pointBMs)
    }

    fun nudgeB(deltaMs: Long) {
        val state = _uiState.value
        val current = state.pointBMs ?: return
        val lowerBound = (state.pointAMs ?: 0L) + MIN_GAP_MS
        val upperBound = state.durationMs.takeIf { it > 0 } ?: Long.MAX_VALUE
        val newB = (current + deltaMs).coerceIn(lowerBound, upperBound.coerceAtLeast(lowerBound))
        _uiState.update { it.copy(pointBMs = newB) }
        sendAbPointsToService(state.pointAMs, newB)
    }

    fun jumpToPreviousSegment() {
        val state = _uiState.value
        val a = state.pointAMs ?: return
        val b = state.pointBMs ?: return
        val width = b - a
        if (width <= 0) return
        val newA = (a - width).coerceAtLeast(0L)
        val newB = newA + width
        _uiState.update { it.copy(pointAMs = newA, pointBMs = newB) }
        sendAbPointsToService(newA, newB)
        controller?.seekTo(newA)
        controller?.play()
    }

    fun jumpToNextSegment() {
        val state = _uiState.value
        val a = state.pointAMs ?: return
        val b = state.pointBMs ?: return
        val width = b - a
        if (width <= 0) return
        val duration = state.durationMs
        val newB = if (duration > 0) (b + width).coerceAtMost(duration) else b + width
        val newA = (newB - width).coerceAtLeast(0L)
        _uiState.update { it.copy(pointAMs = newA, pointBMs = newB) }
        sendAbPointsToService(newA, newB)
        controller?.seekTo(newA)
        controller?.play()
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

    companion object {
        const val NUDGE_STEP_MS = 500L
    }
}
