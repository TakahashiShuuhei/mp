package com.github.takahashishuuhei.mp.ui.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope

private val PointAColor = Color(0xFF4CAF50)
private val PointBColor = Color(0xFFF44336)

@Composable
fun SeekBarWithMarkers(
    positionMs: Long,
    durationMs: Long,
    pointAMs: Long?,
    pointBMs: Long?,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val duration = durationMs.coerceAtLeast(1L)
    Slider(
        value = positionMs.coerceIn(0L, duration).toFloat(),
        onValueChange = { onSeek(it.toLong()) },
        valueRange = 0f..duration.toFloat(),
        modifier = modifier
            .fillMaxWidth()
            .drawWithContent {
                drawContent()
                pointAMs?.let { drawAbMarker(it, duration, PointAColor) }
                pointBMs?.let { drawAbMarker(it, duration, PointBColor) }
            },
    )
}

private fun DrawScope.drawAbMarker(pointMs: Long, durationMs: Long, color: Color) {
    val fraction = (pointMs.toFloat() / durationMs).coerceIn(0f, 1f)
    val x = size.width * fraction
    drawLine(
        color = color,
        start = Offset(x, 0f),
        end = Offset(x, size.height),
        strokeWidth = 4f,
    )
}
