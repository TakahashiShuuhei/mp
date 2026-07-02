package com.github.takahashishuuhei.mp.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.takahashishuuhei.mp.ui.formatMs

@Composable
fun AbRepeatControls(
    pointAMs: Long?,
    pointBMs: Long?,
    onSetA: () -> Unit,
    onSetB: () -> Unit,
    onClear: () -> Unit,
    onNudgeAEarlier: () -> Unit,
    onNudgeALater: () -> Unit,
    onNudgeBEarlier: () -> Unit,
    onNudgeBLater: () -> Unit,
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
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            OutlinedButton(onClick = onSetA) {
                Text(if (hasA) "A: ${formatMs(pointAMs!!)}" else "A点セット")
            }
            OutlinedButton(onClick = onSetB) {
                Text(if (hasB) "B: ${formatMs(pointBMs!!)}" else "B点セット")
            }
            TextButton(onClick = onClear) {
                Text("クリア")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("A", modifier = Modifier.width(16.dp))
            OutlinedButton(onClick = onNudgeAEarlier, enabled = hasA, modifier = Modifier.weight(1f)) {
                Text("-0.5s")
            }
            OutlinedButton(onClick = onNudgeALater, enabled = hasA, modifier = Modifier.weight(1f)) {
                Text("+0.5s")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("B", modifier = Modifier.width(16.dp))
            OutlinedButton(onClick = onNudgeBEarlier, enabled = hasB, modifier = Modifier.weight(1f)) {
                Text("-0.5s")
            }
            OutlinedButton(onClick = onNudgeBLater, enabled = hasB, modifier = Modifier.weight(1f)) {
                Text("+0.5s")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onJumpPrevious,
                enabled = hasSegment,
                modifier = Modifier.weight(1f),
            ) {
                Text("<< 前のセリフ")
            }
            OutlinedButton(
                onClick = onJumpNext,
                enabled = hasSegment,
                modifier = Modifier.weight(1f),
            ) {
                Text("次のセリフ >>")
            }
        }
    }
}
