package dev.fuwa.zoompreview.model

import kotlin.math.atan
import kotlin.math.sqrt
import kotlin.math.tan

// widthMm/heightMm are landscape-orientation physical dimensions (widthMm > heightMm).
// In portrait display: heightMm → horizontal FOV, widthMm → vertical FOV.
data class SensorSize(val label: String, val widthMm: Float, val heightMm: Float)

val SENSOR_PRESETS: List<SensorSize> = listOf(
    SensorSize("1/4\"",    3.20f,  2.40f),
    SensorSize("1/3.2\"",  4.54f,  3.42f),
    SensorSize("1/2.55\"", 5.76f,  4.29f),
    SensorSize("1/1.7\"",  7.60f,  5.70f),
    SensorSize("1/1.28\"", 9.60f,  7.20f),
    SensorSize("1\"",     13.20f,  8.80f),
    SensorSize("M4/3",    17.30f, 13.00f),
    SensorSize("APS-C",   23.50f, 15.60f),
    SensorSize("35mm FF", 36.00f, 24.00f),
)

data class FovInfo(
    val focalLengthMm: Float,
    val fovHDeg: Float,
    val fovVDeg: Float,
    // ratio of simulated FOV to camera-at-base-zoom FOV; clamp [0,1]
    val overlayRatioW: Float,
    val overlayRatioH: Float,
    val equiv35mm: Float,
)

fun computeFov(
    minFocalLengthMm: Float,            // camera focal length at base zoom
    detectedSensorPortraitW: Float,     // camera sensor portrait horizontal (landscape height)
    detectedSensorPortraitH: Float,     // camera sensor portrait vertical   (landscape width)
    simulationZoom: Float,
    selectedSensor: SensorSize,
): FovInfo {
    val focalLengthMm = minFocalLengthMm * simulationZoom

    // Portrait orientation: landscape-height → horizontal, landscape-width → vertical
    val simPortraitW = selectedSensor.heightMm
    val simPortraitH = selectedSensor.widthMm

    // Simulated FOV at simulationZoom
    val fovH = 2.0 * atan(simPortraitW / (2.0 * focalLengthMm))
    val fovV = 2.0 * atan(simPortraitH / (2.0 * focalLengthMm))

    // Camera FOV at base zoom (minFocalLengthMm); overlay shows simulated crop within camera view
    val camW = detectedSensorPortraitW.takeIf { it > 0f } ?: 1f
    val camH = detectedSensorPortraitH.takeIf { it > 0f } ?: 1f
    val camFovH = 2.0 * atan(camW / (2.0 * minFocalLengthMm))
    val camFovV = 2.0 * atan(camH / (2.0 * minFocalLengthMm))

    val overlayRatioW = (tan(fovH / 2.0) / tan(camFovH / 2.0)).toFloat().coerceIn(0f, 1f)
    val overlayRatioH = (tan(fovV / 2.0) / tan(camFovV / 2.0)).toFloat().coerceIn(0f, 1f)

    val diagSensor = sqrt(simPortraitW * simPortraitW + simPortraitH * simPortraitH).toDouble()
    val diagFF = sqrt(24.0 * 24.0 + 36.0 * 36.0)
    val equiv35mm = (focalLengthMm * diagFF / diagSensor).toFloat()

    return FovInfo(
        focalLengthMm = focalLengthMm,
        fovHDeg = Math.toDegrees(fovH).toFloat(),
        fovVDeg = Math.toDegrees(fovV).toFloat(),
        overlayRatioW = overlayRatioW,
        overlayRatioH = overlayRatioH,
        equiv35mm = equiv35mm,
    )
}
