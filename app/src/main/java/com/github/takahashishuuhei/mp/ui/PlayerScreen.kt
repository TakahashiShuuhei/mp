package com.github.takahashishuuhei.mp.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.ui.compose.PlayerSurface
import com.github.takahashishuuhei.mp.playback.PlayerViewModel
import com.github.takahashishuuhei.mp.ui.component.AbRepeatControls
import com.github.takahashishuuhei.mp.ui.component.PlaybackControlsRow
import com.github.takahashishuuhei.mp.ui.component.SeekBarWithMarkers
import com.github.takahashishuuhei.mp.ui.component.SpeedControl

@OptIn(ExperimentalMaterial3Api::class)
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

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = uiState.fileName ?: "mp",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    TextButton(onClick = { openFileLauncher.launch(arrayOf("video/*")) }) {
                        Text("開く")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "${formatMs(uiState.currentPositionMs)} / ${formatMs(uiState.durationMs)}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        SeekBarWithMarkers(
                            positionMs = uiState.currentPositionMs,
                            durationMs = uiState.durationMs,
                            pointAMs = uiState.pointAMs,
                            pointBMs = uiState.pointBMs,
                            onSeek = viewModel::seekTo,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    PlaybackControlsRow(
                        isPlaying = uiState.isPlaying,
                        onPlayPause = viewModel::playPause,
                    )
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AbRepeatControls(
                        pointAMs = uiState.pointAMs,
                        pointBMs = uiState.pointBMs,
                        onSetA = viewModel::setPointA,
                        onSetB = viewModel::setPointB,
                        onClear = viewModel::clearAb,
                        onNudgeAEarlier = { viewModel.nudgeA(-PlayerViewModel.NUDGE_STEP_MS) },
                        onNudgeALater = { viewModel.nudgeA(PlayerViewModel.NUDGE_STEP_MS) },
                        onNudgeBEarlier = { viewModel.nudgeB(-PlayerViewModel.NUDGE_STEP_MS) },
                        onNudgeBLater = { viewModel.nudgeB(PlayerViewModel.NUDGE_STEP_MS) },
                        onJumpPrevious = viewModel::jumpToPreviousSegment,
                        onJumpNext = viewModel::jumpToNextSegment,
                    )
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SpeedControl(
                        speed = uiState.speed,
                        onSpeedChange = viewModel::setSpeed,
                    )
                }
            }

            uiState.errorMessage?.let { message ->
                Snackbar {
                    Text(message)
                }
            }
        }
    }
}
