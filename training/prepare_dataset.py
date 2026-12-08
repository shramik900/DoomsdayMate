#!/usr/bin/env python3
"""Group-aware, approximate multilabel-stratified YOLO dataset split."""
from __future__ import annotations

import argparse
import hashlib
import math
import random
import shutil
from collections import Counter, defaultdict
from pathlib import Path

IMAGE_EXTS = {".png", ".jpg", ".jpeg", ".webp"}
BOUNDARY_EPSILON = 1e-4
SPLITS = ("train", "val", "test")
RATIOS = {"train": 0.70, "val": 0.15, "test": 0.15}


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
        if not all(math.isfinite(v) for v in (x, y, width, height)):
            raise ValueError(f"{path}:{line_no}: non-finite coordinate")
        if not (0 <= x <= 1 and 0 <= y <= 1 and 0 < width <= 1 and 0 < height <= 1):
            raise ValueError(f"{path}:{line_no}: invalid normalized xywh")
        left, top = x - width / 2, y - height / 2
        right, bottom = x + width / 2, y + height / 2
        overflow = max(0.0, -left, -top, right - 1.0, bottom - 1.0)
        if overflow > BOUNDARY_EPSILON:
            raise ValueError(f"{path}:{line_no}: bounding box exceeds image by {overflow:.7f}")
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
    p.add_argument("--classes", type=int, default=62)
    p.add_argument("--seed", type=int, default=42)
    args = p.parse_args()
    images_dir, labels_dir = args.raw / "images", args.raw / "labels"
    if not images_dir.is_dir() or not labels_dir.is_dir():
        raise SystemExit("Expected raw/images and raw/labels. See training/README.md.")
    images = sorted(x for x in images_dir.iterdir() if x.suffix.lower() in IMAGE_EXTS)
    if len(images) < 10:
        raise SystemExit("Need at least 10 source screenshots.")
    groups: dict[str, list[tuple[Path, Path, list[str]]]] = defaultdict(list)
    missing = []
    for img in images:
        label = labels_dir / (img.stem + ".txt")
        if not label.is_file():
            missing.append(img.name)
            continue
        groups[img.stem.split("__", 1)[0]].append((img, label, valid_label(label, args.classes)))
    if missing:
        raise SystemExit("Missing labels for: " + ", ".join(missing[:20]))
    if len(groups) < 3:
        raise SystemExit("Need at least 3 independent capture groups.")

    group_classes: dict[str, Counter[int]] = {}
    class_group_frequency: Counter[int] = Counter()
    total_class_boxes: Counter[int] = Counter()
    for group, records in groups.items():
        counts: Counter[int] = Counter()
        for _, _, rows in records:
            counts.update(int(row.split()[0]) for row in rows)
        group_classes[group] = counts
        total_class_boxes.update(counts)
        class_group_frequency.update(counts.keys())

    total_images = len(images)
    target_images = {s: total_images * RATIOS[s] for s in SPLITS}
    target_classes = {
        s: {c: total * RATIOS[s] for c, total in total_class_boxes.items()}
        for s in SPLITS
    }
    assigned_classes = {s: Counter() for s in SPLITS}
    assigned_images = Counter()
    split_groups = {s: set() for s in SPLITS}
    rng = random.Random(args.seed)

    # Rare-class groups are placed first. Each group remains indivisible, which
    # prevents near-duplicate frames from leaking across evaluation splits.
    def rarity(group: str) -> tuple[float, int, float]:
        counts = group_classes[group]
        score = sum(1.0 / max(class_group_frequency[c], 1) for c in counts)
        return (-score, -len(groups[group]), rng.random())

    ordered_groups = sorted(groups, key=rarity)
    for group in ordered_groups:
        records = groups[group]
        classes = group_classes[group]
        candidates = []
        for split in SPLITS:
            class_gain = 0.0
            for cls, amount in classes.items():
                target = target_classes[split][cls]
                deficit = max(0.0, target - assigned_classes[split][cls])
                weight = 1.0 / math.sqrt(max(total_class_boxes[cls], 1))
                class_gain += min(amount, deficit) / max(target, 1.0) * weight
            image_deficit = max(0.0, target_images[split] - assigned_images[split])
            size_gain = min(len(records), image_deficit) / max(target_images[split], 1.0)
            overflow_penalty = max(0, assigned_images[split] + len(records) - target_images[split]) / max(target_images[split], 1.0)
            # Favor splits still missing a class when that class occurs in >=3
            # independent groups, but never split a capture group.
            coverage_bonus = sum(
                0.20 / math.sqrt(max(total_class_boxes[c], 1))
                for c in classes
                if class_group_frequency[c] >= 3 and assigned_classes[split][c] == 0
            )
            candidates.append((class_gain + 0.30 * size_gain + coverage_bonus - 0.35 * overflow_penalty + rng.random() * 1e-6, split))
        chosen = max(candidates)[1]
        split_groups[chosen].add(group)
        assigned_images[chosen] += len(records)
        assigned_classes[chosen].update(classes)

    # Guarantee every observed class has at least one training group where
    # possible. Move whole groups only; evaluation remains group-independent.
    for cls in sorted(total_class_boxes):
        if assigned_classes["train"][cls] > 0:
            continue
        donors = [g for g in split_groups["val"] | split_groups["test"] if group_classes[g][cls] > 0]
        if donors:
            donor = min(donors, key=lambda g: (len(groups[g]), rng.random()))
            old_split = "val" if donor in split_groups["val"] else "test"
            split_groups[old_split].remove(donor)
            split_groups["train"].add(donor)
            assigned_classes[old_split].subtract(group_classes[donor])
            assigned_classes["train"].update(group_classes[donor])
            assigned_images[old_split] -= len(groups[donor])
            assigned_images["train"] += len(groups[donor])

    if any(not split_groups[s] for s in SPLITS):
        raise SystemExit("Stratification produced an empty split; add more independent groups.")

    # Remove stale output before copying a fresh, reproducible split.
    if args.out.exists():
        shutil.rmtree(args.out)
    manifest = ["filename,split,capture_group,sha256"]
    for split in SPLITS:
        for group in sorted(split_groups[split]):
            for img, label, normalized_rows in groups[group]:
                dst_img = args.out / "images" / split / img.name
                dst_lbl = args.out / "labels" / split / (img.stem + ".txt")
                dst_img.parent.mkdir(parents=True, exist_ok=True)
                dst_lbl.parent.mkdir(parents=True, exist_ok=True)
                shutil.copy2(img, dst_img)
                dst_lbl.write_text("\n".join(normalized_rows) + ("\n" if normalized_rows else ""), encoding="utf-8")
                manifest.append(f"{img.name},{split},{group},{sha256(img)}")

    (args.out / "manifest.csv").write_text("\n".join(manifest) + "\n", encoding="utf-8")
    print(f"Prepared {len(images)} image/label pairs across {len(groups)} capture groups.")
    print("Split counts: " + ", ".join(f"{s}={assigned_images[s]}" for s in SPLITS))
    print("Class coverage by split:")
    for cls in range(args.classes):
        print(f"  class {cls}: " + ", ".join(f"{s}={assigned_classes[s][cls]}" for s in SPLITS))
    print("Capture groups remain intact; tiny bbox rounding errors are clipped.")
    print(f"Manifest: {args.out / 'manifest.csv'}")


if __name__ == "__main__":
    main()
