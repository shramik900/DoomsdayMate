# Doomsday icon detector model

Runtime: TensorFlow Lite YOLOv8/YOLO11 adapter in `YoloIconDetector.kt`.

Expected model path:
`native/app/src/main/assets/models/dls_icons_yolo.tflite`

Expected labels path:
`native/app/src/main/assets/models/dls_icons_labels.txt`

The label order must exactly match the class-channel order used when training/exporting the model. The current list is an initial annotation taxonomy only; it is not a trained model and must be reviewed against a labeled Doomsday: Last Survivors dataset before training.

Expected input/output contract:
- Input: float32 RGB [1, 640, 640, 3], values normalized to [0,1].
- Output: YOLO detection tensor [1, 4 + class_count, N] or [1, N, 4 + class_count].
- Output boxes are decoded into captured-screen pixel coordinates.
- Confidence threshold: 0.35; class-wise NMS IoU: 0.45.

Until a compatible trained `dls_icons_yolo.tflite` is supplied, the detector intentionally returns no detections. OCR and screen capture continue normally.
