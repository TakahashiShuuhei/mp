package com.github.takahashishuuhei.mp.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import java.util.Locale

private const val MIN_SPEED = 0.4f
private const val MAX_SPEED = 2.0f

// (MAX_SPEED - MIN_SPEED) / 0.05 step size, minus the two endpoints.
private const val SPEED_SLIDER_STEPS = 31

@Composable
fun SpeedControl(
    speed: Float,
    onSpeedChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(String.format(Locale.US, "再生速度: %.2fx", speed))
            TextButton(onClick = { onSpeedChange(1.0f) }) {
                Text("リセット")
            }
        }
        Slider(
            value = speed,
            onValueChange = onSpeedChange,
            valueRange = MIN_SPEED..MAX_SPEED,
            steps = SPEED_SLIDER_STEPS,
        )
    }
}
