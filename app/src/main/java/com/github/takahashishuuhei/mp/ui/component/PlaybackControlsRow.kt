package com.github.takahashishuuhei.mp.ui.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun PlaybackControlsRow(
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onPlayPause,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
    ) {
        Text(if (isPlaying) "一時停止" else "再生")
    }
}
