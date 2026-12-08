#!/usr/bin/env python3
"""Report per-class object and image coverage in a YOLO dataset."""
from __future__ import annotations

import argparse
import csv
from collections import Counter, defaultdict
from pathlib import Path

import yaml


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--dataset", type=Path, default=Path("dataset"))
    parser.add_argument("--data", type=Path, default=Path("data.yaml"))
    parser.add_argument("--out", type=Path, default=Path("class_coverage.csv"))
    args = parser.parse_args()

    config = yaml.safe_load(args.data.read_text(encoding="utf-8"))
    names = config.get("names", {})
    if isinstance(names, dict):
        names = [str(names[i]) for i in range(len(names))]
    else:
        names = [str(x) for x in names]
    counts = {split: Counter() for split in ("train", "val", "test")}
    images = {split: defaultdict(set) for split in ("train", "val", "test")}
    empty = Counter()

    for split in counts:
        label_dir = args.dataset / "labels" / split
        if not label_dir.exists():
            continue
        for label in sorted(label_dir.glob("*.txt")):
            rows = [line.split() for line in label.read_text(encoding="utf-8").splitlines() if line.strip()]
            if not rows:
                empty[split] += 1
                continue
            for row in rows:
                if len(row) < 5:
                    raise SystemExit(f"Malformed label row: {label}: {' '.join(row)}")
                class_id = int(float(row[0]))
                if not 0 <= class_id < len(names):
                    raise SystemExit(f"Class id out of range in {label}: {class_id}")
                counts[split][class_id] += 1
                images[split][class_id].add(label.stem)

    args.out.parent.mkdir(parents=True, exist_ok=True)
    with args.out.open("w", newline="", encoding="utf-8") as stream:
        writer = csv.writer(stream)
        writer.writerow(["class_id", "class_name", "train_boxes", "train_images", "val_boxes", "val_images", "test_boxes", "test_images", "status"])
        missing = []
        rare = []
        for class_id, name in enumerate(names):
            row = [class_id, name]
            for split in ("train", "val", "test"):
                row.extend([counts[split][class_id], len(images[split][class_id])])
            train_count = counts["train"][class_id]
            status = "NO_TRAIN_EXAMPLES" if train_count == 0 else ("RARE_LT_10" if train_count < 10 else "OK")
            if train_count == 0:
                missing.append(name)
            elif train_count < 10:
                rare.append((name, train_count))
            row.append(status)
            writer.writerow(row)

    print(f"Classes: {len(names)}")
    print(f"Empty label files: {dict(empty)}")
    print(f"Classes without train boxes ({len(missing)}): {', '.join(missing) if missing else 'none'}")
    print(f"Rare classes under 10 train boxes ({len(rare)}): {', '.join(f'{n}={c}' for n,c in rare) if rare else 'none'}")
    print(f"CSV report: {args.out}")
    if missing:
        raise SystemExit(2)


if __name__ == "__main__":
    main()
