# DLS dataset annotation guide

## Capture policy

Prefer fresh screenshots captured by the project owner from the actual installed game. Capture each screen at native resolution and retain the original untouched file. Record game version, locale, device, resolution, UI scale, screen name, capture date, and consent/ownership. Do not scrape private groups or bypass access controls.

Public wiki/social/video images may guide taxonomy and discovery, but do not enter the train/val/test folders unless the individual file's license and reuse rights are verified.

## Initial classes (IDs must remain stable)

0. radar_event_marker
1. trash_event_marker
2. vehicle_marker
3. march_marker
4. resource_marker
5. player_avatar
6. notification_badge
7. action_button

This is a provisional list, not proof that each class is present or visually separable. Review it against actual game captures before annotation. If the task is icon localization, annotate tight boxes around each visible target icon. Do not label whole panels as icons.

## File naming and labels

Use paired files:
- `raw/images/<capture-group>__<frame>.png`
- `raw/labels/<capture-group>__<frame>.txt`

YOLO rows: `class_id center_x center_y width height`, all coordinates normalized to 0..1. Empty label files are valid negative frames. Exclude ambiguous, occluded, or unreadable objects rather than guessing.

## Dataset split and leakage control

Run `python prepare_dataset.py --raw raw --out dataset --classes 8`. Frames sharing the prefix before `__` are kept in the same split. Aim for at least 3 independent capture groups and more than 10 labeled frames; for a production model, collect substantially more varied examples per class and ensure every class occurs in train and validation. Inspect `dataset/manifest.csv` and check for duplicate/near-duplicate frames manually.

## Quality gate before training

- Every class has enough varied positive examples.
- Validation and test contain independent capture sessions/devices where possible.
- Negative frames cover confusing backgrounds and visually similar controls.
- No screenshot is resized/cropped differently between image and annotation.
- Rights status is approved for every external image.
- Per-class precision/recall and false positives are reviewed.
- Test set is not used for tuning.

No model is produced by this preparation step. Train only after real images and labels exist.
