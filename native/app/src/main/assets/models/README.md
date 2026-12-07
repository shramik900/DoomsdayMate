# Doomsday icon detector model

Runtime: TensorFlow Lite YOLOv8/YOLO11 adapter in `YoloIconDetector.kt`.

Expected model path:
`native/app/src/main/assets/models/dls_icons_yolo.tflite`

Expected labels path:
`native/app/src/main/assets/models/dls_icons_labels.txt`

The 24 labels in `dls_icons_labels.txt` must exactly match the class-channel order in `training/data.yaml`. They form the minimum two-signal vocabulary for 12 visual screen profiles. The list is an annotation taxonomy, not a trained model; each class still needs verified examples from real Doomsday: Last Survivors screenshots.

Expected input/output contract:
- Input: float32 RGB [1, 640, 640, 3], values normalized to [0,1].
- Output: YOLO detection tensor [1, 4 + class_count, N] or [1, N, 4 + class_count].
- Output boxes are decoded into captured-screen pixel coordinates.
- Confidence threshold: 0.35; class-wise NMS IoU: 0.45.

Until a compatible trained `dls_icons_yolo.tflite` is supplied, the detector intentionally returns no detections and the app reports visual detection as unavailable. OCR and screen capture continue normally. Run `training/train_export.py` after collecting and validating the annotated dataset; it exports the model and rewrites this label file in the exact training order.
