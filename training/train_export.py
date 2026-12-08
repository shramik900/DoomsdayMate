#!/usr/bin/env python3
"""Train YOLO on DLS screenshots, validate label order, and export a checked TFLite model."""
from __future__ import annotations

import argparse
import hashlib
import json
import shutil
from pathlib import Path

import tensorflow as tf
import yaml
from ultralytics import YOLO


def normalize_names(names) -> list[str]:
    if isinstance(names, dict):
        return [str(names[index]) for index in range(len(names))]
    return [str(name) for name in names]


def sha256(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--data", default="data.yaml")
    parser.add_argument("--weights", default="yolo11n.pt")
    parser.add_argument("--epochs", type=int, default=120)
    parser.add_argument("--imgsz", type=int, default=640)
    parser.add_argument("--batch", type=int, default=8)
    parser.add_argument("--workers", type=int, default=2)
    parser.add_argument("--device", default=None)
    parser.add_argument("--patience", type=int, default=25)
    args = parser.parse_args()

    training_root = Path(__file__).resolve().parent
    data = Path(args.data)
    if not data.is_absolute():
        data = (training_root / data).resolve()
    if not data.is_file():
        raise SystemExit(f"Dataset config not found: {data}")
    config = yaml.safe_load(data.read_text(encoding="utf-8"))
    expected_names = normalize_names(config.get("names", []))
    if not expected_names or len(expected_names) != len(set(expected_names)):
        raise SystemExit("data.yaml must contain a non-empty, unique ordered class list.")
    dataset_root = (data.parent / config.get("path", ".")).resolve()
    for split in ("train", "val", "test"):
        image_path = config.get(split)
        if not image_path:
            if split == "test":
                continue
            raise SystemExit(f"data.yaml is missing the {split} path.")
        resolved = (dataset_root / image_path).resolve()
        if not resolved.is_dir():
            raise SystemExit(f"{split} images are missing: {resolved}")

    weights = Path(args.weights)
    if not weights.is_absolute() and weights.suffix == ".pt":
        # Ultralytics may download official pretrained weights by model name.
        weights_arg = args.weights
    else:
        weights_arg = str(weights.resolve())

    run_root = training_root / "runs" / "dlsmate"
    model = YOLO(weights_arg)
    train_options = {
        "data": str(data),
        "epochs": args.epochs,
        "imgsz": args.imgsz,
        "batch": args.batch,
        "project": str(run_root),
        "name": "game-icons",
        "patience": args.patience,
        "workers": args.workers,
        "cache": False,
        "plots": True,
        "close_mosaic": 10,
        "seed": 42,
        "exist_ok": True,
    }
    if args.device:
        train_options["device"] = args.device

    model.train(**train_options)
    trainer = model.trainer
    best = Path(trainer.best).resolve()
    if not best.is_file():
        raise SystemExit(f"Best checkpoint was not produced: {best}")

    trained = YOLO(str(best))
    trained_names = normalize_names(trained.names)
    if trained_names != expected_names:
        raise SystemExit(
            "Checkpoint class order does not match data.yaml. "
            f"Expected {expected_names}; got {trained_names}"
        )

    exported = Path(trained.export(
        format="tflite",
        imgsz=args.imgsz,
        int8=False,
        half=False,
        nms=False,
    )).resolve()
    if not exported.is_file() or exported.stat().st_size == 0:
        raise SystemExit(f"TFLite export was not produced: {exported}")

    interpreter = tf.lite.Interpreter(model_path=str(exported), num_threads=2)
    interpreter.allocate_tensors()
    input_detail = interpreter.get_input_details()[0]
    output_detail = interpreter.get_output_details()[0]
    input_shape = [int(value) for value in input_detail["shape"]]
    output_shape = [int(value) for value in output_detail["shape"]]
    expected_output_attributes = 4 + len(expected_names)
    if input_shape != [1, args.imgsz, args.imgsz, 3]:
        raise SystemExit(f"Unexpected TFLite input shape: {input_shape}")
    if input_detail["dtype"] != "float32":
        raise SystemExit(f"Expected float32 TFLite input, got {input_detail['dtype']}")
    if output_detail["dtype"] != "float32":
        raise SystemExit(f"Expected float32 TFLite output, got {output_detail['dtype']}")
    if len(output_shape) != 3 or output_shape[0] != 1 or expected_output_attributes not in output_shape[1:]:
        raise SystemExit(
            f"Unexpected TFLite output shape {output_shape}; expected "
            f"[1,{expected_output_attributes},N] or [1,N,{expected_output_attributes}]"
        )

    destination = training_root.parent / "native/app/src/main/assets/models/dls_icons_yolo.tflite"
    destination.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(exported, destination)

    metrics = {}
    metrics_object = getattr(trainer, "metrics", None)
    for key, value in getattr(metrics_object, "results_dict", {}).items():
        try:
            metrics[str(key)] = float(value)
        except (TypeError, ValueError):
            continue
    report = {
        "model": destination.name,
        "sha256": sha256(destination),
        "bytes": destination.stat().st_size,
        "classes": expected_names,
        "class_count": len(expected_names),
        "input_shape": input_shape,
        "input_dtype": str(input_detail["dtype"]),
        "output_shape": output_shape,
        "output_dtype": str(output_detail["dtype"]),
        "epochs_requested": args.epochs,
        "metrics": metrics,
        "best_checkpoint": str(best),
    }
    report_path = training_root / "runs" / "dlsmate" / "game-icons" / "tflite_report.json"
    report_path.parent.mkdir(parents=True, exist_ok=True)
    report_path.write_text(json.dumps(report, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(json.dumps({k: v for k, v in report.items() if k != "classes"}, indent=2))
    print(f"Installed checked float32 TFLite model: {destination}")


if __name__ == "__main__":
    main()
