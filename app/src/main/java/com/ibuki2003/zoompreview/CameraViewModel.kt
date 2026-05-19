package dev.fuwa.zoompreview

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.fuwa.zoompreview.model.FovInfo
import dev.fuwa.zoompreview.model.PreviewMagnification
import dev.fuwa.zoompreview.model.SENSOR_PRESETS
import dev.fuwa.zoompreview.model.SensorSize
import dev.fuwa.zoompreview.model.computeFov
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class UiState(
    val minFocalLengthMm: Float = 0f,
    val detectedSensorPortraitW: Float = 0f,
    val detectedSensorPortraitH: Float = 0f,
    val simulationZoom: Float = 1f,
    val selectedSensor: SensorSize = SENSOR_PRESETS[4], // 1/1.28" default
    val previewMagnification: PreviewMagnification = PreviewMagnification.FovScale1x,
    val cameraMinZoomRatio: Float = 1f,
    val cameraMaxZoomRatio: Float = 1f,
)

/** Minimum simulation zoom for given sensor selection (overlay hits full frame at this value). */
fun UiState.minSimZoom(): Float =
    if (detectedSensorPortraitW > 0f)
        (selectedSensor.heightMm / detectedSensorPortraitW).coerceAtLeast(1f)
    else 1f

/** Maximum simulation zoom: 1000 mm focal length regardless of sensor. */
fun UiState.maxSimZoom(): Float =
    if (minFocalLengthMm > 0f) (1000f / minFocalLengthMm).coerceAtLeast(minSimZoom()) else 10f

class CameraViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState

    private var boundCamera: Camera? = null

    val fovInfo: StateFlow<FovInfo?> = _uiState.map { state ->
        if (state.minFocalLengthMm <= 0f) return@map null
        computeFov(
            minFocalLengthMm = state.minFocalLengthMm,
            detectedSensorPortraitW = state.detectedSensorPortraitW,
            detectedSensorPortraitH = state.detectedSensorPortraitH,
            simulationZoom = state.simulationZoom,
            selectedSensor = state.selectedSensor,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun bindCamera(context: Context, lifecycleOwner: LifecycleOwner, previewView: PreviewView) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            try {
                cameraProvider.unbindAll()
                val camera = cameraProvider.bindToLifecycle(
                    lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview
                )
                boundCamera = camera

                // Observe zoom state to capture hardware min/max zoom ratios
                camera.cameraInfo.zoomState.observeForever { zoomState ->
                    _uiState.update { it.copy(
                        cameraMinZoomRatio = zoomState.minZoomRatio,
                        cameraMaxZoomRatio = zoomState.maxZoomRatio,
                    ) }
                }

                val cam2Info = Camera2CameraInfo.from(camera.cameraInfo)
                val focalLengths = cam2Info.getCameraCharacteristic(
                    CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS
                )
                val sensorSize = cam2Info.getCameraCharacteristic(
                    CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE
                )
                val sensorOrientation = cam2Info.getCameraCharacteristic(
                    CameraCharacteristics.SENSOR_ORIENTATION
                ) ?: 0

                val minFocal = focalLengths?.minOrNull() ?: 0f
                val sensorW = sensorSize?.width ?: 0f
                val sensorH = sensorSize?.height ?: 0f

                val (portraitW, portraitH) = if (sensorOrientation == 90 || sensorOrientation == 270)
                    Pair(sensorH, sensorW) else Pair(sensorW, sensorH)

                _uiState.update { state ->
                    val updated = state.copy(
                        minFocalLengthMm = minFocal,
                        detectedSensorPortraitW = portraitW,
                        detectedSensorPortraitH = portraitH,
                    )
                    updated.copy(simulationZoom = state.simulationZoom.coerceAtLeast(updated.minSimZoom()))
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    /** Called from UI with the computed camera zoom ratio (mode-dependent, not simulationZoom). */
    fun updateCameraZoom(zoom: Float) {
        val info = boundCamera?.cameraInfo ?: return
        val zoomState = info.zoomState.value ?: return
        val clamped = zoom.coerceIn(zoomState.minZoomRatio, zoomState.maxZoomRatio)
        boundCamera?.cameraControl?.setZoomRatio(clamped)
    }

    fun setSimulationZoom(zoom: Float) {
        _uiState.update { it.copy(simulationZoom = zoom) }
        // cameraZoom is managed by the UI based on the selected mode; slider does not touch the camera
    }

    fun setSelectedSensor(sensor: SensorSize) {
        _uiState.update { state ->
            val updated = state.copy(selectedSensor = sensor)
            updated.copy(simulationZoom = state.simulationZoom.coerceAtLeast(updated.minSimZoom()))
        }
    }

    fun setPreviewMagnification(mag: PreviewMagnification) {
        _uiState.update { it.copy(previewMagnification = mag) }
    }
}
