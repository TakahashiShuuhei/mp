package com.github.takahashishuuhei.mp.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.filled.KeyboardDoubleArrowRight
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.takahashishuuhei.mp.ui.formatMs

private const val LARGE_STEP_MS = 500L
private const val SMALL_STEP_MS = 200L

@Composable
fun AbRepeatControls(
    pointAMs: Long?,
    pointBMs: Long?,
    onSetA: () -> Unit,
    onSetB: () -> Unit,
    onClear: () -> Unit,
    onNudgeA: (deltaMs: Long) -> Unit,
    onNudgeB: (deltaMs: Long) -> Unit,
    onJumpPrevious: () -> Unit,
    onJumpNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasA = pointAMs != null
    val hasB = pointBMs != null
    val hasSegment = hasA && hasB && pointBMs!! > pointAMs!!

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "A ${pointAMs?.let { formatMs(it) } ?: "--:--"}",
                color = PointAColor,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "B ${pointBMs?.let { formatMs(it) } ?: "--:--"}",
                color = PointBColor,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onClear) {
                Icon(Icons.Filled.Clear, contentDescription = "クリア")
            }
        }

        AbPointNudgeRow(
            label = "A",
            enabled = hasA,
            onSet = onSetA,
            onNudge = onNudgeA,
        )
        AbPointNudgeRow(
            label = "B",
            enabled = hasB,
            onSet = onSetB,
            onNudge = onNudgeB,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onJumpPrevious,
                enabled = hasSegment,
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = null)
                Text("前のセリフ")
            }
            OutlinedButton(
                onClick = onJumpNext,
                enabled = hasSegment,
                modifier = Modifier.weight(1f),
            ) {
                Text("次のセリフ")
                Icon(Icons.Filled.SkipNext, contentDescription = null)
            }
        }
    }
}

@Composable
private fun AbPointNudgeRow(
    label: String,
    enabled: Boolean,
    onSet: () -> Unit,
    onNudge: (deltaMs: Long) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IconButton(onClick = { onNudge(-LARGE_STEP_MS) }, enabled = enabled, modifier = Modifier.weight(1f)) {
            Icon(Icons.Filled.KeyboardDoubleArrowLeft, contentDescription = "$label -0.5秒")
        }
        IconButton(onClick = { onNudge(-SMALL_STEP_MS) }, enabled = enabled, modifier = Modifier.weight(1f)) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "$label -0.2秒")
        }
        FilledTonalButton(onClick = onSet, modifier = Modifier.weight(1f)) {
            Text(label)
        }
        IconButton(onClick = { onNudge(SMALL_STEP_MS) }, enabled = enabled, modifier = Modifier.weight(1f)) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "$label +0.2秒")
        }
        IconButton(onClick = { onNudge(LARGE_STEP_MS) }, enabled = enabled, modifier = Modifier.weight(1f)) {
            Icon(Icons.Filled.KeyboardDoubleArrowRight, contentDescription = "$label +0.5秒")
        }
    }
}
