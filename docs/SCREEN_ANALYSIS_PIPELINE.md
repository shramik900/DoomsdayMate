# Live game-screen analysis

## Current Android pipeline

`MediaProjection` / `ImageReader` captures the display. The capture service applies `OverlayMasker` using the saved screen-space bounds of the DLSMate bubble and expanded panel. It targets a 400 ms minimum frame interval and keeps one combined frame in flight.

Each accepted frame is copied once for the icon worker:
- OCR continues through ML Kit + Russian Tesseract on the OCR executor.
- YOLO inference runs on a separate single-thread executor using TensorFlow Lite.
- OCR regions and icon boxes are joined by `ScreenStateAggregator`.
- The aggregator confirms detections after two consecutive analyzed frames.
- A structured JSON snapshot is broadcast to the native overlay.

## YOLO model requirement

The app contains a TFLite adapter, not trained game-specific weights. To activate icon classification, provide:

`native/app/src/main/assets/models/dls_icons_yolo.tflite`

The model must use the contract described in `native/app/src/main/assets/models/README.md`, and its class order must exactly match `dls_icons_labels.txt`. The current labels are an initial annotation taxonomy, not a substitute for training data. Until the model is installed, OCR and screen-state aggregation continue, but YOLO detections remain empty.

## Flutter integration status

The repository has a Dart UI under `lib/` and a separate native Android application under `native/app/`. There is no Flutter Android host directory or Flutter embedding dependency in the current native Gradle application. Therefore the Dart `ScreenStateBridge` defines the EventChannel contract and the Flutter dashboard has a consumer, but the Android EventChannel producer is not yet wired into a FlutterEngine. The current working live data path is Android service -> package-scoped broadcast -> native overlay.

To complete live Flutter transport, first establish a Flutter Android host/engine in the APK build, then register `EventChannel('doomsdaymate/screen_state')` and forward the same ScreenState map emitted by the capture service. Do not claim Flutter live streaming until that host integration is built and exercised.

## Device validation

CI compilation cannot verify MediaProjection permissions, actual overlay coordinate alignment, model inference speed, or thermal behavior. Test on the target Android device with the helper panel both expanded and collapsed. Confirm the black mask follows the bubble/panel after dragging and that the frame rate remains bounded under load.
