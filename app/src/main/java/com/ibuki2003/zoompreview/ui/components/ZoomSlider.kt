package dev.fuwa.zoompreview.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.ln

// Standard photography focal lengths for major tick labels
private val FOCAL_LENGTH_MAJOR_TICKS = listOf(
    14f, 16f, 20f, 24f, 28f, 35f, 50f, 70f, 85f, 100f,
    135f, 200f, 300f, 400f, 500f, 600f, 800f, 1000f,
)
private val LOG_MINOR_STEP = ln(1.26f)  // ~quarter stop (~0.23 log units)

@Composable
fun ZoomSlider(
    zoom: Float,
    minZoom: Float,
    maxZoom: Float,
    minFocalLengthMm: Float,
    onZoomChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pxPerLogUnit = with(androidx.compose.ui.platform.LocalDensity.current) { 200.dp.toPx() }
    val logMin = ln(minZoom.coerceAtLeast(1f))
    val logMax = ln(maxZoom.coerceAtLeast(minZoom + 0.001f))

    val logZoomAnim = remember { Animatable(ln(zoom.coerceAtLeast(1f))) }
    val scope = rememberCoroutineScope()
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = TextStyle(color = Color.White, fontSize = 11.sp)

    LaunchedEffect(logMax) {
        logZoomAnim.updateBounds(logMin, logMax)
    }

    // Sync externally driven changes without feedback loop
    LaunchedEffect(zoom) {
        val target = ln(zoom.coerceAtLeast(1f)).coerceIn(logMin, logMax)
        if (abs(logZoomAnim.value - target) > 0.005f) {
            logZoomAnim.snapTo(target)
        }
    }

    // Propagate all value changes (drag + fling) to parent
    LaunchedEffect(logZoomAnim) {
        snapshotFlow { logZoomAnim.value }
            .distinctUntilChanged()
            .collect { v -> onZoomChange(exp(v)) }
    }

    val logZoom = logZoomAnim.value  // read in composition to trigger redraw on animation tick
    val maxFocalMm = minFocalLengthMm * maxZoom

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .pointerInput(logMax) {
                val velocityTracker = VelocityTracker()
                detectHorizontalDragGestures(
                    onDragStart = {
                        scope.launch { logZoomAnim.stop() }
                        velocityTracker.resetTracking()
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        scope.launch {
                            logZoomAnim.snapTo(
                                (logZoomAnim.value - dragAmount / pxPerLogUnit)
                                    .coerceIn(logMin, logMax)
                            )
                        }
                    },
                    onDragEnd = {
                        val velocity = velocityTracker.calculateVelocity()
                        scope.launch {
                            logZoomAnim.animateDecay(
                                initialVelocity = -velocity.x / pxPerLogUnit,
                                animationSpec = exponentialDecay(frictionMultiplier = 2f),
                            )
                        }
                    },
                )
            }
    ) {
        val centerX = size.width / 2f
        val halfWidthLog = (size.width / 2f) / pxPerLogUnit

        // Minor ticks (evenly spaced in log-zoom space)
        var minorLog = ceil((logZoom - halfWidthLog - LOG_MINOR_STEP) / LOG_MINOR_STEP) * LOG_MINOR_STEP
        while (minorLog <= logZoom + halfWidthLog + LOG_MINOR_STEP) {
            if (minorLog in logMin..logMax) {
                val x = centerX + (minorLog - logZoom) * pxPerLogUnit
                drawLine(
                    color = Color.White.copy(alpha = 0.4f),
                    start = Offset(x, size.height * 0.58f),
                    end = Offset(x, size.height * 0.88f),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            minorLog += LOG_MINOR_STEP
        }

        // Major ticks at standard focal lengths (only when camera info is available)
        if (minFocalLengthMm > 0f) {
            val minFocalMm = minZoom * minFocalLengthMm
            for (focalMm in FOCAL_LENGTH_MAJOR_TICKS) {
                if (focalMm < minFocalMm * 0.99f || focalMm > maxFocalMm * 1.01f) continue
                val logT = ln(focalMm / minFocalLengthMm)  // == ln(zoom for this focal)
                val x = centerX + (logT - logZoom) * pxPerLogUnit
                if (x < -80f || x > size.width + 80f) continue

                drawLine(
                    color = Color.White.copy(alpha = 0.85f),
                    start = Offset(x, size.height * 0.28f),
                    end = Offset(x, size.height * 0.88f),
                    strokeWidth = 2.dp.toPx(),
                )

                val label = "${focalMm.toInt()}mm"
                val measured = textMeasurer.measure(label, labelStyle)
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(x - measured.size.width / 2f, 2f),
                )
            }
        }

        // Center indicator line
        drawLine(
            color = Color.Yellow.copy(alpha = 0.9f),
            start = Offset(centerX, 0f),
            end = Offset(centerX, size.height),
            strokeWidth = 2.dp.toPx(),
        )
    }
}
