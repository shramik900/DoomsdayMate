#!/usr/bin/env python3
"""Audit a prepared YOLO dataset before model training."""
from __future__ import annotations

import argparse
import hashlib
from collections import Counter
from pathlib import Path

from PIL import Image

IMAGE_EXTS = {".jpg", ".jpeg", ".png", ".webp"}
SPLITS = ("train", "val", "test")


def digest(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--dataset", type=Path, default=Path("dataset"))
    parser.add_argument("--classes", type=int, default=62)
    args = parser.parse_args()

    errors: list[str] = []
    warnings: list[str] = []
    class_counts: Counter[int] = Counter()
    split_counts = {split: Counter() for split in SPLITS}
    empty_labels = Counter()
    hashes: dict[str, set[str]] = {}
    total_images = 0
    total_boxes = 0

    for split in SPLITS:
        image_dir = args.dataset / "images" / split
        label_dir = args.dataset / "labels" / split
        if not image_dir.is_dir() or not label_dir.is_dir():
            errors.append(f"{split}: missing images or labels directory")
            continue
        images = {p.stem: p for p in image_dir.iterdir() if p.suffix.lower() in IMAGE_EXTS}
        labels = {p.stem: p for p in label_dir.glob("*.txt")}
        missing = sorted(set(images) - set(labels))
        orphan = sorted(set(labels) - set(images))
        if missing:
            errors.append(f"{split}: {len(missing)} images without labels")
        if orphan:
            errors.append(f"{split}: {len(orphan)} labels without images")
        hashes[split] = set()

        for image_path in images.values():
            total_images += 1
            try:
                with Image.open(image_path) as image:
                    image.verify()
                hashes[split].add(digest(image_path))
            except Exception as exc:
                errors.append(f"{split}/{image_path.name}: unreadable image ({exc})")

        for label_path in labels.values():
            lines = [line.strip() for line in label_path.read_text(encoding="utf-8").splitlines() if line.strip()]
            if not lines:
                empty_labels[split] += 1
                continue
            for line_no, line in enumerate(lines, 1):
                fields = line.split()
                if len(fields) != 5:
                    errors.append(f"{split}/{label_path.name}:{line_no}: expected 5 fields")
                    continue
                try:
                    class_id = int(fields[0])
                    x, y, width, height = map(float, fields[1:])
                except ValueError:
                    errors.append(f"{split}/{label_path.name}:{line_no}: non-numeric field")
                    continue
                if not 0 <= class_id < args.classes:
                    errors.append(f"{split}/{label_path.name}:{line_no}: class id out of range")
                    continue
                if not all(map(lambda value: value == value and abs(value) != float("inf"), (x, y, width, height))):
                    errors.append(f"{split}/{label_path.name}:{line_no}: non-finite coordinate")
                    continue
                if not (0 <= x <= 1 and 0 <= y <= 1 and 0 < width <= 1 and 0 < height <= 1):
                    errors.append(f"{split}/{label_path.name}:{line_no}: invalid normalized xywh")
                    continue
                if x - width / 2 < -1e-6 or y - height / 2 < -1e-6 or x + width / 2 > 1 + 1e-6 or y + height / 2 > 1 + 1e-6:
                    errors.append(f"{split}/{label_path.name}:{line_no}: box outside image")
                    continue
                class_counts[class_id] += 1
                split_counts[split][class_id] += 1
                total_boxes += 1

    for i, first in enumerate(SPLITS):
        for second in SPLITS[i + 1:]:
            overlap = hashes.get(first, set()) & hashes.get(second, set())
            if overlap:
                errors.append(f"exact image leakage between {first}/{second}: {len(overlap)}")
    absent = sorted(set(range(args.classes)) - set(class_counts))
    rare = sorted((class_id, count) for class_id, count in class_counts.items() if count < 10)
    train_missing = sorted(set(class_counts) - set(split_counts["train"]))
    if absent:
        warnings.append("classes with no boxes anywhere: " + ", ".join(map(str, absent)))
    if train_missing:
        errors.append("classes missing from training split: " + ", ".join(map(str, train_missing)))
    if rare:
        warnings.append("classes with fewer than 10 boxes overall: " + ", ".join(f"{i}({n})" for i, n in rare))
    for split in ("val", "test"):
        missing_split = sorted(set(class_counts) - set(split_counts[split]))
        if missing_split:
            warnings.append(f"{split} has no examples for classes: " + ", ".join(map(str, missing_split)))
    total_empty = sum(empty_labels.values())
    if total_empty:
        warnings.append("empty label files by split: " + ", ".join(f"{s}={empty_labels[s]}" for s in SPLITS) + " (confirm intentional negative frames)")

    print(f"Images: {total_images}; boxes: {total_boxes}; empty labels: {total_empty}")
    for split in SPLITS:
        print(f"{split} class coverage: {len(split_counts[split])}/{args.classes}")
    print("Class box counts: " + ", ".join(f"{i}:{class_counts.get(i, 0)}" for i in range(args.classes)))
    for warning in warnings:
        print("WARNING: " + warning)
    for error in errors:
        print("ERROR: " + error)
    if errors:
        raise SystemExit(f"Dataset audit failed with {len(errors)} error(s).")
    print("Dataset audit passed structural and training-coverage checks.")


if __name__ == "__main__":
    main()
