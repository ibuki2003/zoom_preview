package dev.fuwa.zoompreview.model

enum class PreviewMagnification(val label: String) {
    RealZoom1x("1x (real)"),
    RealZoom3x("3x (real)"),
    FovScale1x("Fit (1x)"),
    FovScale0_5x("Fit (0.5x)"),
    ;

    /**
     * Returns the zoom ratio to send to the physical camera.
     * visibleFracW: fraction of camera sensor width visible on screen due to FILL_CENTER crop.
     * overlayRatioW: simulated FOV / camera-at-1x FOV (width direction).
     */
    fun computeCameraZoom(overlayRatioW: Float, visibleFracW: Float): Float = when (this) {
        RealZoom1x -> 1f
        RealZoom3x -> 3f
        // Zoom camera so the simulated FOV fills the screen width exactly
        FovScale1x -> (visibleFracW / overlayRatioW.coerceAtLeast(0.01f)).coerceAtLeast(1f)
        FovScale0_5x -> (0.5f * visibleFracW / overlayRatioW.coerceAtLeast(0.01f)).coerceAtLeast(1f)
    }
}
