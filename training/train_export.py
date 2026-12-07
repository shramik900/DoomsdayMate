#!/usr/bin/env python3
"""Validate annotated game screenshots, train YOLO, and export the matching TFLite labels/model."""
from __future__ import annotations

import argparse
import math
import shutil
from pathlib import Path

import yaml
from ultralytics import YOLO

IMAGE_SUFFIXES = {".jpg", ".jpeg", ".png", ".webp"}


def load_class_names(data_file: Path) -> tuple[dict, list[str]]:
    config = yaml.safe_load(data_file.read_text(encoding="utf-8"))
    raw_names = config.get("names")
    if isinstance(raw_names, dict):
        indexed = sorted((int(index), str(name)) for index, name in raw_names.items())
        if [index for index, _ in indexed] != list(range(len(indexed))):
            raise SystemExit("Class IDs in data.yaml must be contiguous and start at 0.")
        names = [name for _, name in indexed]
    elif isinstance(raw_names, list):
        names = [str(name) for name in raw_names]
    else:
        raise SystemExit("data.yaml must define 'names' as a list or indexed mapping.")
    if not names or any(not name.strip() for name in names):
        raise SystemExit("data.yaml contains an empty class list or class name.")
    if len(set(names)) != len(names):
        raise SystemExit("data.yaml contains duplicate class names.")
    return config, names


def validate_dataset(data_file: Path, config: dict, class_names: list[str]) -> None:
    configured_root = Path(config.get("path", "."))
    dataset_root = configured_root if configured_root.is_absolute() else (data_file.parent / configured_root).resolve()
    for split in ("train", "val"):
        configured_images = Path(config.get(split, ""))
        if not str(configured_images):
            raise SystemExit(f"Dataset split '{split}' is not configured in data.yaml.")
        image_dir = configured_images if configured_images.is_absolute() else dataset_root / configured_images
        if not image_dir.is_dir():
            raise SystemExit(f"{split} images directory is missing: {image_dir}")
        images = sorted(path for path in image_dir.rglob("*") if path.is_file() and path.suffix.lower() in IMAGE_SUFFIXES)
        if not images:
            raise SystemExit(f"No images found for {split}: {image_dir}")

        # Ultralytics YOLO layout: dataset/images/<split> -> dataset/labels/<split>.
        label_dir = dataset_root / "labels" / image_dir.name
        observed_classes: set[int] = set()
        for image in images:
            label_file = label_dir / f"{image.stem}.txt"
            if not label_file.is_file():
                raise SystemExit(f"Missing annotation file for {image}: {label_file}")
            for line_number, line in enumerate(label_file.read_text(encoding="utf-8").splitlines(), start=1):
                if not line.strip():
                    continue
                parts = line.split()
                if len(parts) != 5:
                    raise SystemExit(f"Invalid YOLO annotation at {label_file}:{line_number}; expected 5 values.")
                try:
                    class_id = int(parts[0])
                    box = [float(value) for value in parts[1:]]
                except ValueError as error:
                    raise SystemExit(f"Non-numeric YOLO annotation at {label_file}:{line_number}.") from error
                if class_id < 0 or class_id >= len(class_names):
                    raise SystemExit(f"Class ID {class_id} is outside data.yaml names at {label_file}:{line_number}.")
                if not all(math.isfinite(value) and 0.0 <= value <= 1.0 for value in box):
                    raise SystemExit(f"Box values must be finite and normalized to 0..1 at {label_file}:{line_number}.")
                if box[2] <= 0.0 or box[3] <= 0.0:
                    raise SystemExit(f"Box width/height must be positive at {label_file}:{line_number}.")
                observed_classes.add(class_id)

        missing = [class_names[index] for index in range(len(class_names)) if index not in observed_classes]
        if missing:
            print(f"WARNING: {split} split has no positive examples for: {', '.join(missing)}")
        print(f"Validated {split}: {len(images)} images, {len(observed_classes)}/{len(class_names)} classes represented.")


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--data", default="data.yaml")
    parser.add_argument("--weights", default="yolo11n.pt")
    parser.add_argument("--epochs", type=int, default=120)
    parser.add_argument("--imgsz", type=int, default=640)
    parser.add_argument("--batch", type=int, default=16)
    parser.add_argument("--device", default=None)
    args = parser.parse_args()

    data = Path(args.data).resolve()
    if not data.is_file():
        raise SystemExit(f"Dataset config not found: {data}")
    config, class_names = load_class_names(data)
    validate_dataset(data, config, class_names)

    model = YOLO(args.weights)
    train_options = {
        "data": str(data),
        "epochs": args.epochs,
        "imgsz": args.imgsz,
        "batch": args.batch,
        "project": "runs/dlsmate",
        "name": "game-icons",
        "patience": 25,
        "workers": 4,
        "cache": False,
        "plots": True,
        "close_mosaic": 10,
        "seed": 42,
    }
    if args.device:
        train_options["device"] = args.device

    model.train(**train_options)
    best = Path(model.trainer.best)
    if not best.is_file():
        raise SystemExit(f"Best checkpoint was not produced: {best}")

    export_model = YOLO(str(best))
    exported = Path(export_model.export(
        format="tflite",
        imgsz=args.imgsz,
        int8=False,
        half=False,
        nms=False,
    ))
    if not exported.is_file():
        raise SystemExit(f"TFLite export was not produced: {exported}")

    assets_dir = (
        Path(__file__).resolve().parents[1]
        / "native/app/src/main/assets/models"
    )
    assets_dir.mkdir(parents=True, exist_ok=True)
    model_destination = assets_dir / "dls_icons_yolo.tflite"
    labels_destination = assets_dir / "dls_icons_labels.txt"
    shutil.copy2(exported, model_destination)
    labels_destination.write_text("\n".join(class_names) + "\n", encoding="utf-8")
    print(f"Installed float32 TFLite model: {model_destination}")
    print(f"Installed {len(class_names)} matching class labels: {labels_destination}")
    print("Verify output tensor shape and per-class precision/recall before release.")


if __name__ == "__main__":
    main()
