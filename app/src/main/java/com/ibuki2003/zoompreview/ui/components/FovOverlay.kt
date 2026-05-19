package dev.fuwa.zoompreview.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun FovOverlay(
    overlayRatioW: Float,
    overlayRatioH: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val rw = size.width * overlayRatioW.coerceIn(0f, 1f)
        val rh = size.height * overlayRatioH.coerceIn(0f, 1f)
        val left = (size.width - rw) / 2f
        val top = (size.height - rh) / 2f

        if (overlayRatioW < 1f || overlayRatioH < 1f) {
            // EvenOdd fill punches a transparent hole in the center
            val dimPath = Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(Offset.Zero, size))
                addRect(Rect(Offset(left, top), Size(rw, rh)))
            }
            drawPath(dimPath, color = Color(0x88000000u.toInt()))

            drawRect(
                color = Color.White.copy(alpha = 0.8f),
                topLeft = Offset(left, top),
                size = Size(rw, rh),
                style = Stroke(width = 2.dp.toPx()),
            )
        }
    }
}
