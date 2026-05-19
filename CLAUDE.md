# CLAUDE.md

スマホカメラを用いて、ズームしたときの焦点距離の目安を得るアプリ。

- 起動するとカメラの画像を全画面で表示する
- 画面上には、ズームスライダ、ツールバー { プレビュー倍率選択, センササイズ選択, (将来さらに増えるかも) }, 情報表示(プレビュー中の焦点距離など)
  - 要素を直接画像にオーバーレイする感じで
  - アイコンによるシンプルなボタンが好ましい
- 焦点距離に対応する画角を示すオーバーレイ(矩形の外側がdimするやつ)
- プレビュー倍率は、画面全体に表示する画像サイズをどうするか決めるもの。スマホ実ズーム基準で1x, 3x、画角基準で1x, 0.5xを選べるようにしておき、ただし表示は実ズームでの最広角とシミュレーション画角の範囲でcropして表示が破綻しないようにしておく

## Build

```bash
./gradlew assembleDebug
```

No unit tests exist in this project. Type-checking via compilation is the verification step.

## Architecture

This is a single-Activity Jetpack Compose + CameraX Android app. The app lets users simulate any focal length / sensor size combination and see the resulting field of view as an overlay rectangle on the live camera preview.

### Two independent "zoom" concepts

| Variable | What it is | Who controls it |
|---|---|---|
| `simulationZoom` | Simulated focal length multiplier (1× = min focal length) | Slider in UI |
| `cameraZoom` | Physical camera zoom ratio sent to `CameraControl.setZoomRatio()` | Derived from `PreviewMagnification` mode |

**`simulationZoom` must never be passed to the camera.** It only drives `computeFov()` and the overlay rectangle.

### Data flow

```
Slider → simulationZoom ──► computeFov() → FovInfo (overlayRatioW/H, fovDeg, equiv35mm)
                                               │
PreviewMagnification mode ──► computeCameraZoom(overlayRatioW, visibleFracW)
                                               │
                                               ├─► setZoomRatio()  (physical camera, enables optical lens switching)
                                               └─► screenOverlayW/H = overlayRatioW * cameraZoom / visibleFracW
```

### Overlay geometry

The camera preview uses `FILL_CENTER` (centerCrop), which may crop one dimension. The correction factor:

```
visibleFracW = min(1, screenAR / cameraAR)   // fraction of camera H-FOV actually on screen
visibleFracH = min(1, cameraAR / screenAR)
screenOverlayW = overlayRatioW * cameraZoom / visibleFracW   // clamp [0,1]
```

`overlayRatioW` in `FovInfo` is always computed with camera at base zoom (using `minFocalLengthMm`).

### Sensor orientation

`SENSOR_INFO_PHYSICAL_SIZE` returns landscape (width > height). For `SENSOR_ORIENTATION` = 90 or 270 (typical rear camera), swap W/H to get portrait-display dimensions:
- `portraitW` (screen horizontal) = landscape height (shorter)
- `portraitH` (screen vertical) = landscape width (longer)

The same swap applies to `SensorSize` presets: `simPortraitW = selectedSensor.heightMm`.

### PreviewMagnification modes

- `RealZoom1x` / `RealZoom3x`: fixed `cameraZoom` (1f or 3f); overlay rect moves with `simulationZoom`
- `FovScale1x`: `cameraZoom = visibleFracW / overlayRatioW`; overlay rect fills screen width
- `FovScale0_5x`: `cameraZoom = 0.5 * visibleFracW / overlayRatioW`

### Key files

- `model/SensorSize.kt` — `SensorSize` data class, `SENSOR_PRESETS`, `computeFov()`
- `model/PreviewMagnification.kt` — `computeCameraZoom(overlayRatioW, visibleFracW)`
- `CameraViewModel.kt` — CameraX binding, `Camera2CameraInfo` characteristic extraction, `updateCameraZoom()`
- `ui/CameraScreen.kt` — all geometry computation (`visibleFrac`, `cameraZoom`, `screenOverlay`), `LaunchedEffect` for camera zoom, layout
- `ui/components/FovOverlay.kt` — `PathFillType.EvenOdd` dim + cutout (no `BlendMode.Clear` / offscreen layer needed)
