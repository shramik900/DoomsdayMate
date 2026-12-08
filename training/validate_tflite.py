#!/usr/bin/env python3
"""Smoke-test an exported DLSMate TFLite model against the Android label contract."""
from __future__ import annotations

import argparse
import hashlib
import json
from pathlib import Path

import numpy as np
import tensorflow as tf
import yaml


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def read_labels(path: Path) -> list[str]:
    labels = [line.strip() for line in path.read_text(encoding="utf-8").splitlines() if line.strip()]
    if not labels or len(labels) != len(set(labels)):
        raise SystemExit(f"Invalid or duplicate labels in {path}")
    return labels


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--model", required=True, type=Path)
    parser.add_argument("--labels", default="../native/app/src/main/assets/models/dls_icons_labels.txt", type=Path)
    parser.add_argument("--report", type=Path)
    parser.add_argument("--data", default="data.yaml", type=Path)
    parser.add_argument("--threads", type=int, default=2)
    args = parser.parse_args()

    model_path = args.model.resolve()
    labels_path = args.labels.resolve()
    if not model_path.is_file():
        raise SystemExit(f"Model not found: {model_path}")
    labels = read_labels(labels_path)
    data_path = args.data.resolve()
    config = yaml.safe_load(data_path.read_text(encoding="utf-8"))
    configured = config.get("names", [])
    if isinstance(configured, dict):
        configured = [str(configured[index]) for index in range(len(configured))]
    else:
        configured = [str(name) for name in configured]
    if labels != configured:
        raise SystemExit("Android label order does not exactly match training/data.yaml")

    interpreter = tf.lite.Interpreter(model_path=str(model_path), num_threads=args.threads)
    interpreter.allocate_tensors()
    inputs = interpreter.get_input_details()
    outputs = interpreter.get_output_details()
    if len(inputs) != 1 or len(outputs) != 1:
        raise SystemExit(f"Expected one input and one output; got {len(inputs)} and {len(outputs)}")

    input_detail, output_detail = inputs[0], outputs[0]
    input_shape = [int(x) for x in input_detail["shape"]]
    output_shape = [int(x) for x in output_detail["shape"]]
    expected_attributes = len(labels) + 4
    if input_shape != [1, 640, 640, 3]:
        raise SystemExit(f"Android preprocessing expects [1,640,640,3], model has {input_shape}")
    if input_detail["dtype"] != np.float32 or output_detail["dtype"] != np.float32:
        raise SystemExit(
            f"Expected float32 input/output, got {input_detail['dtype']} / {output_detail['dtype']}"
        )
    if len(output_shape) != 3 or output_shape[0] != 1 or expected_attributes not in output_shape[1:]:
        raise SystemExit(
            f"Output {output_shape} is incompatible with {len(labels)} labels "
            f"(expected attribute axis {expected_attributes})"
        )

    # Execute one real interpreter invocation, not only metadata inspection.
    sample = np.zeros(input_shape, dtype=np.float32)
    interpreter.set_tensor(input_detail["index"], sample)
    interpreter.invoke()
    prediction = interpreter.get_tensor(output_detail["index"])
    if prediction.shape != tuple(output_shape):
        raise SystemExit(f"Runtime output shape changed: {prediction.shape} vs {output_shape}")
    if not np.isfinite(prediction).all():
        raise SystemExit("Inference produced NaN or infinite values")

    result = {
        "status": "PASS",
        "model": model_path.name,
        "sha256": sha256(model_path),
        "bytes": model_path.stat().st_size,
        "labels_file": str(labels_path),
        "data_config": str(data_path),
        "label_order_match": True,
        "class_count": len(labels),
        "input_shape": input_shape,
        "output_shape": output_shape,
        "input_dtype": str(input_detail["dtype"]),
        "output_dtype": str(output_detail["dtype"]),
        "smoke_inference": "PASS",
        "note": "Zero-image smoke test only; real-game accuracy is not evaluated.",
    }
    rendered = json.dumps(result, indent=2, ensure_ascii=False)
    print(rendered)
    if args.report:
        args.report.parent.mkdir(parents=True, exist_ok=True)
        args.report.write_text(rendered + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
