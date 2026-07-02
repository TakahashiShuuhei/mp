package com.github.takahashishuuhei.mp.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.ui.compose.PlayerSurface
import com.github.takahashishuuhei.mp.playback.PlayerViewModel
import com.github.takahashishuuhei.mp.ui.component.AbRepeatControls
import com.github.takahashishuuhei.mp.ui.component.PlaybackControlsRow
import com.github.takahashishuuhei.mp.ui.component.SeekBarWithMarkers
import com.github.takahashishuuhei.mp.ui.component.SpeedControl

@Composable
fun PlayerScreen(
    modifier: Modifier = Modifier,
    viewModel: PlayerViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val player by viewModel.player.collectAsStateWithLifecycle()

    val openFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        uri?.let { viewModel.openVideo(it) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f),
            contentAlignment = Alignment.Center,
        ) {
            val currentPlayer = player
            if (currentPlayer != null && uiState.videoUri != null) {
                PlayerSurface(player = currentPlayer, modifier = Modifier.fillMaxSize())
            } else {
                Text("動画を開いてください")
            }
        }

        Text("${formatMs(uiState.currentPositionMs)} / ${formatMs(uiState.durationMs)}")

        SeekBarWithMarkers(
            positionMs = uiState.currentPositionMs,
            durationMs = uiState.durationMs,
            pointAMs = uiState.pointAMs,
            pointBMs = uiState.pointBMs,
            onSeek = viewModel::seekTo,
        )

        PlaybackControlsRow(
            isPlaying = uiState.isPlaying,
            onOpenFile = { openFileLauncher.launch(arrayOf("video/*")) },
            onPlayPause = viewModel::playPause,
        )

        AbRepeatControls(
            pointAMs = uiState.pointAMs,
            pointBMs = uiState.pointBMs,
            onSetA = viewModel::setPointA,
            onSetB = viewModel::setPointB,
            onClear = viewModel::clearAb,
        )

        SpeedControl(
            speed = uiState.speed,
            onSpeedChange = viewModel::setSpeed,
        )

        uiState.errorMessage?.let { message ->
            Snackbar {
                Text(message)
            }
        }
    }
}
