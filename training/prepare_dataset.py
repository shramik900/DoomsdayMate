#!/usr/bin/env python3
"""Validate and split a manually annotated YOLO dataset into train/val/test.

Expected input:
  training/raw/images/<capture-group>__<frame>.png
  training/raw/labels/<capture-group>__<frame>.txt

A capture group is the filename prefix before the first '__'. Frames from one
capture group stay in the same split to reduce near-duplicate leakage.
"""
from __future__ import annotations

import argparse
import hashlib
import random
import shutil
from pathlib import Path

IMAGE_EXTS = {".png", ".jpg", ".jpeg", ".webp"}
BOUNDARY_EPSILON = 1e-4


def sha256(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def valid_label(path: Path, class_count: int) -> list[str]:
    rows = []
    for line_no, raw in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
        line = raw.strip()
        if not line:
            continue
        parts = line.split()
        if len(parts) != 5:
            raise ValueError(f"{path}:{line_no}: expected 5 YOLO fields")
        try:
            cls = int(parts[0])
            x, y, width, height = map(float, parts[1:])
        except ValueError as exc:
            raise ValueError(f"{path}:{line_no}: non-numeric YOLO value") from exc
        if not 0 <= cls < class_count:
            raise ValueError(f"{path}:{line_no}: class id {cls} outside 0..{class_count-1}")
        values = (x, y, width, height)
        if not all(map(lambda value: value == value and abs(value) != float("inf"), values)):
            raise ValueError(f"{path}:{line_no}: non-finite coordinate")
        if not (0 <= x <= 1 and 0 <= y <= 1 and 0 < width <= 1 and 0 < height <= 1):
            raise ValueError(f"{path}:{line_no}: invalid normalized xywh")
        left, top = x - width / 2, y - height / 2
        right, bottom = x + width / 2, y + height / 2
        overflow = max(0.0, -left, -top, right - 1.0, bottom - 1.0)
        if overflow > BOUNDARY_EPSILON:
            raise ValueError(f"{path}:{line_no}: bounding box exceeds image by {overflow:.7f}")
        # Roboflow exports can contain tiny floating-point overshoots (a few
        # millionths). Clip only those negligible edge errors, never real boxes.
        left, top = max(0.0, left), max(0.0, top)
        right, bottom = min(1.0, right), min(1.0, bottom)
        width, height = right - left, bottom - top
        x, y = (left + right) / 2, (top + bottom) / 2
        rows.append(f"{cls} {x:.8f} {y:.8f} {width:.8f} {height:.8f}")
    return rows


def main() -> None:
    p = argparse.ArgumentParser()
    p.add_argument("--raw", type=Path, default=Path("raw"))
    p.add_argument("--out", type=Path, default=Path("dataset"))
    p.add_argument("--classes", type=int, default=8)
    p.add_argument("--seed", type=int, default=42)
    args = p.parse_args()
    images_dir, labels_dir = args.raw / "images", args.raw / "labels"
    if not images_dir.is_dir() or not labels_dir.is_dir():
        raise SystemExit("Expected raw/images and raw/labels. See training/README.md.")

    images = sorted(x for x in images_dir.iterdir() if x.suffix.lower() in IMAGE_EXTS)
    if not images:
        raise SystemExit("No source screenshots found; no dataset was fabricated.")

    pairs = []
    missing = []
    for img in images:
        label = labels_dir / (img.stem + ".txt")
        if not label.is_file():
            missing.append(img.name)
            continue
        normalized_rows = valid_label(label, args.classes)
        pairs.append((img, label, normalized_rows))
    if missing:
        raise SystemExit("Missing labels for: " + ", ".join(missing[:20]))
    if len(pairs) < 10:
        raise SystemExit("Need at least 10 labeled frames before creating a split.")

    groups: dict[str, list[tuple[Path, Path, list[str]]]] = {}
    for pair in pairs:
        group = pair[0].stem.split("__", 1)[0]
        groups.setdefault(group, []).append(pair)
    if len(groups) < 3:
        raise SystemExit("Need at least 3 independent capture groups for train/val/test.")

    keys = sorted(groups)
    random.Random(args.seed).shuffle(keys)
    n = len(keys)
    n_test = max(1, round(n * 0.15))
    n_val = max(1, round(n * 0.15))
    if n_test + n_val >= n:
        raise SystemExit("Not enough capture groups for independent splits.")
    split_groups = {
        "test": set(keys[:n_test]),
        "val": set(keys[n_test:n_test+n_val]),
        "train": set(keys[n_test+n_val:]),
    }

    manifest = ["filename,split,capture_group,sha256"]
    clipped_boxes = 0
    for split, group_ids in split_groups.items():
        for group in sorted(group_ids):
            for img, label, normalized_rows in groups[group]:
                dst_img = args.out / "images" / split / img.name
                dst_lbl = args.out / "labels" / split / (img.stem + ".txt")
                dst_img.parent.mkdir(parents=True, exist_ok=True)
                dst_lbl.parent.mkdir(parents=True, exist_ok=True)
                shutil.copy2(img, dst_img)
                dst_lbl.write_text("\n".join(normalized_rows) + ("\n" if normalized_rows else ""), encoding="utf-8")
                manifest.append(f"{img.name},{split},{group},{sha256(img)}")

    (args.out / "manifest.csv").write_text("\n".join(manifest) + "\n", encoding="utf-8")
    print(f"Prepared {len(pairs)} image/label pairs across {len(groups)} capture groups.")
    print("Split counts: " + ", ".join(
        f"{s}={sum(len(groups[g]) for g in gs)}" for s, gs in split_groups.items()
    ))
    print("Tiny floating-point bbox overflows are clipped; larger annotation errors fail.")
    print(f"Manifest: {args.out / 'manifest.csv'}")


if __name__ == "__main__":
    main()
