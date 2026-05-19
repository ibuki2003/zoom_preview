package dev.fuwa.zoompreview.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.fuwa.zoompreview.CameraViewModel
import dev.fuwa.zoompreview.maxSimZoom
import dev.fuwa.zoompreview.minSimZoom
import dev.fuwa.zoompreview.ui.components.CameraPreview
import dev.fuwa.zoompreview.ui.components.FovOverlay
import dev.fuwa.zoompreview.ui.components.InfoDisplay
import dev.fuwa.zoompreview.ui.components.TopToolbar
import dev.fuwa.zoompreview.ui.components.ZoomSlider
import kotlin.math.min

@Composable
fun CameraScreen(viewModel: CameraViewModel = viewModel()) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsState()
    val fovInfo by viewModel.fovInfo.collectAsState()

    val overlayRatioW = fovInfo?.overlayRatioW ?: 1f
    val overlayRatioH = fovInfo?.overlayRatioH ?: 1f

    // Screen AR and FILL_CENTER crop correction
    val configuration = LocalConfiguration.current
    val screenAR = configuration.screenWidthDp.toFloat() / configuration.screenHeightDp.toFloat()
    val cameraAR = if (uiState.detectedSensorPortraitH > 0f)
        uiState.detectedSensorPortraitW / uiState.detectedSensorPortraitH
    else screenAR
    val visibleFracW = min(1f, screenAR / cameraAR)
    val visibleFracH = min(1f, cameraAR / screenAR)

    // Camera zoom ratio sent to the physical camera (mode-dependent, NOT simulationZoom)
    val cameraZoom = uiState.previewMagnification.computeCameraZoom(overlayRatioW, visibleFracW)

    // Push cameraZoom to the hardware whenever it changes (enables optical lens switching)
    LaunchedEffect(cameraZoom) {
        viewModel.updateCameraZoom(cameraZoom)
    }

    // App-side scale-up when cameraZoom exceeds hardware max (digital zoom supplement)
    val hwClampedZoom = cameraZoom.coerceIn(uiState.cameraMinZoomRatio, uiState.cameraMaxZoomRatio)
    val appPreviewScale = if (uiState.cameraMaxZoomRatio > 0f) cameraZoom / hwClampedZoom else 1f

    // Screen overlay: simFOV / (camera-at-cameraZoom visible FOV)
    // = overlayRatioW (camera@1x) * cameraZoom / visibleFracW
    val screenOverlayW = (overlayRatioW * cameraZoom / visibleFracW).coerceIn(0f, 1f)
    val screenOverlayH = (overlayRatioH * cameraZoom / visibleFracH).coerceIn(0f, 1f)

    Box(modifier = Modifier.fillMaxSize()) {
        CameraPreview(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = appPreviewScale
                    scaleY = appPreviewScale
                },
            onPreviewViewCreated = { previewView ->
                viewModel.bindCamera(context, lifecycleOwner, previewView)
            },
        )

        FovOverlay(
            overlayRatioW = screenOverlayW,
            overlayRatioH = screenOverlayH,
            modifier = Modifier
                .fillMaxSize()
                .zIndex(1f),
        )

        TopToolbar(
            selectedSensor = uiState.selectedSensor,
            onSensorSelected = { viewModel.setSelectedSensor(it) },
            previewMagnification = uiState.previewMagnification,
            onMagnificationSelected = { viewModel.setPreviewMagnification(it) },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .zIndex(2f),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .zIndex(2f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            InfoDisplay(fovInfo = fovInfo)
            ZoomSlider(
                zoom = uiState.simulationZoom,
                minZoom = uiState.minSimZoom(),
                maxZoom = uiState.maxSimZoom(),
                minFocalLengthMm = uiState.minFocalLengthMm,
                onZoomChange = { viewModel.setSimulationZoom(it) },
            )
        }
    }
}
