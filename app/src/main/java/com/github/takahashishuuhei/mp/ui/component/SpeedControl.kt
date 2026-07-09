package com.github.takahashishuuhei.mp.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.util.Locale

private const val MIN_SPEED = 0.2f
private const val MAX_SPEED = 2.0f
private const val SPEED_STEP = 0.05f

// (MAX_SPEED - MIN_SPEED) / 0.05 step size, minus the two endpoints.
private const val SPEED_SLIDER_STEPS = 35

@Composable
fun SpeedControl(
    speed: Float,
    onSpeedChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(String.format(Locale.US, "再生速度: %.2fx", speed))
            IconButton(onClick = { onSpeedChange(1.0f) }) {
                Icon(Icons.Filled.RestartAlt, contentDescription = "速度をリセット")
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(onClick = { onSpeedChange((speed - SPEED_STEP).coerceIn(MIN_SPEED, MAX_SPEED)) }) {
                Icon(Icons.Filled.Remove, contentDescription = "0.05倍遅く")
            }
            Slider(
                value = speed,
                onValueChange = onSpeedChange,
                valueRange = MIN_SPEED..MAX_SPEED,
                steps = SPEED_SLIDER_STEPS,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(onClick = { onSpeedChange((speed + SPEED_STEP).coerceIn(MIN_SPEED, MAX_SPEED)) }) {
                Icon(Icons.Filled.Add, contentDescription = "0.05倍速く")
            }
        }
    }
}
