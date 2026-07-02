package com.github.takahashishuuhei.mp.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        OutlinedButton(onClick = onSetA) {
            Text(if (pointAMs != null) "A: ${formatMs(pointAMs)}" else "A点セット")
        }
        OutlinedButton(onClick = onSetB) {
            Text(if (pointBMs != null) "B: ${formatMs(pointBMs)}" else "B点セット")
        }
        TextButton(onClick = onClear) {
            Text("クリア")
        }
    }
}
