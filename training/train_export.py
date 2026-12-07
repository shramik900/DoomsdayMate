#!/usr/bin/env python3
"""Fine-tune a YOLO detector on annotated Doomsday screenshots and export TFLite."""
from __future__ import annotations

import argparse
import shutil
from pathlib import Path

from ultralytics import YOLO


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
    if not (data.parent / "dataset" / "images" / "train").exists():
        raise SystemExit("Training images are missing. See training/README.md.")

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

    destination = (
        Path(__file__).resolve().parents[1]
        / "native/app/src/main/assets/models/dls_icons_yolo.tflite"
    )
    destination.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(exported, destination)
    print(f"Installed float32 TFLite model: {destination}")
    print("Verify output tensor shape and per-class validation metrics before release.")


if __name__ == "__main__":
    main()
