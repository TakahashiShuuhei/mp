package com.github.takahashishuuhei.mp.ui

import android.net.Uri
import androidx.media3.common.Player

data class PlayerUiState(
    val isConnected: Boolean = false,
    val videoUri: Uri? = null,
    val fileName: String? = null,
    val isPlaying: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val pointAMs: Long? = null,
    val pointBMs: Long? = null,
    val speed: Float = 1.0f,
    val playbackState: Int = Player.STATE_IDLE,
    val errorMessage: String? = null,
)
